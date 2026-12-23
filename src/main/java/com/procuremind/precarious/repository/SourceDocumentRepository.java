package com.procuremind.precarious.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.procuremind.precarious.document.SourceDocument;

import java.util.UUID;

public interface SourceDocumentRepository extends JpaRepository<SourceDocument, UUID> {
}
