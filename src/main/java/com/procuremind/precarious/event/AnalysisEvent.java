package com.procuremind.precarious.event;

import com.procuremind.precarious.document.SourceDocument;
import com.procuremind.precarious.invoice.Invoice;
import com.procuremind.precarious.purchaseorder.PurchaseOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "audit_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AnalysisEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id")
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_document_id")
    private SourceDocument sourceDocument;

    @Enumerated(EnumType.STRING)
    @Column(name = "discrepancy_type", length = 40)
    private DiscrepancyType discrepancyType;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public AnalysisEvent(
            Invoice invoice,
            PurchaseOrder purchaseOrder,
            SourceDocument sourceDocument,
            DiscrepancyType discrepancyType,
            String eventType,
            String details) {
        this.invoice = invoice;
        this.purchaseOrder = purchaseOrder;
        this.sourceDocument = sourceDocument;
        this.discrepancyType = discrepancyType;
        this.eventType = eventType;
        this.details = details;
    }

    @jakarta.persistence.PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
