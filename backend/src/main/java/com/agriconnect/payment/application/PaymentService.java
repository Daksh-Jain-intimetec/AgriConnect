package com.agriconnect.payment.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.payment.domain.Payment;
import com.agriconnect.payment.domain.PaymentReference;
import com.agriconnect.payment.domain.PaymentRepository;
import com.agriconnect.payment.domain.PaymentSearch;
import com.agriconnect.payment.domain.PaymentStatus;
import com.agriconnect.payment.domain.PaymentStatusChange;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.Money;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Validator;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Simulated payment tracking (Module 9). A payment is opened when a procurement is approved; afterwards an admin,
 * or a centre manager holding payment permission for that centre, records each status change by hand.
 */
@Service
public class PaymentService {

    static final int DEFAULT_MAX_ATTEMPTS = 3;
    static final int MAX_NOTE = 300;
    private static final Pattern KEY = Pattern.compile("^[A-Za-z0-9_-]{8,64}$");
    private static final int REFERENCE_ATTEMPTS = 5;

    private final PaymentRepository payments;
    private final FarmerProfileRepository farmers;
    private final CentreAccessPolicy access;
    private final SettingsReader settings;
    private final AuditRecorder audit;
    private final Notifier notifier;
    private final Clock clock;
    private final RandomGenerator random;

    public PaymentService(PaymentRepository payments, FarmerProfileRepository farmers, CentreAccessPolicy access,
                          SettingsReader settings, AuditRecorder audit, Notifier notifier, Clock clock,
                          RandomGenerator random) {
        this.payments = payments;
        this.farmers = farmers;
        this.access = access;
        this.settings = settings;
        this.audit = audit;
        this.notifier = notifier;
        this.clock = clock;
        this.random = random;
    }

    /** Opens the PENDING payment for an approved procurement (FR-9.1). Runs inside the approval transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Payment open(long procurementId, long centreId, long farmerId, Money amount, long actorId) {
        var now = clock.instant();
        Payment payment = Payment.open(procurementId, centreId, farmerId, newReference(), amount, now);
        var opening = new PaymentStatusChange(null, 0, null, PaymentStatus.PENDING, "open-" + procurementId, actorId,
                "Opened on procurement approval", now);
        Payment saved = payments.create(payment, opening);
        audit.record(AuditEntry.of(actorId, "PAYMENT_OPENED", "Payment", saved.id())
                .withChange(null, Map.of("reference", saved.reference(), "amount", amount.toString(),
                        "procurementId", procurementId)));
        return saved;
    }

    /**
     * Records a status change. The idempotency key makes a retried request harmless: the same key with the same
     * target returns the payment as it is; the same key with another target is refused (FR-9.5).
     */
    @Transactional
    public Payment changeStatus(AuthenticatedUser user, long paymentId, PaymentStatus target, String idempotencyKey,
                                String note) {
        String key = idempotencyKey == null ? null : idempotencyKey.trim();
        String why = note == null || note.isBlank() ? null : note.trim();
        new Validator()
                .required("status", target, "New status")
                .required("idempotencyKey", key, "Request key")
                .check(key == null || key.isEmpty() || KEY.matcher(key).matches(), "idempotencyKey",
                        "The request key must be 8-64 letters, digits, - or _.")
                .check(target == null || !target.needsNote() || why != null, "note",
                        "Say why the payment " + (target == PaymentStatus.FAILED ? "failed." : "is on hold."))
                .maxLength("note", why, MAX_NOTE, "Note")
                .throwIfInvalid();
        Payment payment = payments.lockById(paymentId).orElseThrow(() -> new NotFoundException("Payment", paymentId));
        requireCanUpdate(user, payment);
        Optional<PaymentStatusChange> earlier = payments.findChange(paymentId, key);
        if (earlier.isPresent()) {
            if (earlier.get().to() == target) {
                return payment;
            }
            throw new ConflictException("IDEMPOTENCY_KEY_REUSED",
                    "This request key was already used for a different change. Reload the page and try again.");
        }
        var now = clock.instant();
        int maxAttempts = settings.integer(SettingDefinition.PAYMENT_MAX_ATTEMPTS, DEFAULT_MAX_ATTEMPTS);
        Payment changed = payment.moveTo(target, maxAttempts, PaymentReference.simulatedTransaction(random), now);
        var change = new PaymentStatusChange(null, paymentId, payment.status(), target, key, user.userId(), why, now);
        if (!payments.update(changed, payment.status(), change)) {
            throw new ConflictException("PAYMENT_CHANGED", "This payment was just updated by someone else. Reload.");
        }
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("status", target.name());
        after.put("attempts", changed.attempts());
        if (changed.transactionRef() != null) {
            after.put("transactionRef", changed.transactionRef());
        }
        audit.record(AuditEntry.of(user.userId(), "PAYMENT_STATUS_CHANGED", "Payment", paymentId)
                .withChange(Map.of("status", payment.status().name(), "attempts", payment.attempts()), after)
                .withReason(why));
        notifier.toFarmer(payment.farmerId(), NotificationCategory.PAYMENT, "Payment " + describe(target),
                farmerMessage(changed, why), "/farmer/payments?open=" + paymentId);
        return changed;
    }

    /** The paid farmer, staff of the centre, or an admin may see a payment; anyone else gets 404. */
    @Transactional(readOnly = true)
    public PaymentDetails details(AuthenticatedUser user, long paymentId) {
        Payment payment = payments.findById(paymentId).orElseThrow(() -> new NotFoundException("Payment", paymentId));
        boolean owner = isOwner(user, payment.farmerId());
        if (!owner && !access.permissions(user, payment.centreId()).canView()) {
            throw new NotFoundException("Payment", paymentId);
        }
        return new PaymentDetails(payment, payments.history(paymentId), !owner && canUpdate(user, payment));
    }

    @Transactional(readOnly = true)
    public Page<Payment> mine(AuthenticatedUser user, PaymentStatus status, PageRequest pageRequest) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("Only farmers have payments.");
        }
        return farmers.findByUserId(user.userId())
                .map(profile -> payments.search(new PaymentSearch(null, profile.id(), status), pageRequest))
                .orElseGet(() -> new Page<>(List.of(), pageRequest.page(), pageRequest.size(), 0));
    }

    /** A centre's payments, for the manager's payment summary (Module 9, section 5). */
    @Transactional(readOnly = true)
    public CentrePayments forCentre(AuthenticatedUser user, long centreId, PaymentStatus status, PageRequest pageRequest) {
        access.requireView(user, centreId);
        return new CentrePayments(payments.search(new PaymentSearch(centreId, null, status), pageRequest),
                payments.totalsByStatus(centreId), access.permissions(user, centreId).canManagePayments());
    }

    @Transactional(readOnly = true)
    public Optional<Payment> forProcurement(long procurementId) {
        return payments.findByProcurement(procurementId);
    }

    @Transactional(readOnly = true)
    public List<Payment> forProcurements(java.util.Collection<Long> procurementIds) {
        return payments.findByProcurements(procurementIds);
    }

    private void requireCanUpdate(AuthenticatedUser user, Payment payment) {
        if (!access.permissions(user, payment.centreId()).canView()) {
            throw new NotFoundException("Payment", payment.id());
        }
        if (!canUpdate(user, payment)) {
            throw new ForbiddenException("Updating payments needs payment permission for this centre. Ask an admin.");
        }
    }

    private boolean canUpdate(AuthenticatedUser user, Payment payment) {
        return access.permissions(user, payment.centreId()).canManagePayments();
    }

    private boolean isOwner(AuthenticatedUser user, long farmerId) {
        return user.hasRole(Role.FARMER) && farmers.findByUserId(user.userId())
                .map(FarmerProfile::id).map(id -> id == farmerId).orElse(false);
    }

    private String newReference() {
        for (int i = 0; i < REFERENCE_ATTEMPTS; i++) {
            String candidate = PaymentReference.payment(random);
            if (!payments.existsByReference(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique payment reference");
    }

    private static String farmerMessage(Payment payment, String note) {
        String base = "Payment " + payment.reference() + " for Rs " + payment.amount() + " is now "
                + describe(payment.status()) + ".";
        if (payment.status() == PaymentStatus.COMPLETED) {
            return base + " Transaction reference " + payment.transactionRef() + " (simulated).";
        }
        return note == null ? base : base + " Note: " + note;
    }

    static String describe(PaymentStatus status) {
        return status.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    public record PaymentDetails(Payment payment, List<PaymentStatusChange> history, boolean canUpdate) {
    }

    public record CentrePayments(Page<Payment> page, Map<PaymentStatus, PaymentRepository.Totals> totals,
                                 boolean canUpdate) {
    }
}
