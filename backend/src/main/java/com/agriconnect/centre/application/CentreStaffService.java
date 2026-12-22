package com.agriconnect.centre.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.identity.domain.AccountStatus;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.StaffAssignmentRepository;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.identity.domain.UserSearch;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.domain.ValidationException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Who works at a centre. Admins assign officers and managers and grant rate permission; a centre's manager
 * can assign and remove officers at that centre only.
 */
@Service
public class CentreStaffService {

    private static final int CANDIDATE_LIMIT = 20;

    private final CentreAccessPolicy access;
    private final StaffAssignmentRepository assignments;
    private final UserRepository users;
    private final AuditRecorder audit;

    public CentreStaffService(CentreAccessPolicy access, StaffAssignmentRepository assignments, UserRepository users,
                              AuditRecorder audit) {
        this.access = access;
        this.assignments = assignments;
        this.users = users;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<StaffMember> staff(AuthenticatedUser actor, long centreId) {
        access.requireView(actor, centreId);
        return assignments.activeAtCentre(centreId).stream()
                .map(a -> users.findById(a.userId()).map(u -> new StaffMember(u, a)))
                .flatMap(Optional::stream)
                .toList();
    }

    /** Active staff the actor could add, filtered by name, email or mobile. Managers only see officers. */
    @Transactional(readOnly = true)
    public List<UserAccount> candidates(AuthenticatedUser actor, long centreId, Role role, String text) {
        access.requireManage(actor, centreId);
        Role wanted = role == null ? Role.PROCUREMENT_OFFICER : role;
        requireAssignableRole(actor, wanted);
        Set<Long> already = assignments.activeAtCentre(centreId).stream()
                .map(StaffAssignment::userId).collect(Collectors.toSet());
        return users.search(new UserSearch(text, wanted, AccountStatus.ACTIVE), new PageRequest(0, CANDIDATE_LIMIT))
                .items().stream()
                .filter(u -> !already.contains(u.id()))
                .toList();
    }

    @Transactional
    public StaffMember assign(AuthenticatedUser actor, long centreId, Long userId, boolean canManageRates) {
        Centre centre = access.requireManage(actor, centreId);
        if (userId == null) {
            throw ValidationException.single("userId", "Choose a staff member.");
        }
        if (!centre.active()) {
            throw new ConflictException("CENTRE_INACTIVE", "Staff cannot be assigned to an inactive centre.");
        }
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        if (!target.isActive()) {
            throw new ConflictException("USER_INACTIVE", target.fullName() + "'s account is inactive.");
        }
        Role role = staffRoleOf(target);
        requireAssignableRole(actor, role);
        boolean rates = grantRates(actor, target, canManageRates);
        Optional<StaffAssignment> existing = assignments.find(userId, centreId);
        if (existing.filter(StaffAssignment::active).isPresent()) {
            throw new ConflictException("ALREADY_ASSIGNED", target.fullName() + " is already assigned here.");
        }
        StaffAssignment saved = assignments.save(existing.map(a -> a.reactivate(rates, a.canManagePayments() && rates))
                .orElseGet(() -> StaffAssignment.assign(userId, centreId, rates)), actor.userId());
        audit.record(AuditEntry.of(actor.userId(), "STAFF_ASSIGNED", "StaffAssignment", saved.id())
                .withChange(null, Map.of("userId", userId, "centreId", centreId, "role", role.name(),
                        "canManageRates", rates)));
        return new StaffMember(target, saved);
    }

    @Transactional
    public void remove(AuthenticatedUser actor, long centreId, long userId, String reason) {
        access.requireManage(actor, centreId);
        StaffAssignment assignment = assignments.find(userId, centreId).filter(StaffAssignment::active)
                .orElseThrow(() -> new NotFoundException("Staff assignment for user", userId));
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        if (!actor.isAdmin()) {
            if (actor.userId() == userId) {
                throw new ConflictException("SELF_REMOVAL", "Ask an admin to remove you from a centre.");
            }
            if (target.hasRole(Role.CENTRE_MANAGER) || target.hasRole(Role.ADMIN)) {
                throw new ForbiddenException("Only an admin can remove a manager from a centre.");
            }
        }
        StaffAssignment saved = assignments.save(assignment.end(), actor.userId());
        audit.record(AuditEntry.of(actor.userId(), "STAFF_REMOVED", "StaffAssignment", saved.id())
                .withChange(Map.of("userId", userId, "centreId", centreId), Map.of("active", false))
                .withReason(reason));
    }

    @Transactional
    public StaffMember setRatePermission(AuthenticatedUser actor, long centreId, long userId, boolean canManageRates) {
        access.requireView(actor, centreId);
        if (!actor.isAdmin()) {
            throw new ForbiddenException("Only an admin can grant or remove rate permission.");
        }
        StaffAssignment assignment = assignments.find(userId, centreId).filter(StaffAssignment::active)
                .orElseThrow(() -> new NotFoundException("Staff assignment for user", userId));
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        boolean rates = grantRates(actor, target, canManageRates);
        StaffAssignment saved = assignments.save(assignment.withRatePermission(rates), actor.userId());
        audit.record(AuditEntry.of(actor.userId(), rates ? "RATE_PERMISSION_GRANTED" : "RATE_PERMISSION_REMOVED",
                        "StaffAssignment", saved.id())
                .withChange(Map.of("canManageRates", assignment.canManageRates()), Map.of("canManageRates", rates)));
        return new StaffMember(target, saved);
    }

    /** Payment permission lets a centre manager update simulated payment status (requirements section 3). */
    @Transactional
    public StaffMember setPaymentPermission(AuthenticatedUser actor, long centreId, long userId, boolean canManagePayments) {
        access.requireView(actor, centreId);
        if (!actor.isAdmin()) {
            throw new ForbiddenException("Only an admin can grant or remove payment permission.");
        }
        StaffAssignment assignment = assignments.find(userId, centreId).filter(StaffAssignment::active)
                .orElseThrow(() -> new NotFoundException("Staff assignment for user", userId));
        UserAccount target = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        if (canManagePayments && !target.hasRole(Role.CENTRE_MANAGER)) {
            throw ValidationException.single("canManagePayments", "Payment permission is for centre managers only.");
        }
        StaffAssignment saved = assignments.save(assignment.withPaymentPermission(canManagePayments), actor.userId());
        audit.record(AuditEntry.of(actor.userId(),
                        canManagePayments ? "PAYMENT_PERMISSION_GRANTED" : "PAYMENT_PERMISSION_REMOVED",
                        "StaffAssignment", saved.id())
                .withChange(Map.of("canManagePayments", assignment.canManagePayments()),
                        Map.of("canManagePayments", canManagePayments)));
        return new StaffMember(target, saved);
    }

    private static Role staffRoleOf(UserAccount user) {
        if (user.hasRole(Role.CENTRE_MANAGER)) {
            return Role.CENTRE_MANAGER;
        }
        if (user.hasRole(Role.PROCUREMENT_OFFICER)) {
            return Role.PROCUREMENT_OFFICER;
        }
        throw ValidationException.single("userId", "Only procurement officers and centre managers can be assigned.");
    }

    private static void requireAssignableRole(AuthenticatedUser actor, Role role) {
        if (!role.isCentreStaff()) {
            throw ValidationException.single("role", "Only procurement officers and centre managers can be assigned.");
        }
        if (!actor.isAdmin() && role != Role.PROCUREMENT_OFFICER) {
            throw new ForbiddenException("Managers can assign procurement officers only. Ask an admin for managers.");
        }
    }

    private static boolean grantRates(AuthenticatedUser actor, UserAccount target, boolean requested) {
        if (!requested) {
            return false;
        }
        if (!actor.isAdmin()) {
            throw new ForbiddenException("Only an admin can grant rate permission.");
        }
        if (!target.hasRole(Role.CENTRE_MANAGER)) {
            throw ValidationException.single("canManageRates", "Rate permission is for centre managers only.");
        }
        return true;
    }

    public record StaffMember(UserAccount user, StaffAssignment assignment) {
    }
}
