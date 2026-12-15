package com.agriconnect.farmer.web;

import com.agriconnect.farmer.application.FarmerProfileService.ProfileDetails;
import com.agriconnect.farmer.domain.DeclaredCrop;
import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.Season;
import java.math.BigDecimal;

public final class FarmerDtos {

    private FarmerDtos() {
    }

    public record RegisterRequest(String fullName, String mobile, String email, String village, String district,
                                  String state, String password) {
    }

    public record RegisteredResponse(long userId, String message) {
    }

    public record ProfileView(String fullName, String email, String mobile, String village, String district,
                              String state, String verificationStatus) {

        public static ProfileView from(ProfileDetails details) {
            var account = details.account();
            var profile = details.profile();
            return new ProfileView(account.fullName(), account.email(), account.mobile(), profile.village(),
                    profile.district(), profile.state(), profile.verificationStatus().name());
        }
    }

    public record ProfileUpdateRequest(String fullName, String email, String mobile, String village,
                                       String district, String state) {
    }

    public record LandRecordRequest(String surveyNumber, String village, BigDecimal areaAcres) {
    }

    public record LandRecordView(long id, String surveyNumber, String village, BigDecimal areaAcres,
                                 String verificationStatus) {

        public static LandRecordView from(LandRecord record) {
            return new LandRecordView(record.id(), record.surveyNumber(), record.village(), record.areaAcres(),
                    record.verificationStatus().name());
        }
    }

    public record DeclaredCropRequest(Long cropId, Season season, BigDecimal areaAcres) {
    }

    public record DeclaredCropView(long id, long cropId, String cropName, String season, BigDecimal areaAcres) {

        public static DeclaredCropView from(DeclaredCrop crop, String cropName) {
            return new DeclaredCropView(crop.id(), crop.cropId(), cropName, crop.season().name(), crop.areaAcres());
        }
    }
}
