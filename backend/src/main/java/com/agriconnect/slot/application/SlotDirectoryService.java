package com.agriconnect.slot.application;

import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.CentreCropRepository;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateConfigRepository;
import com.agriconnect.centre.domain.RateSchedule;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.shared.domain.ConflictException;
import com.agriconnect.shared.domain.NotFoundException;
import com.agriconnect.shared.domain.ValidationException;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a farmer may book: active centres that accept a crop, and their bookable slots with the rate that will
 * apply on each slot date (FR-4.3, FR-4.4). A slot without an applicable rate is not offered.
 */
@Service
public class SlotDirectoryService {

    public static final int LOOKAHEAD_DAYS = 30;

    private final CentreRepository centres;
    private final CropRepository crops;
    private final CentreCropRepository centreCrops;
    private final RateConfigRepository rates;
    private final SlotRepository slots;
    private final Clock clock;

    public SlotDirectoryService(CentreRepository centres, CropRepository crops, CentreCropRepository centreCrops,
                                RateConfigRepository rates, SlotRepository slots, Clock clock) {
        this.centres = centres;
        this.crops = crops;
        this.centreCrops = centreCrops;
        this.rates = rates;
        this.slots = slots;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<CentreOption> centresFor(Long cropId, Long stateId, Long districtId, String text) {
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        Crop crop = activeCrop(cropId);
        List<Long> centreIds = centreCrops.findAcceptingCrop(crop.id()).stream().map(CentreCrop::centreId).toList();
        LocalDate today = today();
        LocalDateTime now = LocalDateTime.now(clock);
        Map<Long, List<Slot>> slotsByCentre = slots.findOpen(centreIds, crop.id(), today,
                        today.plusDays(LOOKAHEAD_DAYS)).stream()
                .collect(Collectors.groupingBy(Slot::centreId));
        String textFilter = normalise(text);
        return centres.findByIds(centreIds).stream()
                .filter(Centre::active)
                .filter(c -> stateId == null || c.location().stateId() == stateId)
                .filter(c -> districtId == null || c.districtId() == districtId)
                .filter(c -> textFilter == null || c.name().toLowerCase(Locale.ROOT).contains(textFilter)
                        || c.code().toLowerCase(Locale.ROOT).contains(textFilter)
                        || c.address().toLowerCase(Locale.ROOT).contains(textFilter)
                        || c.location().label().toLowerCase(Locale.ROOT).contains(textFilter))
                .map(centre -> {
                    RateSchedule schedule = new RateSchedule(rates.findByCentreAndCrop(centre.id(), crop.id()));
                    List<Slot> bookable = slotsByCentre.getOrDefault(centre.id(), List.of()).stream()
                            .filter(slot -> slot.isBookable(now))
                            .filter(slot -> schedule.rateOn(slot.date()).isPresent())
                            .toList();
                    Optional<LocalDate> next = bookable.stream().map(Slot::date).min(Comparator.naturalOrder());
                    return new CentreOption(centre, crop, schedule.rateOn(today), bookable.size(), next);
                })
                .sorted(Comparator.comparing((CentreOption o) -> o.nextSlotDate().isEmpty())
                        .thenComparing(o -> o.centre().name()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SlotOption> slotsFor(long centreId, Long cropId, LocalDate from, LocalDate to) {
        if (cropId == null) {
            throw ValidationException.single("cropId", "Choose a crop.");
        }
        Crop crop = activeCrop(cropId);
        Centre centre = centres.findById(centreId).filter(Centre::active)
                .orElseThrow(() -> new NotFoundException("Centre", centreId));
        boolean accepting = centreCrops.find(centreId, cropId).map(CentreCrop::accepting).orElse(false);
        if (!accepting) {
            throw new ConflictException("CROP_NOT_ACCEPTED", centre.name() + " is not accepting " + crop.name() + ".");
        }
        LocalDate today = today();
        LocalDate start = from == null || from.isBefore(today) ? today : from;
        LocalDate end = to == null ? today.plusDays(LOOKAHEAD_DAYS) : to;
        if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) > LOOKAHEAD_DAYS) {
            throw ValidationException.single("to", "Choose a range of up to " + LOOKAHEAD_DAYS + " days.");
        }
        RateSchedule schedule = new RateSchedule(rates.findByCentreAndCrop(centreId, cropId));
        LocalDateTime now = LocalDateTime.now(clock);
        return slots.findOpen(List.of(centreId), cropId, start, end).stream()
                .filter(slot -> slot.isBookable(now))
                .flatMap(slot -> schedule.rateOn(slot.date()).map(rate -> new SlotOption(slot, rate)).stream())
                .toList();
    }

    private Crop activeCrop(long cropId) {
        return crops.findById(cropId).filter(Crop::active).orElseThrow(() -> new NotFoundException("Crop", cropId));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String normalise(String value) {
        return value == null || value.isBlank() ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    public record CentreOption(Centre centre, Crop crop, Optional<RateConfig> currentRate, int openSlots,
                               Optional<LocalDate> nextSlotDate) {
    }

    public record SlotOption(Slot slot, RateConfig rate) {
    }
}
