package com.agriconnect.location.domain;

import java.util.List;
import java.util.Optional;

public interface LocationRepository {

    List<State> states(boolean activeOnly);

    List<District> districts(long stateId, boolean activeOnly);

    List<Village> villages(long districtId, boolean activeOnly);

    Optional<State> state(long id);

    Optional<District> district(long id);

    Optional<Village> village(long id);

    boolean stateNameTaken(String name, Long exceptId);

    boolean districtNameTaken(long stateId, String name, Long exceptId);

    boolean villageNameTaken(long districtId, String name, Long exceptId);

    State save(State state);

    District save(District district);

    Village save(Village village);
}
