package com.agriconnect.support;

import com.agriconnect.location.domain.District;
import com.agriconnect.location.domain.LocationRepository;
import com.agriconnect.location.domain.State;
import com.agriconnect.location.domain.Village;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class InMemoryLocationRepository implements LocationRepository {

    private final Map<Long, State> states = new LinkedHashMap<>();
    private final Map<Long, District> districts = new LinkedHashMap<>();
    private final Map<Long, Village> villages = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public List<State> states(boolean activeOnly) {
        return states.values().stream().filter(s -> !activeOnly || s.active())
                .sorted(Comparator.comparing(State::name)).toList();
    }

    @Override
    public List<District> districts(long stateId, boolean activeOnly) {
        return districts.values().stream().filter(d -> d.stateId() == stateId).filter(d -> !activeOnly || d.active())
                .sorted(Comparator.comparing(District::name)).toList();
    }

    @Override
    public List<Village> villages(long districtId, boolean activeOnly) {
        return villages.values().stream().filter(v -> v.districtId() == districtId)
                .filter(v -> !activeOnly || v.active()).sorted(Comparator.comparing(Village::name)).toList();
    }

    @Override
    public Optional<State> state(long id) {
        return Optional.ofNullable(states.get(id));
    }

    @Override
    public Optional<District> district(long id) {
        return Optional.ofNullable(districts.get(id));
    }

    @Override
    public Optional<Village> village(long id) {
        return Optional.ofNullable(villages.get(id));
    }

    @Override
    public boolean stateNameTaken(String name, Long exceptId) {
        return states.values().stream().anyMatch(s -> s.name().equalsIgnoreCase(name) && !Objects.equals(s.id(), exceptId));
    }

    @Override
    public boolean districtNameTaken(long stateId, String name, Long exceptId) {
        return districts.values().stream().anyMatch(d -> d.stateId() == stateId && d.name().equalsIgnoreCase(name)
                && !Objects.equals(d.id(), exceptId));
    }

    @Override
    public boolean villageNameTaken(long districtId, String name, Long exceptId) {
        return villages.values().stream().anyMatch(v -> v.districtId() == districtId && v.name().equalsIgnoreCase(name)
                && !Objects.equals(v.id(), exceptId));
    }

    @Override
    public State save(State state) {
        State stored = new State(state.id() == null ? nextId++ : state.id(), state.name(), state.active());
        states.put(stored.id(), stored);
        return stored;
    }

    @Override
    public District save(District district) {
        District stored = new District(district.id() == null ? nextId++ : district.id(), district.stateId(),
                district.name(), district.active());
        districts.put(stored.id(), stored);
        return stored;
    }

    @Override
    public Village save(Village village) {
        Village stored = new Village(village.id() == null ? nextId++ : village.id(), village.districtId(),
                village.name(), village.active());
        villages.put(stored.id(), stored);
        return stored;
    }
}
