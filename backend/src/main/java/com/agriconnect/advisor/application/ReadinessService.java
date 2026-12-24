package com.agriconnect.advisor.application;

import com.agriconnect.advisor.domain.AdvisorQueries;
import com.agriconnect.advisor.domain.Assessment;
import com.agriconnect.advisor.domain.AssessmentRepository;
import com.agriconnect.advisor.domain.Evidence;
import com.agriconnect.advisor.domain.MoistureBand;
import com.agriconnect.advisor.domain.RankedSlot;
import com.agriconnect.advisor.domain.ReadinessAdvisor;
import com.agriconnect.advisor.domain.ReadinessInput;
import com.agriconnect.advisor.domain.ReadinessResult;
import com.agriconnect.advisor.domain.RuleSet;
import com.agriconnect.advisor.domain.RuleSetRepository;
import com.agriconnect.advisor.domain.ScoringContext;
import com.agriconnect.advisor.domain.SlotCandidate;
import com.agriconnect.advisor.domain.SlotRanker;
import com.agriconnect.advisor.domain.WaitBand;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.booking.domain.BookingRepository;
import com.agriconnect.booking.domain.ReadinessLink;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.domain.BookingEligibility;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.settings.domain.SettingDefinition;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.Page;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.slot.application.SlotDirectoryService;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The Readiness and Dispatch Advisor (Module 13). It only reads history and stores its own assessments: it never
 * books a slot, changes a booking or affects an inspection decision (section 10.2 guardrails).
 */
@Service
public class ReadinessService implements ReadinessLink {

    /** Weeks of queue history used for the wait band of each weekday and start time. */
    static final int WAIT_HISTORY_WEEKS = 12;
    private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

    private final AssessmentRepository assessments;
    private final RuleSetRepository ruleSets;
    private final AdvisorQueries history;
    private final AiGateService gate;
    private final SlotDirectoryService directory;
    private final SlotRepository slots;
    private final CropRepository crops;
    private final FarmerProfileRepository farmers;
    private final BookingRepository bookings;
    private final CentreAccessPolicy access;
    private final SettingsReader settings;
    private final BookingEligibility eligibility;
    private final Clock clock;
    private final ReadinessAdvisor advisor = ReadinessAdvisor.standard();
    private final SlotRanker ranker = new SlotRanker(advisor);

    public ReadinessService(AssessmentRepository assessments, RuleSetRepository ruleSets, AdvisorQueries history,
                            AiGateService gate, SlotDirectoryService directory, SlotRepository slots,
                            CropRepository crops, FarmerProfileRepository farmers, BookingRepository bookings,
                            CentreAccessPolicy access, SettingsReader settings, BookingEligibility eligibility,
                            Clock clock) {
        this.assessments = assessments;
        this.ruleSets = ruleSets;
        this.history = history;
        this.gate = gate;
        this.directory = directory;
        this.slots = slots;
        this.crops = crops;
        this.farmers = farmers;
        this.bookings = bookings;
        this.access = access;
        this.settings = settings;
        this.eligibility = eligibility;
        this.clock = clock;
    }

    /** Runs and saves a readiness check with ranked slots (FR-13.1 to FR-13.9). Never creates a booking. */
    @Transactional
    public Assessment assess(AuthenticatedUser user, ReadinessInput input) {
        FarmerProfile farmer = farmerOf(user);
        eligibility.requireCanBook(farmer);
        requireAdvisorOn();
        new com.agriconnect.shared.domain.Validator()
                .required("centreId", input.centreId(), "Centre")
                .required("cropId", input.cropId(), "Crop")
                .throwIfInvalid();
        gate.requireOpen(input.centreId());
        Crop crop = crops.findById(input.cropId()).filter(Crop::active)
                .orElseThrow(() -> new NotFoundException("Crop", input.cropId()));
        RuleSet rules = ruleSets.findActive(crop.id()).orElseThrow(() -> new ConflictException("ADVISOR_NOT_CONFIGURED",
                "The advisor has no rules for " + crop.name() + " yet. You can still book a slot yourself."));
        BigDecimal[] limits = moistureLimits(crop);
        input.validate(rules, limits[0], limits[1]);
        String storage = input.storageCondition().trim();
        LocalDate today = LocalDate.now(clock);
        List<SlotDirectoryService.SlotOption> options = directory.slotsFor(input.centreId(), crop.id(), today, null);
        MoistureBand band = MoistureBand.of(rules, input.moisturePercent());
        Evidence evidence = history.evidence(input.centreId(), crop.id(), rules, band);
        ScoringContext context = new ScoringContext(rules, input.moisturePercent(), input.daysSinceHarvest(), storage,
                evidence);
        ReadinessResult result = advisor.assess(context);
        Quantity quantity = Quantity.of(input.quantity());
        List<RankedSlot> ranked = ranker.rank(context, quantity, today, candidates(input.centreId(), options, rules, today));
        return assessments.create(new Assessment(null, farmer.id(), input.centreId(), crop.id(), rules.id(),
                rules.version(), input.moisturePercent(), input.daysSinceHarvest(), storage, quantity, result, ranked,
                null, clock.instant()));
    }

    /**
     * What the readiness form needs for a crop and (optionally) a centre: whether the advisor can run, the storage
     * list and the moisture limits. Never throws for a closed gate, so the form can show Coming Soon instead.
     */
    @Transactional(readOnly = true)
    public Options options(long cropId, Long centreId) {
        Crop crop = crops.findById(cropId).filter(Crop::active).orElseThrow(() -> new NotFoundException("Crop", cropId));
        BigDecimal[] limits = moistureLimits(crop);
        Optional<RuleSet> rules = ruleSets.findActive(cropId);
        String reason = null;
        if (!settings.flag(SettingDefinition.ADVISOR_ENABLED, true)) {
            reason = "The readiness advisor is switched off. You can still book a slot yourself.";
        } else if (rules.isEmpty()) {
            reason = "The advisor has no rules for " + crop.name() + " yet. You can still book a slot yourself.";
        } else if (centreId != null && !gate.status(centreId).isOpen()) {
            var status = gate.status(centreId);
            reason = status.adminDisabled() ? "AI features are switched off at this centre."
                    : "Coming soon at this centre: " + status.progressLabel() + ".";
        }
        return new Options(crop, reason == null, reason, rules, limits[0], limits[1]);
    }

    public record Options(Crop crop, boolean available, String reason, Optional<RuleSet> rules, BigDecimal moistureLow,
                          BigDecimal moistureHigh) {
    }

    /** FR-13.12: the owning farmer, staff of the assessment's centre, or an admin. Anyone else gets 404. */
    @Transactional(readOnly = true)
    public AssessmentView get(AuthenticatedUser user, long assessmentId) {
        Assessment assessment = assessments.findById(assessmentId)
                .orElseThrow(() -> new NotFoundException("Assessment", assessmentId));
        if (!isOwner(user, assessment.farmerId()) && !access.permissions(user, assessment.centreId()).canView()) {
            throw new NotFoundException("Assessment", assessmentId);
        }
        return view(assessment);
    }

    @Transactional(readOnly = true)
    public Page<Assessment> mine(AuthenticatedUser user, PageRequest pageRequest) {
        return assessments.findByFarmer(farmerOf(user).id(), pageRequest);
    }

    @Transactional(readOnly = true)
    public Optional<Assessment> latest(AuthenticatedUser user) {
        return farmers.findByUserId(user.userId()).flatMap(f -> assessments.latestForFarmer(f.id()));
    }

    /** FR-13.10: the readiness note behind a booking, for its farmer and the centre's staff. Advisory only. */
    @Transactional(readOnly = true)
    public Optional<Assessment> forBooking(AuthenticatedUser user, long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new NotFoundException("Booking", bookingId));
        if (!isOwner(user, booking.farmerId()) && !access.permissions(user, booking.centreId()).canView()) {
            throw new NotFoundException("Booking", bookingId);
        }
        return assessments.findByBooking(bookingId);
    }

    /** Called inside the booking transaction when a farmer books from an assessment (FR-13.8). */
    @Override
    public void link(long assessmentId, Booking booking) {
        Assessment assessment = assessments.findById(assessmentId)
                .filter(a -> a.farmerId() == booking.farmerId())
                .orElseThrow(() -> new NotFoundException("Assessment", assessmentId));
        if (assessment.centreId() != booking.centreId() || assessment.cropId() != booking.cropId()) {
            throw new ConflictException("ASSESSMENT_MISMATCH",
                    "This readiness check was for another centre or crop. Book without it or run a new check.");
        }
        if (!assessments.linkBooking(assessmentId, booking.id())) {
            throw new ConflictException("ASSESSMENT_USED", "This readiness check is already linked to a booking.");
        }
    }

    private AssessmentView view(Assessment assessment) {
        Map<Long, Slot> slotById = slots.findByIds(assessment.rankedSlots().stream().map(RankedSlot::slotId).toList())
                .stream().collect(Collectors.toMap(Slot::id, Function.identity()));
        Crop crop = crops.findById(assessment.cropId()).orElseThrow();
        return new AssessmentView(assessment, crop, slotById);
    }

    private List<SlotCandidate> candidates(long centreId, List<SlotDirectoryService.SlotOption> options, RuleSet rules,
                                           LocalDate today) {
        Map<com.agriconnect.advisor.domain.AdvisorQueries.WaitKey, Double> waits =
                history.averageWaits(centreId, today.minusWeeks(WAIT_HISTORY_WEEKS));
        return options.stream().map(SlotDirectoryService.SlotOption::slot)
                .map(s -> new SlotCandidate(s.id(), s.date(), s.startTime(), s.endTime(), s.remaining(),
                        WaitBand.of(waits.get(new AdvisorQueries.WaitKey(s.date().getDayOfWeek(), s.startTime())), rules)))
                .toList();
    }

    private void requireAdvisorOn() {
        if (!settings.flag(SettingDefinition.ADVISOR_ENABLED, true)) {
            throw new ConflictException("ADVISOR_DISABLED",
                    "The readiness advisor is switched off. You can still book a slot yourself.");
        }
    }

    private FarmerProfile farmerOf(AuthenticatedUser user) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("Readiness checks are for farmers.");
        }
        return farmers.findByUserId(user.userId())
                .orElseThrow(() -> new ForbiddenException("Complete your farmer registration first."));
    }

    private boolean isOwner(AuthenticatedUser user, long farmerId) {
        return user.hasRole(Role.FARMER) && farmers.findByUserId(user.userId())
                .map(p -> p.id() == farmerId).orElse(false);
    }

    /** FR-13.2: moisture limits from the crop's own quality parameter, else 0-100%. */
    static BigDecimal[] moistureLimits(Crop crop) {
        return crop.qualityParameters().stream().filter(p -> Inspection.MOISTURE_KEY.equals(p.name())).findFirst()
                .map(p -> new BigDecimal[] {p.min() == null ? BigDecimal.ZERO : p.min(),
                        p.max() == null ? MAX_PERCENT : p.max()})
                .orElse(new BigDecimal[] {BigDecimal.ZERO, MAX_PERCENT});
    }

    /** An assessment with the slot and crop details its screens show. */
    public record AssessmentView(Assessment assessment, Crop crop, Map<Long, Slot> slots) {
    }
}
