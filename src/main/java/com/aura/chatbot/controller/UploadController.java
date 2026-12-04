package com.aura.chatbot.controller;

import com.aura.chatbot.service.DocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class UploadController {

    private final DocumentService documentService;

    public UploadController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping({"/api/upload", "/api/v1/upload"})
    public ResponseEntity<?> uploadDocument(@RequestParam("file") MultipartFile file) {
        try {
            DocumentService.StoredDocument doc = documentService.processAndStore(file);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "uploadFileId", doc.id,
                    "name", doc.name,
                    "mimeType", doc.mimeType,
                    "size", doc.size,
                    "charCount", doc.extractedText.length()
            ));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", "Failed to parse document: " + e.getMessage()
            ));
        }
    }
}
