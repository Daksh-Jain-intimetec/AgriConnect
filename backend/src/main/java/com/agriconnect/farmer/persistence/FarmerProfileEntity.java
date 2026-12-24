package com.agriconnect.farmer.persistence;

import com.agriconnect.location.persistence.DistrictEntity;
import com.agriconnect.location.persistence.VillageEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;

@Entity
@Table(name = "farmer_profiles")
public class FarmerProfileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "farmer_code", nullable = false, updatable = false)
    private String farmerCode;

    @Column(name = "state_id", nullable = false)
    private Long stateId;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "district_id", nullable = false)
    private DistrictEntity district;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "village_id")
    private VillageEntity village;

    @Column(name = "verification_status", nullable = false)
    private String verificationStatus;

    @Column(name = "mobile_verified_at")
    private LocalDateTime mobileVerifiedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private long version;

    protected FarmerProfileEntity() {
    }

    public FarmerProfileEntity(Long userId, String farmerCode, LocalDateTime createdAt) {
        this.userId = userId;
        this.farmerCode = farmerCode;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getFarmerCode() { return farmerCode; }
    public void setStateId(Long stateId) { this.stateId = stateId; }
    public DistrictEntity getDistrict() { return district; }
    public void setDistrict(DistrictEntity district) { this.district = district; }
    public VillageEntity getVillage() { return village; }
    public void setVillage(VillageEntity village) { this.village = village; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public LocalDateTime getMobileVerifiedAt() { return mobileVerifiedAt; }
    public void setMobileVerifiedAt(LocalDateTime mobileVerifiedAt) { this.mobileVerifiedAt = mobileVerifiedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
