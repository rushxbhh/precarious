package com.procuremind.precarious.invoice;

import com.procuremind.precarious.purchaseorder.PurchaseOrderResponse;
import com.procuremind.precarious.vendor.VendorResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record InvoiceResponse(
                UUID id,
                String invoiceNumber,
                VendorResponse vendor,
                PurchaseOrderResponse purchaseOrder,
                LocalDate invoiceDate,
                BigDecimal totalAmount,
                InvoiceStatus status,
                LocalDateTime createdAt,
                List<InvoiceItemResponse> items) {

        public static InvoiceResponse from(Invoice invoice) {
                return new InvoiceResponse(
                                invoice.getId(),
                                invoice.getInvoiceNumber(),
                                VendorResponse.from(invoice.getVendor()),
                                invoice.getPurchaseOrder() == null
                                                ? null
                                                : PurchaseOrderResponse.from(invoice.getPurchaseOrder()),
                                invoice.getInvoiceDate(),
                                invoice.getTotalAmount(),
                                invoice.getStatus(),
                                invoice.getCreatedAt(),
                                invoice.getItems().stream().map(InvoiceItemResponse::from).toList());
        }
}
