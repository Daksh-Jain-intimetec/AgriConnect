package com.agriconnect.centre.web;

import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.application.CentreCropService;
import com.agriconnect.centre.application.CentreMasterService;
import com.agriconnect.centre.application.CentreStaffService;
import com.agriconnect.centre.web.CentreDtos.AcceptanceRequest;
import com.agriconnect.centre.web.CentreDtos.AssignStaffRequest;
import com.agriconnect.centre.web.CentreDtos.CandidateView;
import com.agriconnect.centre.web.CentreDtos.CropAtCentreView;
import com.agriconnect.centre.web.CentreDtos.MyCentreView;
import com.agriconnect.centre.web.CentreDtos.PaymentPermissionRequest;
import com.agriconnect.centre.web.CentreDtos.RatePermissionRequest;
import com.agriconnect.centre.web.CentreDtos.RateRequest;
import com.agriconnect.centre.web.CentreDtos.RateView;
import com.agriconnect.centre.web.CentreDtos.ReasonRequest;
import com.agriconnect.centre.web.CentreDtos.StaffView;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import java.util.List;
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

/**
 * Centre-scoped endpoints shared by admins, managers and officers. The services check the caller's
 * assignment and permission for the centre in the path on every call.
 */
@RestController
@RequestMapping("/api/centres")
public class CentreController {

    private final CentreMasterService centres;
    private final CentreCropService crops;
    private final CentreStaffService staff;
    private final CentreAccessPolicy access;
    private final CurrentUserProvider currentUser;

    public CentreController(CentreMasterService centres, CentreCropService crops, CentreStaffService staff,
                            CentreAccessPolicy access, CurrentUserProvider currentUser) {
        this.centres = centres;
        this.crops = crops;
        this.staff = staff;
        this.access = access;
        this.currentUser = currentUser;
    }

    @GetMapping("/mine")
    public List<MyCentreView> myCentres() {
        return centres.myCentres(currentUser.current()).stream().map(MyCentreView::from).toList();
    }

    @GetMapping("/{centreId}")
    public MyCentreView centre(@PathVariable long centreId) {
        var user = currentUser.current();
        var centre = access.requireView(user, centreId);
        return MyCentreView.from(new CentreMasterService.CentreWithPermissions(centre,
                access.permissions(user, centreId)));
    }

    @GetMapping("/{centreId}/crops")
    public List<CropAtCentreView> crops(@PathVariable long centreId) {
        var today = crops.today();
        return crops.overview(currentUser.current(), centreId).stream()
                .map(item -> CropAtCentreView.from(item, today)).toList();
    }

    @PutMapping("/{centreId}/crops/{cropId}/acceptance")
    public CropAtCentreView setAcceptance(@PathVariable long centreId, @PathVariable long cropId,
                                          @RequestBody AcceptanceRequest request) {
        var result = crops.setAccepting(currentUser.current(), centreId, cropId, request.accepting());
        return CropAtCentreView.from(result, crops.today());
    }

    @GetMapping("/{centreId}/crops/{cropId}/rates")
    public List<RateView> rates(@PathVariable long centreId, @PathVariable long cropId) {
        var today = crops.today();
        return crops.rateHistory(currentUser.current(), centreId, cropId).stream()
                .map(rate -> RateView.from(rate, today)).toList();
    }

    @PostMapping("/{centreId}/crops/{cropId}/rates")
    @ResponseStatus(HttpStatus.CREATED)
    public RateView addRate(@PathVariable long centreId, @PathVariable long cropId, @RequestBody RateRequest request) {
        return RateView.from(crops.addRate(currentUser.current(), centreId, cropId, request.toTerms()), crops.today());
    }

    @PutMapping("/{centreId}/rates/{rateId}")
    public RateView reviseRate(@PathVariable long centreId, @PathVariable long rateId,
                               @RequestBody RateRequest request) {
        return RateView.from(crops.reviseRate(currentUser.current(), centreId, rateId, request.toTerms()),
                crops.today());
    }

    @PostMapping("/{centreId}/rates/{rateId}/cancel")
    public RateView cancelRate(@PathVariable long centreId, @PathVariable long rateId,
                               @RequestBody(required = false) ReasonRequest request) {
        String reason = request == null ? null : request.reason();
        return RateView.from(crops.cancelRate(currentUser.current(), centreId, rateId, reason), crops.today());
    }

    @GetMapping("/{centreId}/staff")
    public List<StaffView> staff(@PathVariable long centreId) {
        return staff.staff(currentUser.current(), centreId).stream().map(StaffView::from).toList();
    }

    @GetMapping("/{centreId}/staff/candidates")
    public List<CandidateView> candidates(@PathVariable long centreId, @RequestParam(required = false) Role role,
                                          @RequestParam(required = false) String q) {
        return staff.candidates(currentUser.current(), centreId, role, q).stream().map(CandidateView::from).toList();
    }

    @PostMapping("/{centreId}/staff")
    @ResponseStatus(HttpStatus.CREATED)
    public StaffView assign(@PathVariable long centreId, @RequestBody AssignStaffRequest request) {
        return StaffView.from(staff.assign(currentUser.current(), centreId, request.userId(),
                request.canManageRates()));
    }

    @PostMapping("/{centreId}/staff/{userId}/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable long centreId, @PathVariable long userId,
                       @RequestBody(required = false) ReasonRequest request) {
        staff.remove(currentUser.current(), centreId, userId, request == null ? null : request.reason());
    }

    @PutMapping("/{centreId}/staff/{userId}/rate-permission")
    public StaffView setRatePermission(@PathVariable long centreId, @PathVariable long userId,
                                       @RequestBody RatePermissionRequest request) {
        return StaffView.from(staff.setRatePermission(currentUser.current(), centreId, userId,
                request.canManageRates()));
    }

    @PutMapping("/{centreId}/staff/{userId}/payment-permission")
    public StaffView setPaymentPermission(@PathVariable long centreId, @PathVariable long userId,
                                          @RequestBody PaymentPermissionRequest request) {
        return StaffView.from(staff.setPaymentPermission(currentUser.current(), centreId, userId,
                request.canManagePayments()));
    }
}
