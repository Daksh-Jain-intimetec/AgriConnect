package com.agriconnect.support;

import com.agriconnect.booking.application.BookingAssembler;
import com.agriconnect.booking.application.BookingPolicySettings;
import com.agriconnect.booking.application.BookingQueryService;
import com.agriconnect.booking.application.BookingService;
import com.agriconnect.centre.application.CentreAccessPolicy;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.CentreCrop;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateTerms;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.crop.domain.CropUnit;
import com.agriconnect.crop.domain.QualityParameter;
import com.agriconnect.farmer.domain.FarmerProfile;
import com.agriconnect.farmer.domain.Onboarding;
import com.agriconnect.identity.domain.AuthenticatedUser;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.StaffAssignment;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.inspection.application.InspectionService;
import com.agriconnect.payment.application.PaymentService;
import com.agriconnect.procurement.application.ProcurementService;
import com.agriconnect.settings.application.SettingsReader;
import com.agriconnect.queue.application.QueueService;
import com.agriconnect.shared.domain.Quantity;
import com.agriconnect.slot.application.SlotPlanningService;
import com.agriconnect.slot.domain.Slot;
import com.agriconnect.slot.domain.TimeWindow;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One centre (INPC00001) accepting wheat at a rate, with a manager, an officer, two farmers and an unassigned
 * officer, wired to in-memory repositories. "Now" starts at 9 December 2026, 09:00 India time.
 */
public final class OperationsFixture {

    public static final LocalDate TODAY = LocalDate.of(2026, 12, 9);
    public static final LocalDate TOMORROW = TODAY.plusDays(1);

    public final MutableClock clock = new MutableClock(TODAY.atTime(9, 0));
    public final InMemoryCentreRepository centres = new InMemoryCentreRepository();
    public final InMemoryCropRepository crops = new InMemoryCropRepository();
    public final InMemoryCentreCropRepository centreCrops = new InMemoryCentreCropRepository();
    public final InMemoryRateConfigRepository rates = new InMemoryRateConfigRepository();
    public final InMemoryStaffAssignmentRepository assignments = new InMemoryStaffAssignmentRepository();
    public final InMemoryUserRepository users = new InMemoryUserRepository();
    public final InMemoryFarmerProfileRepository farmers = new InMemoryFarmerProfileRepository();
    public final InMemorySlotRepository slots = new InMemorySlotRepository();
    public final InMemoryBookingRepository bookings = new InMemoryBookingRepository();
    public final InMemoryQueueRepository queue = new InMemoryQueueRepository();
    public final InMemoryInspectionRepository inspections = new InMemoryInspectionRepository();
    public final InMemorySettingsRepository settings = new InMemorySettingsRepository()
            .with("booking.cancellation.min-hours-before-slot", "12");
    public final RecordingAuditRecorder audit = new RecordingAuditRecorder();
    public final RecordingNotifier notifier = new RecordingNotifier();
    public final InMemoryProcurementRepository procurements = new InMemoryProcurementRepository();
    public final InMemoryPaymentRepository payments = new InMemoryPaymentRepository();
    /** Whether farmers count as having a verified land record; booking applies the real onboarding rule. */
    public boolean landVerified = true;
    /** Assessment ids passed to the booking service, in order. */
    public final List<Long> linkedAssessments = new java.util.ArrayList<>();

    public final CentreAccessPolicy access = new CentreAccessPolicy(centres, assignments);
    public final BookingPolicySettings policy = new BookingPolicySettings(settings);
    public final BookingAssembler assembler = new BookingAssembler(centres, crops, slots, farmers, users, queue,
            inspections);
    public final BookingService bookingService = new BookingService(farmers, slots, centres, crops, centreCrops, rates,
            bookings, access, policy, audit, notifier, (assessmentId, booking) -> linkedAssessments.add(assessmentId),
            p -> new Onboarding(true, p.isVerified(), false, 1, landVerified, false).requireCanBook(), clock,
            new SplittableRandom(7));
    public final BookingQueryService bookingQueries = new BookingQueryService(bookings, farmers, users, queue,
            assembler, access, policy, clock);
    public final SlotPlanningService planning = new SlotPlanningService(access, crops, centreCrops, slots, audit, clock);
    public final QueueService queueService = new QueueService(bookings, queue, centres, access, assembler, audit,
            notifier, clock);
    public final InspectionService inspectionService = new InspectionService(bookings, bookingService, queue, crops,
            inspections, access, audit, notifier, clock);
    public final PaymentService paymentService = new PaymentService(payments, farmers, access,
            new SettingsReader(settings), audit, notifier, clock, new SplittableRandom(11));
    public final ProcurementService procurementService = new ProcurementService(procurements, bookings, inspections,
            rates, paymentService, access, audit, notifier, clock);

    public final AuthenticatedUser admin;
    public final AuthenticatedUser manager;
    public final AuthenticatedUser officer;
    public final AuthenticatedUser strangerOfficer;
    public final AuthenticatedUser farmer;
    public final AuthenticatedUser otherFarmer;
    public final long centreId;
    public final long otherCentreId;
    public final long wheatId;

    public OperationsFixture() {
        admin = user("Admin", "admin@example.test", "9000000001", Role.ADMIN);
        manager = user("Meena", "meena@example.test", "9000000002", Role.CENTRE_MANAGER);
        officer = user("Arjun", "arjun@example.test", "9000000003", Role.PROCUREMENT_OFFICER);
        strangerOfficer = user("Ravi", "ravi@example.test", "9000000004", Role.PROCUREMENT_OFFICER);
        farmer = user("Lakshmi", "lakshmi@example.test", "9000000005", Role.FARMER);
        otherFarmer = user("Suresh", "suresh@example.test", "9000000006", Role.FARMER);
        farmers.save(FarmerProfile.newlyRegistered(farmer.userId(), "KIS-00001", TestPlaces.NANDYAL).mobileVerified(clock.instant()));
        farmers.save(FarmerProfile.newlyRegistered(otherFarmer.userId(), "KIS-00002", TestPlaces.DHONE).mobileVerified(clock.instant()));

        centreId = centres.save(Centre.create("INPC00001", "Kurnool Yard", TestPlaces.KURNOOL, "Market yard")).id();
        otherCentreId = centres.save(Centre.create("INPC00002", "Anantapur Yard", TestPlaces.ANANTAPUR, "Yard")).id();
        wheatId = crops.save(Crop.create("WHEAT", "Wheat", CropUnit.QUINTAL, List.of(
                new QualityParameter("moisture", "Moisture", "%", BigDecimal.ZERO, new BigDecimal("40")),
                new QualityParameter("foreignMatter", "Foreign matter", "%", BigDecimal.ZERO, new BigDecimal("20"))))).id();
        centreCrops.save(new CentreCrop(null, centreId, wheatId, true), admin.userId());
        rates.save(RateConfig.propose(centreId, wheatId, new RateTerms(new BigDecimal("2275"), List.of(), TODAY, null, 0),
                TODAY), admin.userId());
        assignments.save(StaffAssignment.assign(manager.userId(), centreId, false), admin.userId());
        assignments.save(StaffAssignment.assign(officer.userId(), centreId, false), admin.userId());
        assignments.save(StaffAssignment.assign(strangerOfficer.userId(), otherCentreId, false), admin.userId());
    }

    public Slot slot(LocalDate date, String start, String end, String capacity) {
        return slots.create(Slot.open(centreId, wheatId, date, new TimeWindow(LocalTime.parse(start), LocalTime.parse(end)),
                Quantity.of(capacity)), manager.userId());
    }

    public void at(LocalDateTime localNow) {
        clock.set(localNow);
    }

    private AuthenticatedUser user(String name, String email, String mobile, Role role) {
        UserAccount saved = users.save(UserAccount.register(name, email, mobile, "hash", Set.of(role),
                Instant.parse("2026-12-01T00:00:00Z")));
        return new AuthenticatedUser(saved.id(), name, Set.of(role));
    }
}
