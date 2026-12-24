package com.agriconnect.reporting.domain;

import java.util.List;

/** The downloadable reports (FR-11.5), each with its columns in display order. */
public enum ReportType {
    BOOKINGS("bookings", List.of(
            new Column("reference", "Booking reference"), new Column("slotDate", "Slot date"),
            new Column("slotTime", "Slot time"), new Column("centre", "Centre"), new Column("crop", "Crop"),
            new Column("farmer", "Farmer"), new Column("quantity", "Declared quantity"), new Column("unit", "Unit"),
            new Column("status", "Status"), new Column("bookedAt", "Booked at"))),
    PROCUREMENTS("procurements", List.of(
            new Column("bookingReference", "Booking reference"), new Column("procurementDate", "Procurement date"),
            new Column("centre", "Centre"), new Column("crop", "Crop"), new Column("farmer", "Farmer"),
            new Column("acceptedQuantity", "Accepted quantity"), new Column("approvedQuantity", "Approved quantity"),
            new Column("ratePerUnit", "Rate per unit"), new Column("gross", "Gross amount"),
            new Column("deductions", "Deductions"), new Column("net", "Net amount"), new Column("status", "Status"),
            new Column("decidedAt", "Decided at"))),
    PAYMENTS("payments", List.of(
            new Column("reference", "Payment reference"), new Column("bookingReference", "Booking reference"),
            new Column("centre", "Centre"), new Column("farmer", "Farmer"), new Column("amount", "Amount"),
            new Column("status", "Status"), new Column("attempts", "Attempts"),
            new Column("transactionRef", "Simulated transaction ref"), new Column("createdAt", "Created at"),
            new Column("updatedAt", "Last update"), new Column("completedAt", "Completed at")));

    private final String slug;
    private final List<Column> columns;

    ReportType(String slug, List<Column> columns) {
        this.slug = slug;
        this.columns = columns;
    }

    public static java.util.Optional<ReportType> fromSlug(String slug) {
        return java.util.Arrays.stream(values()).filter(t -> t.slug.equals(slug)).findFirst();
    }

    public String slug() {
        return slug;
    }

    public List<Column> columns() {
        return columns;
    }

    /** "Bookings", "Procurements", "Payments": the Excel sheet name. */
    public String title() {
        return Character.toUpperCase(slug.charAt(0)) + slug.substring(1);
    }

    public record Column(String key, String label) {
    }
}
