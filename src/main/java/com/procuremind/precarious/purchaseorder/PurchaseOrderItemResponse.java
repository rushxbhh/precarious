package com.procuremind.precarious.purchaseorder;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseOrderItemResponse(
        UUID id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice) {

    public static PurchaseOrderItemResponse from(PurchaseOrderItem item) {
        return new PurchaseOrderItemResponse(
                item.getId(), item.getDescription(), item.getQuantity(), item.getUnitPrice());
    }
}
