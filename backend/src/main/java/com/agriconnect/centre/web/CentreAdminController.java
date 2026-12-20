package com.agriconnect.centre.web;

import com.agriconnect.centre.application.CentreMasterService;
import com.agriconnect.centre.domain.CentreSearch;
import com.agriconnect.centre.web.CentreDtos.CentreRequest;
import com.agriconnect.centre.web.CentreDtos.CentreView;
import com.agriconnect.centre.web.CentreDtos.StatusChangeRequest;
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

/** Centre master: admin only (FR-3.2). */
@RestController
@RequestMapping("/api/admin/centres")
public class CentreAdminController {

    private final CentreMasterService service;
    private final CurrentUserProvider currentUser;

    public CentreAdminController(CentreMasterService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public PageResponse<CentreView> search(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) String district,
                                           @RequestParam(required = false) String status,
                                           @RequestParam(required = false) Integer page,
                                           @RequestParam(required = false) Integer size) {
        currentUser.requireRole(Role.ADMIN);
        var search = new CentreSearch(q, district, StatusFilter.parse(status));
        return PageResponse.from(service.search(search, PageRequest.of(page, size)).map(CentreView::from));
    }

    @GetMapping("/{centreId}")
    public CentreView get(@PathVariable long centreId) {
        currentUser.requireRole(Role.ADMIN);
        return CentreView.from(service.get(centreId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CentreView create(@RequestBody CentreRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return CentreView.from(service.create(admin, request.code(), request.name(), request.district(),
                request.location()));
    }

    @PutMapping("/{centreId}")
    public CentreView update(@PathVariable long centreId, @RequestBody CentreRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return CentreView.from(service.update(admin, centreId, request.name(), request.district(),
                request.location()));
    }

    @PutMapping("/{centreId}/status")
    public CentreView changeStatus(@PathVariable long centreId, @RequestBody StatusChangeRequest request) {
        var admin = currentUser.requireRole(Role.ADMIN);
        return CentreView.from(service.changeStatus(admin, centreId, request.active(), request.reason()));
    }
}
