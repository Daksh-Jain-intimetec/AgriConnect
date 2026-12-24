package com.agriconnect.location.web;

import com.agriconnect.location.domain.District;
import com.agriconnect.location.domain.LocationRef;
import com.agriconnect.location.domain.State;
import com.agriconnect.location.domain.Village;
import java.util.List;

public final class LocationDtos {

    private LocationDtos() {
    }

    /** One picklist entry. */
    public record OptionView(long id, String name, boolean active) {
        public static OptionView from(State s) {
            return new OptionView(s.id(), s.name(), s.active());
        }

        public static OptionView from(District d) {
            return new OptionView(d.id(), d.name(), d.active());
        }

        public static OptionView from(Village v) {
            return new OptionView(v.id(), v.name(), v.active());
        }
    }

    /** A stored address as forms and lists need it: the ids for the picklists and the names to show. */
    public record PlaceView(long stateId, String state, long districtId, String district, Long villageId,
                            String village, String label) {
        public static PlaceView from(LocationRef ref) {
            return ref == null ? null : new PlaceView(ref.stateId(), ref.state(), ref.districtId(), ref.district(),
                    ref.villageId(), ref.village(), ref.label());
        }
    }

    public record NameRequest(String name) {
    }

    public record UpdateRequest(String name, Boolean active) {
    }

    public record BulkVillagesRequest(String names) {
    }

    public record BulkVillagesView(List<String> added, List<String> skipped) {
    }
}
