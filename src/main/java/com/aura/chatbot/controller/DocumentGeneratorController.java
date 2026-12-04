package com.aura.chatbot.controller;

import com.aura.chatbot.service.DocumentGeneratorService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "*")
public class DocumentGeneratorController {

    private final DocumentGeneratorService generatorService;

    public DocumentGeneratorController(DocumentGeneratorService generatorService) {
        this.generatorService = generatorService;
    }

    @PostMapping({"/api/generate-document", "/api/v1/generate-document"})
    public ResponseEntity<?> generateDocument(@RequestBody Map<String, String> body) {
        try {
            String title = body.getOrDefault("title", "AURA_Document");
            String content = body.getOrDefault("content", "");
            String format = body.getOrDefault("format", "pdf");
            DocumentGeneratorService.GeneratedFile file = generatorService.generate(title, content, format);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "id", file.id(),
                    "filename", file.filename(),
                    "downloadUrl", "/api/download/" + file.id()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "error", e.getMessage()
            ));
        }
    }

    @GetMapping({"/api/download/{id}", "/api/v1/download/{id}"})
    public ResponseEntity<byte[]> downloadDocument(@PathVariable String id) {
        DocumentGeneratorService.GeneratedFile file = generatorService.getFile(id);
        if (file == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.bytes());
    }
}
