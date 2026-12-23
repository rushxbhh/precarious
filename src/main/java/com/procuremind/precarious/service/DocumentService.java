package com.procuremind.precarious.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.procuremind.precarious.document.DocumentType;
import com.procuremind.precarious.document.SourceDocument;
import com.procuremind.precarious.dto.DocumentUploadResponse;
import com.procuremind.precarious.repository.SourceDocumentRepository;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentService {
    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private final SourceDocumentRepository repository;
    private final PdfTextExtractor extractor;
    private final Path uploadDirectory;

    public DocumentService(SourceDocumentRepository repository, PdfTextExtractor extractor,
            @Value("${app.upload-dir:uploads}") String uploadDir) {
        this.repository = repository;
        this.extractor = extractor;
        this.uploadDirectory = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public DocumentUploadResponse upload(MultipartFile file, DocumentType type) {
        if (file == null || file.isEmpty())
            throw new IllegalArgumentException("Please upload a PDF file");
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".pdf"))
            throw new IllegalArgumentException("Only PDF documents are supported");
        if (file.getSize() > MAX_SIZE)
            throw new IllegalArgumentException("File size cannot exceed 10 MB");
        Path target = null;
        try {
            Files.createDirectories(uploadDirectory);
            target = uploadDirectory.resolve(UUID.randomUUID() + ".pdf").normalize();
            if (!target.startsWith(uploadDirectory))
                throw new IllegalArgumentException("Invalid file path");
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            String text = extractor.extractText(target.toFile());
            SourceDocument saved = repository
                    .save(new SourceDocument(type, name, target.toString(), "application/pdf"));
            return new DocumentUploadResponse(saved.getId(), saved.getFileName(), saved.getDocumentType(),
                    "Document uploaded and text extracted successfully",
                    text.substring(0, Math.min(500, text.length())), saved.getUploadedAt());
        } catch (IOException | RuntimeException e) {
            try {
                if (target != null)
                    Files.deleteIfExists(target);
            } catch (IOException ignored) {
            }
            if (e instanceof RuntimeException runtime)
                throw runtime;
            throw new IllegalArgumentException("Unable to store uploaded PDF", e);
        }
    }
}
