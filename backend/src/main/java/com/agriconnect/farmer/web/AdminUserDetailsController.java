package com.agriconnect.farmer.web;

import com.agriconnect.farmer.application.AdminUserEditService;
import com.agriconnect.farmer.application.AdminUserEditService.UserDetails;
import com.agriconnect.farmer.application.AdminUserEditService.UserEdit;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.farmer.web.FarmerDtos.LandRecordView;
import com.agriconnect.farmer.web.FarmerDtos.OnboardingView;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.location.web.LocationDtos.PlaceView;
import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users/{userId}/details")
public class AdminUserDetailsController {

    private final AdminUserEditService service;
    private final CurrentUserProvider currentUser;

    public AdminUserDetailsController(AdminUserEditService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public DetailsView get(@PathVariable long userId) {
        return DetailsView.from(service.get(currentUser.requireRole(Role.ADMIN), userId));
    }

    @PutMapping
    public DetailsView update(@PathVariable long userId, @RequestBody EditRequest request) {
        var edit = new UserEdit(request.fullName(), request.email(), request.mobile(),
                new LocationSelection(request.stateId(), request.districtId(), request.villageId()),
                request.verificationStatus(), request.reason());
        return DetailsView.from(service.update(currentUser.requireRole(Role.ADMIN), userId, edit));
    }

    public record EditRequest(String fullName, String email, String mobile, Long stateId, Long districtId,
                              Long villageId, VerificationStatus verificationStatus, String reason) {
    }

    public record FarmerView(long profileId, String farmerCode, PlaceView place, String verificationStatus,
                             Instant mobileVerifiedAt, OnboardingView onboarding, List<LandRecordView> lands) {
    }

    public record DetailsView(long id, String fullName, String email, String mobile, String status,
                              List<String> roles, Instant createdAt, FarmerView farmer) {
        static DetailsView from(UserDetails d) {
            var a = d.account();
            FarmerView farmer = d.profile() == null ? null : new FarmerView(d.profile().id(),
                    d.profile().farmerCode(), PlaceView.from(d.profile().location()),
                    d.profile().verificationStatus().name(), d.profile().mobileVerifiedAt(),
                    OnboardingView.from(d.onboarding()), d.lands().stream().map(LandRecordView::from).toList());
            return new DetailsView(a.id(), a.fullName(), a.email(), a.mobile(), a.status().name(),
                    a.roles().stream().map(Role::name).sorted().toList(), a.createdAt(), farmer);
        }
    }
}
