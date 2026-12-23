package com.procuremind.precarious.invoice;

public enum InvoiceStatus {
    RECEIVED,
    EXTRACTION_PENDING,
    EXTRACTED,
    MATCHED,
    REVIEW_REQUIRED,
    ON_HOLD,
    APPROVED,
    REJECTED
}
