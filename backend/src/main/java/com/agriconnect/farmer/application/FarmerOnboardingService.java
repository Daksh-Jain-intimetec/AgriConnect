package com.agriconnect.farmer.application;

import com.agriconnect.farmer.domain.BookingEligibility;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.LandRecord;
import com.agriconnect.farmer.domain.LandRecordRepository;
import com.agriconnect.farmer.domain.Onboarding;
import com.agriconnect.farmer.domain.VerificationStatus;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.settings.domain.SettingDefinition;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FarmerOnboardingService implements BookingEligibility {

    private final LandRecordRepository lands;
    private final SettingsReader settings;

    public FarmerOnboardingService(LandRecordRepository lands, SettingsReader settings) {
        this.lands = lands;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public Onboarding of(FarmerProfile farmer) {
        List<LandRecord> records = lands.findActiveByFarmer(farmer.id());
        return new Onboarding(settings.flag(SettingDefinition.FARMER_VERIFICATION_ENABLED, true),
                farmer.isVerified(), farmer.verificationStatus() == VerificationStatus.REJECTED, records.size(),
                records.stream().anyMatch(LandRecord::isVerified),
                records.stream().anyMatch(r -> r.verificationStatus() == VerificationStatus.PENDING));
    }

    @Override
    public void requireCanBook(FarmerProfile farmer) {
        of(farmer).requireCanBook();
    }
}
