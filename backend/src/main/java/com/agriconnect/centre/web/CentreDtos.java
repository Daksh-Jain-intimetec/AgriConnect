package com.agriconnect.centre.web;

import com.agriconnect.centre.application.CentreCropService.CropAtCentre;
import com.agriconnect.centre.application.CentreMasterService.CentreWithPermissions;
import com.agriconnect.centre.application.CentreStaffService.StaffMember;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.centre.domain.Deduction;
import com.agriconnect.centre.domain.RateConfig;
import com.agriconnect.centre.domain.RateTerms;
import com.agriconnect.identity.domain.Role;
import com.agriconnect.identity.domain.UserAccount;
import com.agriconnect.location.domain.LocationSelection;
import com.agriconnect.location.web.LocationDtos.PlaceView;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Request and response bodies for centre, acceptance, rate and staff endpoints. */
public final class CentreDtos {

    private CentreDtos() {
    }

    public record CentreView(long id, String code, String name, String district, PlaceView place, String address,
                             String status) {
        public static CentreView from(Centre centre) {
            return new CentreView(centre.id(), centre.code(), centre.name(), centre.district(),
                    PlaceView.from(centre.location()), centre.address(), centre.active() ? "ACTIVE" : "INACTIVE");
        }
    }

    public record MyCentreView(long id, String code, String name, String district, String status, boolean canManage,
                               boolean canManageRates, boolean canManageStaff, boolean canManagePayments) {
        public static MyCentreView from(CentreWithPermissions item) {
            Centre c = item.centre();
            return new MyCentreView(c.id(), c.code(), c.name(), c.district(), c.active() ? "ACTIVE" : "INACTIVE",
                    item.permissions().canManage(), item.permissions().canManageRates(),
                    item.permissions().canManageStaff(), item.permissions().canManagePayments());
        }
    }

    public record CentreRequest(String name, Long stateId, Long districtId, Long villageId, String address) {
        public LocationSelection place() {
            return new LocationSelection(stateId, districtId, villageId);
        }
    }

    public record StatusChangeRequest(boolean active, String reason) {
    }

    public record RateView(long id, long cropId, BigDecimal ratePerUnit, List<Deduction> deductions,
                           LocalDate effectiveFrom, LocalDate effectiveTo, int priority, String status) {
        public static RateView from(RateConfig rate, LocalDate today) {
            return new RateView(rate.id(), rate.cropId(), rate.ratePerUnit(), rate.deductions(), rate.effectiveFrom(),
                    rate.effectiveTo(), rate.priority(), rate.status(today).name());
        }
    }

    public record CropAtCentreView(long cropId, String code, String name, String unit, String cropStatus,
                                   boolean accepting, RateView currentRate, RateView nextRate) {
        public static CropAtCentreView from(CropAtCentre item, LocalDate today) {
            var crop = item.crop();
            return new CropAtCentreView(crop.id(), crop.code(), crop.name(), crop.unit().name(),
                    crop.active() ? "ACTIVE" : "INACTIVE", item.accepting(),
                    item.currentRate().map(r -> RateView.from(r, today)).orElse(null),
                    item.nextRate().map(r -> RateView.from(r, today)).orElse(null));
        }
    }

    public record AcceptanceRequest(boolean accepting) {
    }

    public record RateRequest(BigDecimal ratePerUnit, List<Deduction> deductions, LocalDate effectiveFrom,
                              LocalDate effectiveTo, Integer priority) {
        public RateTerms toTerms() {
            return new RateTerms(ratePerUnit, deductions, effectiveFrom, effectiveTo, priority);
        }
    }

    public record ReasonRequest(String reason) {
    }

    public record StaffView(long userId, String fullName, String email, String mobile, List<String> roles,
                            boolean canManageRates, boolean canManagePayments) {
        public static StaffView from(StaffMember member) {
            UserAccount u = member.user();
            return new StaffView(u.id(), u.fullName(), u.email(), u.mobile(),
                    u.roles().stream().map(Role::name).sorted().toList(), member.assignment().canManageRates(),
                    member.assignment().canManagePayments());
        }
    }

    public record CandidateView(long userId, String fullName, String email, List<String> roles) {
        public static CandidateView from(UserAccount u) {
            return new CandidateView(u.id(), u.fullName(), u.email(),
                    u.roles().stream().map(Role::name).sorted().toList());
        }
    }

    public record AssignStaffRequest(Long userId, boolean canManageRates) {
    }

    public record RatePermissionRequest(boolean canManageRates) {
    }

    public record PaymentPermissionRequest(boolean canManagePayments) {
    }
}
