package com.agriconnect.location.persistence;

import com.agriconnect.location.domain.District;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.location.domain.LocationRepository;
import com.agriconnect.location.domain.State;
import com.agriconnect.location.domain.Village;
import com.agriconnect.shared.domain.NotFoundException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class JpaLocationRepository implements LocationRepository {

    private final StateJpaRepository states;
    private final DistrictJpaRepository districts;
    private final VillageJpaRepository villages;
    private final Clock clock;

    public JpaLocationRepository(StateJpaRepository states, DistrictJpaRepository districts,
                                 VillageJpaRepository villages, Clock clock) {
        this.states = states;
        this.districts = districts;
        this.villages = villages;
        this.clock = clock;
    }

    @Override
    public List<State> states(boolean activeOnly) {
        var rows = activeOnly ? states.findByActiveTrueOrderByNameAsc() : states.findAllByOrderByNameAsc();
        return rows.stream().map(JpaLocationRepository::toDomain).toList();
    }

    @Override
    public List<District> districts(long stateId, boolean activeOnly) {
        var rows = activeOnly ? districts.findByStateIdAndActiveTrueOrderByNameAsc(stateId)
                : districts.findByStateIdOrderByNameAsc(stateId);
        return rows.stream().map(JpaLocationRepository::toDomain).toList();
    }

    @Override
    public List<Village> villages(long districtId, boolean activeOnly) {
        var rows = activeOnly ? villages.findByDistrictIdAndActiveTrueOrderByNameAsc(districtId)
                : villages.findByDistrictIdOrderByNameAsc(districtId);
        return rows.stream().map(JpaLocationRepository::toDomain).toList();
    }

    @Override
    public Optional<State> state(long id) {
        return states.findById(id).map(JpaLocationRepository::toDomain);
    }

    @Override
    public Optional<District> district(long id) {
        return districts.findById(id).map(JpaLocationRepository::toDomain);
    }

    @Override
    public Optional<Village> village(long id) {
        return villages.findById(id).map(JpaLocationRepository::toDomain);
    }

    @Override
    public boolean stateNameTaken(String name, Long exceptId) {
        return exceptId == null ? states.existsByNameIgnoreCase(name)
                : states.existsByNameIgnoreCaseAndIdNot(name, exceptId);
    }

    @Override
    public boolean districtNameTaken(long stateId, String name, Long exceptId) {
        return exceptId == null ? districts.existsByStateIdAndNameIgnoreCase(stateId, name)
                : districts.existsByStateIdAndNameIgnoreCaseAndIdNot(stateId, name, exceptId);
    }

    @Override
    public boolean villageNameTaken(long districtId, String name, Long exceptId) {
        return exceptId == null ? villages.existsByDistrictIdAndNameIgnoreCase(districtId, name)
                : villages.existsByDistrictIdAndNameIgnoreCaseAndIdNot(districtId, name, exceptId);
    }

    @Override
    public State save(State state) {
        LocalDateTime now = LocalDateTime.now(clock);
        StateEntity entity = state.id() == null ? new StateEntity(now)
                : states.findById(state.id()).orElseThrow(() -> new NotFoundException("State", state.id()));
        entity.setName(state.name());
        entity.setActive(state.active());
        entity.setUpdatedAt(now);
        return toDomain(states.save(entity));
    }

    @Override
    public District save(District district) {
        LocalDateTime now = LocalDateTime.now(clock);
        DistrictEntity entity = district.id() == null
                ? new DistrictEntity(states.findById(district.stateId())
                        .orElseThrow(() -> new NotFoundException("State", district.stateId())), now)
                : districts.findById(district.id())
                        .orElseThrow(() -> new NotFoundException("District", district.id()));
        entity.setName(district.name());
        entity.setActive(district.active());
        entity.setUpdatedAt(now);
        return toDomain(districts.save(entity));
    }

    @Override
    public Village save(Village village) {
        LocalDateTime now = LocalDateTime.now(clock);
        VillageEntity entity = village.id() == null ? new VillageEntity(village.districtId(), now)
                : villages.findById(village.id()).orElseThrow(() -> new NotFoundException("Village", village.id()));
        entity.setName(village.name());
        entity.setActive(village.active());
        entity.setUpdatedAt(now);
        return toDomain(villages.save(entity));
    }

    /** Builds the place an entity points at. Used by the farmer, land and centre adapters. */
    public static LocationRef toRef(DistrictEntity district, VillageEntity village) {
        StateEntity state = district.getState();
        return new LocationRef(state.getId(), state.getName(), district.getId(), district.getName(),
                village == null ? null : village.getId(), village == null ? null : village.getName());
    }

    private static State toDomain(StateEntity e) {
        return new State(e.getId(), e.getName(), e.isActive());
    }

    private static District toDomain(DistrictEntity e) {
        return new District(e.getId(), e.getState().getId(), e.getName(), e.isActive());
    }

    private static Village toDomain(VillageEntity e) {
        return new Village(e.getId(), e.getDistrictId(), e.getName(), e.isActive());
    }
}
