package com.agriconnect.requirement.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.agriconnect.centre.application.CentreMasterService;
import com.agriconnect.location.application.LocationService;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.requirement.application.CropRequirementService.NewRequirement;
import com.agriconnect.requirement.domain.CropRequirement;
import com.agriconnect.requirement.domain.CropRequirementRepository;
import com.agriconnect.requirement.domain.RequirementStatus;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.support.InMemoryCodeSequence;
import com.agriconnect.support.InMemoryLocationRepository;
import com.agriconnect.support.OperationsFixture;
import com.agriconnect.support.TestPlaces;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CropRequirementServiceTest {

    private final OperationsFixture f = new OperationsFixture();
    private final InMemoryRequirements requirements = new InMemoryRequirements(f);
    private final CropRequirementService service = new CropRequirementService(requirements, f.access,
            new CentreMasterService(f.centres, f.assignments, new LocationService(new InMemoryLocationRepository(),
                    f.audit), new InMemoryCodeSequence(), f.audit),
            f.centres, f.centreCrops, f.crops, f.farmers, f.notifier, f.audit, f.clock);

    private NewRequirement wheat(String quantity) {
        return new NewRequirement(f.centreId, f.wheatId, quantity == null ? null : new BigDecimal(quantity),
                OperationsFixture.TODAY, OperationsFixture.TODAY.plusDays(10), "Bring dry grain.");
    }

    @Test
    void publishingNotifiesFarmersInTheDistrictWhoGrowTheCrop() {
        f.farmers.growers.put(TestPlaces.KURNOOL.districtId(), Map.of(f.wheatId, List.of(f.farmer.userId())));

        var published = service.publish(f.manager, wheat("500"));

        assertEquals(1, published.requirement().farmersNotified());
        var sent = f.notifier.of(NotificationCategory.CROP_REQUIREMENT);
        assertEquals(1, sent.size());
        assertEquals(f.farmer.userId(), sent.getFirst().target());
        assertEquals("Wheat needed at Kurnool Yard", sent.getFirst().title());
        assertEquals("Kurnool Yard needs Wheat (500 quintal) from 9 Dec to 19 Dec. Bring dry grain.",
                sent.getFirst().body());
        assertEquals("CROP_REQUIREMENT_PUBLISHED", f.audit.actions().getLast());
    }

    @Test
    void farmersSeeCurrentRequirementsInTheirDistrictOnly() {
        service.publish(f.manager, wheat(null));

        assertEquals(1, service.forFarmer(f.farmer).size());
        f.clock.set(OperationsFixture.TODAY.plusDays(11).atTime(9, 0));
        assertEquals(0, service.forFarmer(f.farmer).size());
    }

    @Test
    void onlyManagersOfTheCentreMayPublishAndOnlyForAcceptedCrops() {
        assertThrows(ForbiddenException.class, () -> service.publish(f.officer, wheat("10")));
        var existing = f.centreCrops.find(f.centreId, f.wheatId).orElseThrow();
        f.centreCrops.save(new com.agriconnect.centre.domain.CentreCrop(existing.id(), f.centreId, f.wheatId, false),
                f.admin.userId());
        var ex = assertThrows(ValidationException.class, () -> service.publish(f.admin, wheat("10")));
        assertEquals("cropId", ex.fieldErrors().getFirst().field());
    }

    @Test
    void datesAndQuantityAreChecked() {
        var backwards = new NewRequirement(f.centreId, f.wheatId, null, OperationsFixture.TODAY.plusDays(5),
                OperationsFixture.TODAY, null);
        assertEquals("neededTo", assertThrows(ValidationException.class,
                () -> service.publish(f.manager, backwards)).fieldErrors().getFirst().field());
        assertEquals("quantity", assertThrows(ValidationException.class,
                () -> service.publish(f.manager, wheat("0"))).fieldErrors().getFirst().field());
    }

    @Test
    void aClosedRequirementStopsShowingAndCannotBeClosedTwice() {
        long id = service.publish(f.manager, wheat("5")).requirement().id();

        service.close(f.manager, id);

        assertEquals(0, service.forFarmer(f.farmer).size());
        assertEquals(1, service.forStaff(f.manager, f.centreId, false).size());
        assertThrows(ConflictException.class, () -> service.close(f.manager, id));
    }

    /** Joins on the fixture's centres to answer the district query. */
    private static final class InMemoryRequirements implements CropRequirementRepository {
        private final List<CropRequirement> rows = new ArrayList<>();
        private final OperationsFixture f;
        private long nextId = 1;

        InMemoryRequirements(OperationsFixture f) {
            this.f = f;
        }

        @Override
        public Optional<CropRequirement> findById(long id) {
            return rows.stream().filter(r -> r.id() == id).findFirst();
        }

        @Override
        public List<CropRequirement> findByCentres(Collection<Long> centreIds, boolean currentOnly, LocalDate today) {
            return rows.stream().filter(r -> centreIds.contains(r.centreId()))
                    .filter(r -> !currentOnly || r.isCurrent(today))
                    .sorted(Comparator.comparing(CropRequirement::id).reversed()).toList();
        }

        @Override
        public List<CropRequirement> findCurrentInDistrict(long districtId, LocalDate today) {
            return rows.stream().filter(r -> r.isCurrent(today))
                    .filter(r -> f.centres.findById(r.centreId()).map(c -> c.districtId() == districtId && c.active())
                            .orElse(false)).toList();
        }

        @Override
        public CropRequirement save(CropRequirement r) {
            CropRequirement stored = new CropRequirement(r.id() == null ? nextId++ : r.id(), r.centreId(), r.cropId(),
                    r.quantity(), r.neededFrom(), r.neededTo(), r.note(), r.status(), r.farmersNotified(),
                    r.createdBy(), r.createdAt(), r.closedBy(), r.closedAt());
            rows.removeIf(x -> x.id().equals(stored.id()));
            rows.add(stored);
            return stored;
        }
    }

    @Test
    void statusStartsOpen() {
        assertEquals(RequirementStatus.OPEN, service.publish(f.admin, wheat("1")).requirement().status());
    }
}
