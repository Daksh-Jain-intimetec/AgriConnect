package com.agriconnect.requirement.application;

import com.agriconnect.audit.domain.AuditEntry;
import com.agriconnect.audit.domain.AuditRecorder;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.application.CentreMasterService;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.notification.domain.NotificationCategory;
import com.agriconnect.notification.domain.Notifier;
import com.agriconnect.requirement.domain.CropRequirement;
import com.agriconnect.requirement.domain.CropRequirementRepository;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.shared.domain.Validator;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Centres publish what crops they need. Publishing notifies every active farmer in the centre's district who has
 * declared the crop; farmers also see all current requirements in their district.
 */
@Service
public class CropRequirementService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM");

    private final CropRequirementRepository requirements;
    private final CentreAccessPolicy access;
    private final CentreMasterService centreMaster;
    private final CentreRepository centres;
    private final CentreCropRepository centreCrops;
    private final CropRepository crops;
    private final FarmerProfileRepository farmers;
    private final Notifier notifier;
    private final AuditRecorder audit;
    private final Clock clock;

    public CropRequirementService(CropRequirementRepository requirements, CentreAccessPolicy access,
                                  CentreMasterService centreMaster, CentreRepository centres,
                                  CentreCropRepository centreCrops, CropRepository crops,
                                  FarmerProfileRepository farmers, Notifier notifier, AuditRecorder audit,
                                  Clock clock) {
        this.requirements = requirements;
        this.access = access;
        this.centreMaster = centreMaster;
        this.centres = centres;
        this.centreCrops = centreCrops;
        this.crops = crops;
        this.farmers = farmers;
        this.notifier = notifier;
        this.audit = audit;
        this.clock = clock;
    }

    /** Requirements at the centres the user manages (admins: all active centres), newest first. */
    @Transactional(readOnly = true)
    public List<RequirementDetails> forStaff(AuthenticatedUser user, Long centreId, boolean currentOnly) {
        List<Long> centreIds = centreId != null
                ? List.of(access.requireView(user, centreId).id())
                : centreMaster.myCentres(user).stream().map(c -> c.centre().id()).toList();
        return details(requirements.findByCentres(centreIds, currentOnly, today()));
    }

    @Transactional(readOnly = true)
    public List<RequirementDetails> forFarmer(AuthenticatedUser user) {
        FarmerProfile farmer = farmers.findByUserId(user.userId())
                .orElseThrow(() -> new NotFoundException("Farmer profile for user", user.userId()));
        return details(requirements.findCurrentInDistrict(farmer.districtId(), today()));
    }

    @Transactional
    public RequirementDetails publish(AuthenticatedUser user, NewRequirement request) {
        new Validator()
                .required("centreId", request.centreId(), "Centre")
                .required("cropId", request.cropId(), "Crop")
                .throwIfInvalid();
        Centre centre = access.requireManage(user, request.centreId());
        if (!centre.active()) {
            throw new ConflictException("CENTRE_INACTIVE", "This centre is inactive.");
        }
        Crop crop = crops.findById(request.cropId()).filter(Crop::active)
                .orElseThrow(() -> ValidationException.single("cropId", "Choose an active crop."));
        boolean accepting = centreCrops.find(centre.id(), crop.id()).map(CentreCrop::accepting).orElse(false);
        if (!accepting) {
            throw ValidationException.single("cropId",
                    centre.name() + " does not accept " + crop.name() + ". Turn it on under crop acceptance first.");
        }
        CropRequirement saved = requirements.save(CropRequirement.publish(centre.id(), crop.id(), request.quantity(),
                request.neededFrom(), request.neededTo(), request.note(), user.userId(), today(), clock.instant()));
        List<Long> recipients = farmers.activeUserIdsGrowing(centre.districtId(), crop.id());
        String body = centre.name() + " needs " + crop.name()
                + (saved.quantity() == null ? "" : " (" + saved.quantity().stripTrailingZeros().toPlainString() + " "
                        + crop.unit().name().toLowerCase(java.util.Locale.ROOT) + ")")
                + " from " + DAY.format(saved.neededFrom()) + " to " + DAY.format(saved.neededTo()) + "."
                + (saved.note() == null ? "" : " " + saved.note());
        for (Long userId : recipients) {
            notifier.toUser(userId, NotificationCategory.CROP_REQUIREMENT, crop.name() + " needed at " + centre.name(),
                    body.length() > 500 ? body.substring(0, 497) + "..." : body, "/farmer/requirements");
        }
        CropRequirement counted = requirements.save(saved.notified(recipients.size()));
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("centreId", centre.id());
        after.put("cropId", crop.id());
        after.put("neededFrom", saved.neededFrom().toString());
        after.put("neededTo", saved.neededTo().toString());
        after.put("farmersNotified", recipients.size());
        audit.record(AuditEntry.of(user.userId(), "CROP_REQUIREMENT_PUBLISHED", "CropRequirement", counted.id())
                .withChange(null, after));
        return new RequirementDetails(counted, centre, crop);
    }

    @Transactional
    public RequirementDetails close(AuthenticatedUser user, long requirementId) {
        CropRequirement requirement = requirements.findById(requirementId)
                .orElseThrow(() -> new NotFoundException("Crop requirement", requirementId));
        Centre centre = access.requireManage(user, requirement.centreId());
        CropRequirement saved = requirements.save(requirement.close(user.userId(), clock.instant()));
        audit.record(AuditEntry.of(user.userId(), "CROP_REQUIREMENT_CLOSED", "CropRequirement", requirementId));
        Crop crop = crops.findById(saved.cropId()).orElseThrow();
        return new RequirementDetails(saved, centre, crop);
    }

    private List<RequirementDetails> details(List<CropRequirement> list) {
        Map<Long, Centre> centresById = centres.findByIds(list.stream().map(CropRequirement::centreId)
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(Centre::id, Function.identity()));
        Map<Long, Crop> cropsById = crops.findAll().stream().collect(Collectors.toMap(Crop::id, Function.identity()));
        return list.stream()
                .filter(r -> centresById.containsKey(r.centreId()) && cropsById.containsKey(r.cropId()))
                .map(r -> new RequirementDetails(r, centresById.get(r.centreId()), cropsById.get(r.cropId())))
                .toList();
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    public record NewRequirement(Long centreId, Long cropId, BigDecimal quantity, LocalDate neededFrom,
                                 LocalDate neededTo, String note) {
    }

    public record RequirementDetails(CropRequirement requirement, Centre centre, Crop crop) {
    }
}
