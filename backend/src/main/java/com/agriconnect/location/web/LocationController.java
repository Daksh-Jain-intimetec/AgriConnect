package com.agriconnect.location.web;

import com.agriconnect.location.application.LocationService;
import com.agriconnect.location.web.LocationDtos.OptionView;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public picklists: registration needs them before anyone has signed in. Only active entries are listed. */
@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locations;

    public LocationController(LocationService locations) {
        this.locations = locations;
    }

    @GetMapping("/states")
    public List<OptionView> states() {
        return locations.states(false).stream().map(OptionView::from).toList();
    }

    @GetMapping("/states/{stateId}/districts")
    public List<OptionView> districts(@PathVariable long stateId) {
        return locations.districts(stateId, false).stream().map(OptionView::from).toList();
    }

    @GetMapping("/districts/{districtId}/villages")
    public List<OptionView> villages(@PathVariable long districtId) {
        return locations.villages(districtId, false).stream().map(OptionView::from).toList();
    }
}
