package com.procuremind.precarious.invoice;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

    @Query("""
            select distinct i
            from Invoice i
            left join fetch i.vendor
            left join fetch i.purchaseOrder
            left join fetch i.items
            where i.id = :id
            """)
    Optional<Invoice> findDetailedById(@Param("id") UUID id);
}
