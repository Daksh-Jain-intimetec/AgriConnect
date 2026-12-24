package com.agriconnect.booking.application;

import com.agriconnect.booking.domain.Booking;
import com.agriconnect.centre.domain.Centre;
import com.agriconnect.crop.domain.Crop;
import com.agriconnect.inspection.domain.Inspection;
import com.agriconnect.queue.domain.QueueEntry;
import com.agriconnect.slot.domain.Slot;
import java.util.Optional;

/**
 * A booking with everything a list or detail screen shows beside it. farmer is empty when the viewer is the
 * farmer themself.
 */
public record BookingSummary(Booking booking, Centre centre, Crop crop, Slot slot, Optional<FarmerContact> farmer,
                             Optional<QueueEntry> queue, Optional<Inspection> inspection) {

    public record FarmerContact(long farmerId, String farmerCode, String name, String mobile, String village,
                                String district) {
    }
}
