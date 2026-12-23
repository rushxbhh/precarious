package com.procuremind.precarious.purchaseorder;

import com.procuremind.precarious.vendor.VendorResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record PurchaseOrderResponse(
        UUID id,
        String poNumber,
        VendorResponse vendor,
        LocalDate orderDate,
        BigDecimal totalAmount,
        String status,
        LocalDateTime createdAt,
        List<PurchaseOrderItemResponse> items) {

    public static PurchaseOrderResponse from(PurchaseOrder order) {
        return new PurchaseOrderResponse(
                order.getId(),
                order.getPoNumber(),
                VendorResponse.from(order.getVendor()),
                order.getOrderDate(),
                order.getTotalAmount(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getItems().stream().map(PurchaseOrderItemResponse::from).toList());
    }
}
