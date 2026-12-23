package com.procuremind.precarious.vendor;

import java.time.LocalDateTime;
import java.util.UUID;

public record VendorResponse(
        UUID id,
        String vendorCode,
        String name,
        String email,
        String paymentTerms,
        LocalDateTime createdAt) {

    public static VendorResponse from(Vendor vendor) {
        return new VendorResponse(
                vendor.getId(),
                vendor.getVendorCode(),
                vendor.getName(),
                vendor.getEmail(),
                vendor.getPaymentTerms(),
                vendor.getCreatedAt());
    }
}
