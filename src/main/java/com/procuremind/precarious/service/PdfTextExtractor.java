package com.procuremind.precarious.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import java.io.File;
import java.io.IOException;

@Component
public class PdfTextExtractor {
    public String extractText(File pdf) {
        try (var document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document).trim();
            if (text.isBlank())
                throw new IllegalArgumentException("No extractable text found in PDF; scanned PDFs need OCR.");
            return text;
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to read PDF document", e);
        }
    }
}
