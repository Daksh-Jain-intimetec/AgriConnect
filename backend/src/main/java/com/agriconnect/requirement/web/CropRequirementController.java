package com.agriconnect.requirement.web;

import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.security.CurrentUserProvider;
import com.agriconnect.requirement.application.CropRequirementService;
import com.agriconnect.requirement.application.CropRequirementService.NewRequirement;
import com.agriconnect.requirement.application.CropRequirementService.RequirementDetails;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CropRequirementController {

    private final CropRequirementService service;
    private final CurrentUserProvider currentUser;

    public CropRequirementController(CropRequirementService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** Managers and admins: requirements at their centres. */
    @GetMapping("/api/crop-requirements")
    public List<RequirementView> forStaff(@RequestParam(required = false) Long centreId,
                                          @RequestParam(required = false) Boolean currentOnly) {
        return service.forStaff(currentUser.current(), centreId, Boolean.TRUE.equals(currentOnly)).stream()
                .map(RequirementView::from).toList();
    }

    @PostMapping("/api/crop-requirements")
    @ResponseStatus(HttpStatus.CREATED)
    public RequirementView publish(@RequestBody NewRequirement request) {
        return RequirementView.from(service.publish(currentUser.current(), request));
    }

    @PostMapping("/api/crop-requirements/{id}/close")
    public RequirementView close(@PathVariable long id) {
        return RequirementView.from(service.close(currentUser.current(), id));
    }

    /** Farmers: current requirements at centres in their district. */
    @GetMapping("/api/farmer/crop-requirements")
    public List<RequirementView> forFarmer() {
        return service.forFarmer(currentUser.requireRole(Role.FARMER)).stream().map(RequirementView::from).toList();
    }

    public record RequirementView(long id, long centreId, String centreCode, String centreName, String place,
                                  long cropId, String cropName, String unit, BigDecimal quantity,
                                  LocalDate neededFrom, LocalDate neededTo, String note, String status,
                                  int farmersNotified, Instant createdAt) {
        static RequirementView from(RequirementDetails d) {
            var r = d.requirement();
            return new RequirementView(r.id(), d.centre().id(), d.centre().code(), d.centre().name(),
                    d.centre().location().label(), d.crop().id(), d.crop().name(), d.crop().unit().name(),
                    r.quantity(), r.neededFrom(), r.neededTo(), r.note(), r.status().name(), r.farmersNotified(),
                    r.createdAt());
        }
    }
}
