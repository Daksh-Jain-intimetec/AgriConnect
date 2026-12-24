package com.agriconnect.booking.application;

import com.agriconnect.booking.application.BookingSummary.FarmerContact;
import com.agriconnect.booking.domain.Booking;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreRepository;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropRepository;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.FarmerProfileRepository;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.identity.domain.UserRepository;
import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.inspection.domain.InspectionRepository;
import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.queue.domain.QueueRepository;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.SlotRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Loads what goes beside a page of bookings with one query per kind, never one per booking. */
@Component
public class BookingAssembler {

    private final CentreRepository centres;
    private final CropRepository crops;
    private final SlotRepository slots;
    private final FarmerProfileRepository farmers;
    private final UserRepository users;
    private final QueueRepository queue;
    private final InspectionRepository inspections;

    public BookingAssembler(CentreRepository centres, CropRepository crops, SlotRepository slots,
                            FarmerProfileRepository farmers, UserRepository users, QueueRepository queue,
                            InspectionRepository inspections) {
        this.centres = centres;
        this.crops = crops;
        this.slots = slots;
        this.farmers = farmers;
        this.users = users;
        this.queue = queue;
        this.inspections = inspections;
    }

    public BookingSummary one(Booking booking, boolean withFarmer) {
        return many(List.of(booking), withFarmer).get(0);
    }

    public List<BookingSummary> many(List<Booking> bookings, boolean withFarmer) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        Set<Long> ids = ids(bookings, Booking::id);
        Map<Long, Centre> centreById = centres.findByIds(ids(bookings, Booking::centreId)).stream()
                .collect(Collectors.toMap(Centre::id, Function.identity()));
        Map<Long, Crop> cropById = crops.findAll().stream().collect(Collectors.toMap(Crop::id, Function.identity()));
        Map<Long, Slot> slotById = slots.findByIds(ids(bookings, Booking::slotId)).stream()
                .collect(Collectors.toMap(Slot::id, Function.identity()));
        Map<Long, QueueEntry> queueByBooking = queue.findByBookings(ids).stream()
                .collect(Collectors.toMap(QueueEntry::bookingId, Function.identity()));
        Map<Long, Inspection> latestInspection = inspections.findByBookings(ids).stream()
                .collect(Collectors.toMap(Inspection::bookingId, Function.identity(),
                        (a, b) -> Comparator.comparingInt(Inspection::attempt).compare(a, b) >= 0 ? a : b));
        Map<Long, FarmerContact> contacts = withFarmer ? contacts(bookings) : Map.of();
        return bookings.stream().map(b -> new BookingSummary(b, centreById.get(b.centreId()), cropById.get(b.cropId()),
                        slotById.get(b.slotId()), Optional.ofNullable(contacts.get(b.farmerId())),
                        Optional.ofNullable(queueByBooking.get(b.id())), Optional.ofNullable(latestInspection.get(b.id()))))
                .toList();
    }

    private Map<Long, FarmerContact> contacts(List<Booking> bookings) {
        List<FarmerProfile> profiles = farmers.findByIds(ids(bookings, Booking::farmerId));
        Map<Long, UserAccount> userById = users.findByIds(profiles.stream().map(FarmerProfile::userId)
                        .collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(UserAccount::id, Function.identity()));
        return profiles.stream().filter(p -> userById.containsKey(p.userId()))
                .collect(Collectors.toMap(FarmerProfile::id, p -> {
                    UserAccount u = userById.get(p.userId());
                    return new FarmerContact(p.id(), p.farmerCode(), u.fullName(), u.mobile(), p.village(), p.district());
                }));
    }

    private static Set<Long> ids(List<Booking> bookings, Function<Booking, Long> getter) {
        return bookings.stream().map(getter).collect(Collectors.toSet());
    }
}
