package com.procuremind.precarious.invoice;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService service;

    @GetMapping("/{invoiceId}")
    public InvoiceResponse getById(@PathVariable UUID invoiceId) {
        return InvoiceResponse.from(service.getById(invoiceId));
    }
}
