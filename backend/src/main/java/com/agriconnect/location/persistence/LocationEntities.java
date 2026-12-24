package com.agriconnect.location.persistence;

import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.shared.domain.NotFoundException;
import org.springframework.stereotype.Component;

/** Lets the farmer, land and centre adapters point their rows at location rows. */
@Component
public class LocationEntities {

    private final DistrictJpaRepository districts;
    private final VillageJpaRepository villages;

    public LocationEntities(DistrictJpaRepository districts, VillageJpaRepository villages) {
        this.districts = districts;
        this.villages = villages;
    }

    public DistrictEntity district(LocationRef ref) {
        return districts.findById(ref.districtId())
                .orElseThrow(() -> new NotFoundException("District", ref.districtId()));
    }

    public VillageEntity village(LocationRef ref) {
        if (ref.villageId() == null) {
            return null;
        }
        return villages.findById(ref.villageId()).orElseThrow(() -> new NotFoundException("Village", ref.villageId()));
    }
}
