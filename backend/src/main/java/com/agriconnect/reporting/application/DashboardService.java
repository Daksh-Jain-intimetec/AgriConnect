package com.agriconnect.reporting.application;

import com.agriconnect.advisor.application.AiGateService;
import com.agriconnect.advisor.domain.AiGateStatus;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.notification.application.NotificationService;
import com.agriconnect.payment.domain.PaymentRepository;
import com.agriconnect.reporting.domain.ReportQueries;
import com.agriconnect.reporting.domain.ReportQueries.CropCapacity;
import com.agriconnect.reporting.domain.ReportQueries.ProcurementTotals;
import com.agriconnect.shared.domain.ForbiddenException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** FR-11.1 to FR-11.4: the numbers each role sees on its dashboard. Read-only. */
@Service
public class DashboardService {

    private final ReportQueries queries;
    private final CentreAccessPolicy access;
    private final FarmerProfileRepository farmers;
    private final PaymentRepository payments;
    private final NotificationService notifications;
    private final AiGateService gate;
    private final Clock clock;

    public DashboardService(ReportQueries queries, CentreAccessPolicy access, FarmerProfileRepository farmers,
                            PaymentRepository payments, NotificationService notifications, AiGateService gate,
                            Clock clock) {
        this.queries = queries;
        this.access = access;
        this.farmers = farmers;
        this.payments = payments;
        this.notifications = notifications;
        this.gate = gate;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public FarmerDashboard farmer(AuthenticatedUser user) {
        if (!user.hasRole(Role.FARMER)) {
            throw new ForbiddenException("This dashboard is for farmers.");
        }
        Map<String, Long> bookings = farmers.findByUserId(user.userId())
                .map(f -> queries.bookingsByStatusForFarmer(f.id())).orElse(Map.of());
        return new FarmerDashboard(bookings, notifications.unreadCount(user));
    }

    @Transactional(readOnly = true)
    public CentreDashboard centre(AuthenticatedUser user, long centreId) {
        Centre centre = access.requireView(user, centreId);
        var permissions = access.permissions(user, centreId);
        LocalDate today = LocalDate.now(clock);
        ProcurementTotals month = queries.procurements(centreId, today.withDayOfMonth(1), today);
        Map<String, PaymentTotal> paymentTotals = new LinkedHashMap<>();
        if (permissions.canManage()) {
            payments.totalsByStatus(centreId).forEach((status, t) ->
                    paymentTotals.put(status.name(), new PaymentTotal(t.count(), t.amount().amount())));
        }
        return new CentreDashboard(centre.id(), centre.code(), centre.name(), today,
                queries.bookingsByStatus(centreId, today), queries.capacity(centreId, today),
                queries.awaitingProcurement(centreId), permissions.canManage() ? month : null, paymentTotals,
                gate.status(centreId), notifications.unreadCount(user));
    }

    @Transactional(readOnly = true)
    public AdminDashboard admin(AuthenticatedUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("This dashboard is for admins.");
        }
        LocalDate today = LocalDate.now(clock);
        Map<String, PaymentTotal> paymentTotals = new LinkedHashMap<>();
        payments.totalsByStatus(null).forEach((status, t) ->
                paymentTotals.put(status.name(), new PaymentTotal(t.count(), t.amount().amount())));
        var gates = gate.all(user);
        long open = gates.stream().filter(g -> g.gate().isOpen()).count();
        return new AdminDashboard(today, queries.usersByRole(), queries.usersByStatus(), queries.centresByStatus(),
                queries.bookingsByStatus(null, today), queries.procurements(null, today.withDayOfMonth(1), today),
                paymentTotals, open, gates.size());
    }

    public record PaymentTotal(long count, BigDecimal amount) {
    }

    public record FarmerDashboard(Map<String, Long> bookingsByStatus, long unreadNotifications) {
    }

    public record CentreDashboard(long centreId, String centreCode, String centreName, LocalDate date,
                                  Map<String, Long> bookingsToday, List<CropCapacity> capacityToday,
                                  long awaitingProcurement, ProcurementTotals procurementsThisMonth,
                                  Map<String, PaymentTotal> paymentsByStatus, AiGateStatus ai,
                                  long unreadNotifications) {
    }

    public record AdminDashboard(LocalDate date, Map<String, Long> activeUsersByRole, Map<String, Long> usersByStatus,
                                 Map<String, Long> centresByStatus, Map<String, Long> bookingsToday,
                                 ProcurementTotals procurementsThisMonth, Map<String, PaymentTotal> paymentsByStatus,
                                 long centresWithAi, long centres) {
    }

}
