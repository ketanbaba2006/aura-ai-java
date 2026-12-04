package com.aura.chatbot.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xslf.usermodel.XSLFShape;
import org.apache.poi.xslf.usermodel.XSLFSlide;
import org.apache.poi.xslf.usermodel.XSLFTextShape;
import org.apache.poi.xwpf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DocumentService {
    private static final Logger logger = LoggerFactory.getLogger(DocumentService.class);
    private static final long MAX_FILE_SIZE_BYTES = 20L * 1024 * 1024; // 20 MB

    public static class StoredDocument {
        public final String id;
        public final String name;
        public final String mimeType;
        public final long size;
        public final String extractedText;
        public final Instant uploadedAt;

        public StoredDocument(String id, String name, String mimeType, long size, String extractedText) {
            this.id = id;
            this.name = name;
            this.mimeType = mimeType;
            this.size = size;
            this.extractedText = extractedText;
            this.uploadedAt = Instant.now();
        }
    }

    private final Map<String, StoredDocument> documents = new ConcurrentHashMap<>();

    public StoredDocument processAndStore(MultipartFile file) throws Exception {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File exceeds the 20 MB limit.");
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document";
        String lower = originalName.toLowerCase();
        String mime = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        String text;
        try (InputStream is = file.getInputStream()) {
            if (lower.endsWith(".pdf")) {
                text = extractPdf(is);
            } else if (lower.endsWith(".docx")) {
                text = extractDocx(is);
            } else if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) {
                text = extractExcel(is);
            } else if (lower.endsWith(".pptx")) {
                text = extractPptx(is);
            } else {
                text = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        }

        if (text == null || text.isBlank()) {
            text = "[No extractable text found in " + originalName + "]";
        }

        // Cap stored text at 120,000 chars (~30k tokens) for prompt safety
        if (text.length() > 120_000) {
            text = text.substring(0, 120_000) + "\n\n[... Document truncated at 120,000 characters ...]";
        }

        String id = UUID.randomUUID().toString();
        StoredDocument doc = new StoredDocument(id, originalName, mime, file.getSize(), text);
        documents.put(id, doc);
        logger.info("Stored document '{}' ({} bytes, {} chars extracted) -> id={}", originalName, file.getSize(), text.length(), id);
        return doc;
    }

    public StoredDocument getDocument(String id) {
        return documents.get(id);
    }

    private String extractPdf(InputStream is) throws Exception {
        try (PDDocument doc = PDDocument.load(is)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            return stripper.getText(doc);
        }
    }

    private String extractDocx(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (XWPFDocument doc = new XWPFDocument(is)) {
            for (XWPFParagraph p : doc.getParagraphs()) {
                String t = p.getText();
                if (t != null && !t.isBlank()) {
                    sb.append(t).append("\n");
                }
            }
            for (XWPFTable table : doc.getTables()) {
                sb.append("\n[Table]\n");
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        sb.append(cell.getText().trim()).append(" | ");
                    }
                    sb.append("\n");
                }
            }
        }
        return sb.toString();
    }

    private String extractExcel(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        DataFormatter formatter = new DataFormatter();
        try (Workbook wb = WorkbookFactory.create(is)) {
            for (int i = 0; i < wb.getNumberOfSheets(); i++) {
                Sheet sheet = wb.getSheetAt(i);
                sb.append("## Sheet: ").append(sheet.getSheetName()).append("\n");
                for (Row row : sheet) {
                    StringBuilder rowSb = new StringBuilder();
                    for (Cell cell : row) {
                        rowSb.append(formatter.formatCellValue(cell)).append(" | ");
                    }
                    String line = rowSb.toString().trim();
                    if (!line.isEmpty()) {
                        sb.append(line).append("\n");
                    }
                }
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    private String extractPptx(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (XMLSlideShow ppt = new XMLSlideShow(is)) {
            int idx = 1;
            for (XSLFSlide slide : ppt.getSlides()) {
                sb.append("--- Slide ").append(idx++).append(" ---\n");
                for (XSLFShape shape : slide.getShapes()) {
                    if (shape instanceof XSLFTextShape textShape) {
                        String t = textShape.getText();
                        if (t != null && !t.isBlank()) {
                            sb.append(t).append("\n");
                        }
                    }
                }
            }
        }
        return sb.toString();
    }
}
