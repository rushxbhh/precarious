package com.procuremind.precarious.dto;

import com.procuremind.precarious.document.DocumentType;
import java.time.LocalDateTime;
import java.util.UUID;

public record DocumentUploadResponse(
        UUID documentId,
        String fileName,
        DocumentType documentType,
        String message,
        String textPreview,
        LocalDateTime uploadedAt) {
}
