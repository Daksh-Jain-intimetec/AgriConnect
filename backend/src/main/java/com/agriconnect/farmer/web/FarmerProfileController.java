package com.agriconnect.farmer.web;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.application.FarmerProfileService;
import com.agriconnect.farmer.application.FarmerProfileService.ProfileUpdate;
import com.agriconnect.farmer.web.FarmerDtos.DeclaredCropRequest;
import com.agriconnect.farmer.web.FarmerDtos.DeclaredCropView;
import com.agriconnect.farmer.web.FarmerDtos.LandRecordRequest;
import com.agriconnect.farmer.web.FarmerDtos.LandRecordView;
import com.agriconnect.farmer.web.FarmerDtos.ProfileUpdateRequest;
import com.agriconnect.farmer.web.FarmerDtos.ProfileView;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/farmer")
public class FarmerProfileController {

    private final FarmerProfileService service;
    private final CropRepository crops;
    private final CurrentUserProvider currentUser;

    public FarmerProfileController(FarmerProfileService service, CropRepository crops,
                                   CurrentUserProvider currentUser) {
        this.service = service;
        this.crops = crops;
        this.currentUser = currentUser;
    }

    @GetMapping("/profile")
    public ProfileView profile() {
        return ProfileView.from(service.profile(farmer()));
    }

    @PutMapping("/profile")
    public ProfileView updateProfile(@RequestBody ProfileUpdateRequest request) {
        var update = new ProfileUpdate(request.fullName(), request.email(), request.mobile(), request.village(),
                request.district(), request.state());
        return ProfileView.from(service.updateProfile(farmer(), update));
    }

    @GetMapping("/land-records")
    public List<LandRecordView> landRecords() {
        return service.landRecords(farmer()).stream().map(LandRecordView::from).toList();
    }

    @PostMapping("/land-records")
    @ResponseStatus(HttpStatus.CREATED)
    public LandRecordView addLandRecord(@RequestBody LandRecordRequest request) {
        return LandRecordView.from(service.addLandRecord(farmer(), request.surveyNumber(), request.village(),
                request.areaAcres()));
    }

    @PostMapping("/land-records/{id}/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeLandRecord(@PathVariable long id) {
        service.removeLandRecord(farmer(), id);
    }

    @GetMapping("/crops")
    public List<DeclaredCropView> declaredCrops() {
        Map<Long, String> names = cropNames();
        return service.declaredCrops(farmer()).stream()
                .map(crop -> DeclaredCropView.from(crop, names.getOrDefault(crop.cropId(), "Unknown crop")))
                .toList();
    }

    @PostMapping("/crops")
    @ResponseStatus(HttpStatus.CREATED)
    public DeclaredCropView declareCrop(@RequestBody DeclaredCropRequest request) {
        var saved = service.declareCrop(farmer(), request.cropId(), request.season(), request.areaAcres());
        String name = crops.findById(saved.cropId()).map(Crop::name).orElse("Unknown crop");
        return DeclaredCropView.from(saved, name);
    }

    @PostMapping("/crops/{id}/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDeclaredCrop(@PathVariable long id) {
        service.removeDeclaredCrop(farmer(), id);
    }

    private com.agriconnect.identity.domain.AuthenticatedUser farmer() {
        return currentUser.requireRole(Role.FARMER);
    }

    private Map<Long, String> cropNames() {
        return crops.findAllActive().stream().collect(Collectors.toMap(Crop::id, Crop::name, (a, b) -> a));
    }
}
