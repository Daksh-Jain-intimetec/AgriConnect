package com.agriconnect.crop.web;

import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.crop.domain.QualityParameter;
import java.util.List;

public final class CropDtos {

    private CropDtos() {
    }

    /** Public catalogue entry. */
    public record CropView(long id, String code, String name, String unit) {
        public static CropView from(Crop crop) {
            return new CropView(crop.id(), crop.code(), crop.name(), crop.unit().name());
        }
    }

    /** Full master record for the admin screens. */
    public record CropDetail(long id, String code, String name, String unit, List<QualityParameter> qualityParameters,
                             String status) {
        public static CropDetail from(Crop crop) {
            return new CropDetail(crop.id(), crop.code(), crop.name(), crop.unit().name(), crop.qualityParameters(),
                    crop.active() ? "ACTIVE" : "INACTIVE");
        }
    }

    public record CreateCropRequest(String code, String name, CropUnit unit, List<QualityParameter> qualityParameters) {
    }

    public record UpdateCropRequest(String name, List<QualityParameter> qualityParameters) {
    }

    public record StatusChangeRequest(boolean active, String reason) {
    }
}
