ALTER TABLE invoices
    ADD CONSTRAINT chk_invoice_status CHECK (
        status IN (
            'RECEIVED',
            'EXTRACTION_PENDING',
            'EXTRACTED',
            'MATCHED',
            'REVIEW_REQUIRED',
            'ON_HOLD',
            'APPROVED',
            'REJECTED'
        )
    );

ALTER TABLE audit_events
    ADD COLUMN purchase_order_id UUID REFERENCES purchase_orders(id),
    ADD COLUMN source_document_id UUID REFERENCES source_documents(id),
    ADD COLUMN discrepancy_type VARCHAR(40);

ALTER TABLE audit_events
    ADD CONSTRAINT chk_audit_discrepancy_type CHECK (
        discrepancy_type IS NULL OR discrepancy_type IN (
            'QUANTITY_MISMATCH',
            'PRICE_MISMATCH',
            'MISSING_DELIVERY',
            'MISSING_PO_ITEM',
            'TOTAL_MISMATCH',
            'DUPLICATE_INVOICE'
        )
    );

CREATE INDEX idx_audit_purchase_order ON audit_events(purchase_order_id);
CREATE INDEX idx_audit_source_document ON audit_events(source_document_id);
