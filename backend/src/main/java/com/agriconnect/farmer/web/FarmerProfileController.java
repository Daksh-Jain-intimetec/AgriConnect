package com.agriconnect.farmer.web;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.application.FarmerProfileService;
import com.agriconnect.farmer.application.FarmerProfileService.ProfileUpdate;
import com.agriconnect.farmer.application.LandRecordService;
import com.agriconnect.farmer.application.LandRecordService.NewLand;
import com.agriconnect.farmer.domain.Upload;
import com.agriconnect.farmer.web.FarmerDtos.DeclaredCropRequest;
import com.agriconnect.farmer.web.FarmerDtos.DeclaredCropView;
import com.agriconnect.farmer.web.FarmerDtos.LandRecordView;
import com.agriconnect.farmer.web.FarmerDtos.ProfileUpdateRequest;
import com.agriconnect.farmer.web.FarmerDtos.ProfileView;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.shared.domain.ValidationException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/farmer")
public class FarmerProfileController {

    private final FarmerProfileService service;
    private final LandRecordService lands;
    private final CropRepository crops;
    private final CurrentUserProvider currentUser;

    public FarmerProfileController(FarmerProfileService service, LandRecordService lands, CropRepository crops,
                                   CurrentUserProvider currentUser) {
        this.service = service;
        this.lands = lands;
        this.crops = crops;
        this.currentUser = currentUser;
    }

    @GetMapping("/profile")
    public ProfileView profile() {
        return ProfileView.from(service.profile(farmer()));
    }

    @PutMapping("/profile")
    public ProfileView updateProfile(@RequestBody ProfileUpdateRequest request) {
        var update = new ProfileUpdate(request.fullName(), request.email(), request.mobile(), request.location());
        return ProfileView.from(service.updateProfile(farmer(), update));
    }

    @GetMapping("/land-records")
    public List<LandRecordView> landRecords() {
        return lands.mine(farmer()).stream().map(LandRecordView::from).toList();
    }

    /** Multipart form: the record's fields plus one or more files named "files". */
    @PostMapping(path = "/land-records", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public LandRecordView addLandRecord(@RequestParam(required = false) String surveyNumber,
                                        @RequestParam(required = false) Long stateId,
                                        @RequestParam(required = false) Long districtId,
                                        @RequestParam(required = false) Long villageId,
                                        @RequestParam(required = false) String address,
                                        @RequestParam(required = false) String areaAcres,
                                        @RequestParam(name = "files", required = false) List<MultipartFile> files) {
        var request = new NewLand(surveyNumber, new LocationSelection(stateId, districtId, villageId), address,
                decimal(areaAcres));
        return LandRecordView.from(lands.add(farmer(), request, uploads(files)));
    }

    @PostMapping(path = "/land-records/{id}/resubmit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LandRecordView resubmit(@PathVariable long id, @RequestParam(required = false) String address,
                                   @RequestParam(name = "files", required = false) List<MultipartFile> files) {
        return LandRecordView.from(lands.resubmit(farmer(), id, address, uploads(files)));
    }

    @PostMapping(path = "/land-records/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LandRecordView addDocuments(@PathVariable long id,
                                       @RequestParam(name = "files", required = false) List<MultipartFile> files) {
        return LandRecordView.from(lands.addDocuments(farmer(), id, uploads(files)));
    }

    @PostMapping("/land-records/{id}/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeLandRecord(@PathVariable long id) {
        lands.remove(farmer(), id);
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

    private AuthenticatedUser farmer() {
        return currentUser.requireRole(Role.FARMER);
    }

    private Map<Long, String> cropNames() {
        return crops.findAll().stream().collect(Collectors.toMap(Crop::id, Crop::name, (a, b) -> a));
    }

    static List<Upload> uploads(List<MultipartFile> files) {
        List<Upload> uploads = new ArrayList<>();
        if (files == null) {
            return uploads;
        }
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            try {
                uploads.add(new Upload(file.getOriginalFilename(), file.getBytes()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return uploads;
    }

    private static BigDecimal decimal(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            throw ValidationException.single("areaAcres", "Enter the area as a number.");
        }
    }
}
