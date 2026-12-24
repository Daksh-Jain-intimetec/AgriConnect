package com.agriconnect.farmer.web;

import com.agriconnect.farmer.application.FarmerProfileService.ProfileDetails;
import com.agriconnect.farmer.application.LandRecordService.LandWithDocuments;
import com.agriconnect.farmer.domain.DeclaredCrop;
import com.agriconnect.farmer.domain.LandDocument;
import com.agriconnect.farmer.domain.Onboarding;
import com.agriconnect.farmer.domain.Season;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.location.web.LocationDtos.PlaceView;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class FarmerDtos {

    private FarmerDtos() {
    }

    public record RegisterRequest(String fullName, String mobile, String email, Long stateId, Long districtId,
                                  Long villageId, String password) {
        public LocationSelection location() {
            return new LocationSelection(stateId, districtId, villageId);
        }
    }

    public record RegisteredResponse(long userId, String farmerCode, String message) {
    }

    public record OnboardingView(boolean checksEnabled, boolean mobileVerified, boolean landVerified,
                                 boolean landPending, int landRecords, boolean canBook, String nextStep) {
        public static OnboardingView from(Onboarding o) {
            return new OnboardingView(o.checksEnabled(), o.mobileVerified(), o.landVerified(), o.landPending(),
                    o.landRecords(), o.canBook(), o.nextStep());
        }
    }

    public record ProfileView(String farmerCode, String fullName, String email, String mobile, PlaceView place,
                              String verificationStatus, Instant mobileVerifiedAt, OnboardingView onboarding) {

        public static ProfileView from(ProfileDetails details) {
            var account = details.account();
            var profile = details.profile();
            return new ProfileView(profile.farmerCode(), account.fullName(), account.email(), account.mobile(),
                    PlaceView.from(profile.location()), profile.verificationStatus().name(),
                    profile.mobileVerifiedAt(), OnboardingView.from(details.onboarding()));
        }
    }

    public record ProfileUpdateRequest(String fullName, String email, String mobile, Long stateId, Long districtId,
                                       Long villageId) {
        public LocationSelection location() {
            return new LocationSelection(stateId, districtId, villageId);
        }
    }

    public record DocumentView(long id, String name, String contentType, long sizeBytes, Instant uploadedAt) {
        public static DocumentView from(LandDocument d) {
            return new DocumentView(d.id(), d.originalName(), d.contentType(), d.sizeBytes(), d.uploadedAt());
        }
    }

    public record LandRecordView(long id, String surveyNumber, PlaceView place, String address, BigDecimal areaAcres,
                                 String verificationStatus, String rejectionReason, Instant submittedAt,
                                 Instant reviewedAt, List<DocumentView> documents) {

        public static LandRecordView from(LandWithDocuments item) {
            var r = item.record();
            return new LandRecordView(r.id(), r.surveyNumber(), PlaceView.from(r.location()), r.address(),
                    r.areaAcres(), r.verificationStatus().name(), r.rejectionReason(), r.submittedAt(),
                    r.reviewedAt(), item.documents().stream().map(DocumentView::from).toList());
        }
    }

    public record DeclaredCropRequest(Long cropId, Season season, BigDecimal areaAcres) {
    }

    public record DeclaredCropView(long id, long cropId, String cropName, String season, BigDecimal areaAcres) {

        public static DeclaredCropView from(DeclaredCrop crop, String cropName) {
            return new DeclaredCropView(crop.id(), crop.cropId(), cropName, crop.season().name(), crop.areaAcres());
        }
    }

    public record ReasonRequest(String reason) {
    }
}
