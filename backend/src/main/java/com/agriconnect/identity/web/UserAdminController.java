package com.agriconnect.identity.web;

import com.agriconnect.identity.application.UserAdministrationService;
import com.agriconnect.identity.application.UserAdministrationService.NewStaffUser;
import com.agriconnect.identity.domain.AccountStatus;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserSearch;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.identity.web.IdentityDtos.CreateStaffRequest;
import com.agriconnect.identity.web.IdentityDtos.RoleAssignmentRequest;
import com.agriconnect.identity.web.IdentityDtos.StatusChangeRequest;
import com.agriconnect.identity.web.IdentityDtos.TemporaryPasswordResponse;
import com.agriconnect.identity.web.IdentityDtos.UserSummary;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.web.PageResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
public class UserAdminController {

    private final UserAdministrationService administration;
    private final CurrentUserProvider currentUser;

    public UserAdminController(UserAdministrationService administration, CurrentUserProvider currentUser) {
        this.administration = administration;
        this.currentUser = currentUser;
    }

    @GetMapping
    public PageResponse<UserSummary> search(@RequestParam(required = false) String q,
                                            @RequestParam(required = false) Role role,
                                            @RequestParam(required = false) AccountStatus status,
                                            @RequestParam(required = false) Integer page,
                                            @RequestParam(required = false) Integer size) {
        currentUser.requireRole(Role.ADMIN);
        var result = administration.search(new UserSearch(q, role, status), PageRequest.of(page, size));
        return PageResponse.from(result.map(UserSummary::from));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserSummary createStaff(@RequestBody CreateStaffRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        var created = administration.createStaff(admin, new NewStaffUser(request.fullName(), request.email(),
                request.mobile(), request.password(), request.role()));
        return UserSummary.from(created);
    }

    @PutMapping("/{userId}/status")
    public UserSummary changeStatus(@PathVariable long userId, @RequestBody StatusChangeRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return UserSummary.from(administration.changeStatus(admin, userId, request.active(), request.reason()));
    }

    @PutMapping("/{userId}/roles")
    public UserSummary assignRoles(@PathVariable long userId, @RequestBody RoleAssignmentRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return UserSummary.from(administration.assignRoles(admin, userId, request.roles()));
    }

    @PostMapping("/{userId}/reset-password")
    public TemporaryPasswordResponse resetPassword(@PathVariable long userId) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return new TemporaryPasswordResponse(administration.resetPassword(admin, userId));
    }
}
