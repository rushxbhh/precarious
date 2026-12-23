package com.procuremind.precarious.vendor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "vendors")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Vendor {

    @Id
    private UUID id;

    @Column(name = "vendor_code", nullable = false, unique = true)
    private String vendorCode;

    @Column(nullable = false)
    private String name;

    private String email;

    @Column(name = "payment_terms")
    private String paymentTerms;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
}
