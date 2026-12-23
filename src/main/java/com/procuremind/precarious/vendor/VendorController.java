package com.procuremind.precarious.vendor;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vendors")
@RequiredArgsConstructor
public class VendorController {

    private final VendorService service;

    @GetMapping("/{vendorId}")
    public VendorResponse getById(@PathVariable UUID vendorId) {
        return VendorResponse.from(service.getById(vendorId));
    }
}
