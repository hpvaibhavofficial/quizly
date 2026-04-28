package com.example.quizz_appp.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.stream.Collectors;

/**
 * Extracts plain text from PDF or Word (.docx) documents for quiz generation.
 */
@Service
public class DocumentTextExtractor {

    private static final Logger log = LoggerFactory.getLogger(DocumentTextExtractor.class);

    /**
     * Extract text from the given bytes. Content type must be PDF or .docx.
     */
    public String extractText(byte[] bytes, String contentType) throws IOException {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Document content is empty");
        }
        String type = contentType == null ? "" : contentType.toLowerCase();
        if (type.contains("pdf")) {
            return extractFromPdf(bytes);
        }
        if (type.contains("wordprocessingml") || type.contains("docx")) {
            return extractFromDocx(bytes);
        }
        throw new IllegalArgumentException("Unsupported document type. Use PDF or Word (.docx). Content-Type: " + contentType);
    }

    public static boolean isSupportedContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) return false;
        String t = contentType.toLowerCase();
        return t.contains("pdf") || t.contains("wordprocessingml") || t.contains("docx");
    }

    private String extractFromPdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            return text != null ? text.trim() : "";
        }
    }

    private String extractFromDocx(byte[] bytes) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(new java.io.ByteArrayInputStream(bytes))) {
            String text = doc.getParagraphs().stream()
                    .map(XWPFParagraph::getText)
                    .collect(Collectors.joining("\n"));
            return text != null ? text.trim() : "";
        }
    }
}
