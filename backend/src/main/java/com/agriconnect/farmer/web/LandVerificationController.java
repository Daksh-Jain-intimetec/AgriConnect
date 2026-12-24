package com.agriconnect.farmer.web;

import com.agriconnect.farmer.application.LandVerificationService;
import com.agriconnect.farmer.application.LandVerificationService.ReviewItem;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.farmer.web.FarmerDtos.LandRecordView;
import com.agriconnect.farmer.web.FarmerDtos.ReasonRequest;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.web.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/land-verification")
public class LandVerificationController {

    private final LandVerificationService service;
    private final CurrentUserProvider currentUser;

    public LandVerificationController(LandVerificationService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public PageResponse<ReviewView> queue(@RequestParam(required = false) VerificationStatus status,
                                          @RequestParam(required = false) Integer page,
                                          @RequestParam(required = false) Integer size) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return PageResponse.from(service.queue(admin, status, PageRequest.of(page, size)).map(ReviewView::from));
    }

    @PostMapping("/{landRecordId}/approve")
    public void approve(@PathVariable long landRecordId) {
        service.approve(currentUser.requireRole(Role.ADMIN), landRecordId);
    }

    @PostMapping("/{landRecordId}/reject")
    public void reject(@PathVariable long landRecordId, @RequestBody ReasonRequest request) {
        service.reject(currentUser.requireRole(Role.ADMIN), landRecordId, request == null ? null : request.reason());
    }

    public record ReviewView(LandRecordView land, Long farmerUserId, String farmerCode, String farmerName,
                             String farmerMobile, String farmerVerification) {
        static ReviewView from(ReviewItem item) {
            return new ReviewView(LandRecordView.from(item.land()),
                    item.account() == null ? null : item.account().id(),
                    item.farmer() == null ? null : item.farmer().farmerCode(),
                    item.account() == null ? null : item.account().fullName(),
                    item.account() == null ? null : item.account().mobile(),
                    item.farmer() == null ? null : item.farmer().verificationStatus().name());
        }
    }
}
