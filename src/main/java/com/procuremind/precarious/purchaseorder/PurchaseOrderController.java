package com.procuremind.precarious.purchaseorder;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService service;

    @GetMapping("/{purchaseOrderId}")
    public PurchaseOrderResponse getById(@PathVariable UUID purchaseOrderId) {
        return PurchaseOrderResponse.from(service.getById(purchaseOrderId));
    }
}
