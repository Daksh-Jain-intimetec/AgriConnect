package com.agriconnect.crop.web;

import com.agriconnect.crop.application.CropMasterService;
import com.agriconnect.crop.domain.CropSearch;
import com.agriconnect.crop.web.CropDtos.CreateCropRequest;
import com.agriconnect.crop.web.CropDtos.CropDetail;
import com.agriconnect.crop.web.CropDtos.StatusChangeRequest;
import com.agriconnect.crop.web.CropDtos.UpdateCropRequest;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.shared.domain.PageRequest;
import com.agriconnect.shared.web.PageResponse;
import com.agriconnect.shared.web.StatusFilter;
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
@RequestMapping("/api/admin/crops")
public class CropAdminController {

    private final CropMasterService service;
    private final CurrentUserProvider currentUser;

    public CropAdminController(CropMasterService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public PageResponse<CropDetail> search(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) Integer page,
                                           @RequestParam(required = false) Integer size) {
        currentUser.requireRole(Role.ADMIN);
        var search = new CropSearch(q, StatusFilter.parse(status));
        return PageResponse.from(service.search(search, PageRequest.of(page, size)).map(CropDetail::from));
    }

    @GetMapping("/{cropId}")
    public CropDetail get(@PathVariable long cropId) {
        currentUser.requireRole(Role.ADMIN);
        return CropDetail.from(service.get(cropId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CropDetail create(@RequestBody CreateCropRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return CropDetail.from(service.create(admin, request.code(), request.name(), request.unit(),
                request.qualityParameters()));
    }

    @PutMapping("/{cropId}")
    public CropDetail update(@PathVariable long cropId, @RequestBody UpdateCropRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return CropDetail.from(service.update(admin, cropId, request.name(), request.qualityParameters()));
    }

    @PutMapping("/{cropId}/status")
    public CropDetail changeStatus(@PathVariable long cropId, @RequestBody StatusChangeRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return CropDetail.from(service.changeStatus(admin, cropId, request.active(), request.reason()));
    }
}
