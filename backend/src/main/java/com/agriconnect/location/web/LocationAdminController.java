package com.agriconnect.location.web;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.web.LocationDtos.BulkVillagesRequest;
import com.agriconnect.location.web.LocationDtos.BulkVillagesView;
import com.agriconnect.location.web.LocationDtos.NameRequest;
import com.agriconnect.location.web.LocationDtos.OptionView;
import com.agriconnect.location.web.LocationDtos.UpdateRequest;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Location master: admins add, rename and switch off states, districts and villages. Nothing is deleted. */
@RestController
@RequestMapping("/api/admin/locations")
public class LocationAdminController {

    private final LocationService locations;
    private final CurrentUserProvider currentUser;

    public LocationAdminController(LocationService locations, CurrentUserProvider currentUser) {
        this.locations = locations;
        this.currentUser = currentUser;
    }

    @GetMapping("/states")
    public List<OptionView> states() {
        currentUser.requireRole(Role.ADMIN);
        return locations.states(true).stream().map(OptionView::from).toList();
    }

    @GetMapping("/states/{stateId}/districts")
    public List<OptionView> districts(@PathVariable long stateId) {
        currentUser.requireRole(Role.ADMIN);
        return locations.districts(stateId, true).stream().map(OptionView::from).toList();
    }

    @GetMapping("/districts/{districtId}/villages")
    public List<OptionView> villages(@PathVariable long districtId) {
        currentUser.requireRole(Role.ADMIN);
        return locations.villages(districtId, true).stream().map(OptionView::from).toList();
    }

    @PostMapping("/states")
    @ResponseStatus(HttpStatus.CREATED)
    public OptionView addState(@RequestBody NameRequest request) {
        return OptionView.from(locations.addState(currentUser.requireRole(Role.ADMIN), request.name()));
    }

    @PostMapping("/states/{stateId}/districts")
    @ResponseStatus(HttpStatus.CREATED)
    public OptionView addDistrict(@PathVariable long stateId, @RequestBody NameRequest request) {
        return OptionView.from(locations.addDistrict(currentUser.requireRole(Role.ADMIN), stateId, request.name()));
    }

    @PostMapping("/districts/{districtId}/villages")
    public BulkVillagesView addVillages(@PathVariable long districtId, @RequestBody BulkVillagesRequest request) {
        var result = locations.addVillages(currentUser.requireRole(Role.ADMIN), districtId, request.names());
        return new BulkVillagesView(result.added(), result.skipped());
    }

    @PutMapping("/states/{id}")
    public OptionView updateState(@PathVariable long id, @RequestBody UpdateRequest request) {
        return OptionView.from(locations.updateState(currentUser.requireRole(Role.ADMIN), id, request.name(),
                request.active()));
    }

    @PutMapping("/districts/{id}")
    public OptionView updateDistrict(@PathVariable long id, @RequestBody UpdateRequest request) {
        return OptionView.from(locations.updateDistrict(currentUser.requireRole(Role.ADMIN), id, request.name(),
                request.active()));
    }

    @PutMapping("/villages/{id}")
    public OptionView updateVillage(@PathVariable long id, @RequestBody UpdateRequest request) {
        return OptionView.from(locations.updateVillage(currentUser.requireRole(Role.ADMIN), id, request.name(),
                request.active()));
    }
}
