package com.agriconnect.farmer.domain;

import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.ForbiddenException;
import java.math.BigDecimal;
import java.util.Objects;

/** A crop the farmer says they grow, with season and area. */
public final class DeclaredCrop {

    private final Long id;
    private final long farmerId;
    private final long cropId;
    private final Season season;
    private final BigDecimal areaAcres;
    private final boolean active;

    public DeclaredCrop(Long id, long farmerId, long cropId, Season season, BigDecimal areaAcres, boolean active) {
        this.id = id;
        this.farmerId = farmerId;
        this.cropId = cropId;
        this.season = Objects.requireNonNull(season);
        this.areaAcres = Objects.requireNonNull(areaAcres);
        this.active = active;
    }

    public static DeclaredCrop declare(long farmerId, long cropId, Season season, BigDecimal areaAcres) {
        return new DeclaredCrop(null, farmerId, cropId, season, areaAcres, true);
    }

    public DeclaredCrop deactivate() {
        if (!active) {
            throw new ConflictException("ALREADY_REMOVED", "This crop declaration has already been removed.");
        }
        return new DeclaredCrop(id, farmerId, cropId, season, areaAcres, false);
    }

    public void requireOwnedBy(long farmerProfileId) {
        if (farmerId != farmerProfileId) {
            throw new ForbiddenException("This crop declaration belongs to another farmer.");
        }
    }

    public Long id() { return id; }
    public long farmerId() { return farmerId; }
    public long cropId() { return cropId; }
    public Season season() { return season; }
    public BigDecimal areaAcres() { return areaAcres; }
    public boolean active() { return active; }
}
