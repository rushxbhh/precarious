package com.procuremind.precarious.invoice;

import com.procuremind.precarious.common.exception.ResourceNotFoundException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository repository;

    @Transactional(readOnly = true)
    public Invoice getById(UUID id) {
        return repository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found: " + id));
    }
}
