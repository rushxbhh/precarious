package com.procuremind.precarious.purchaseorder;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, UUID> {

    @Query("""
            select distinct p
            from PurchaseOrder p
            left join fetch p.vendor
            left join fetch p.items
            where p.id = :id
            """)
    Optional<PurchaseOrder> findDetailedById(@Param("id") UUID id);
}
