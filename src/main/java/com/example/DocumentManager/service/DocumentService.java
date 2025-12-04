package com.example.DocumentManager.service;

import com.example.DocumentManager.entity.DocumentEntity;
import com.example.DocumentManager.repository.DocumentRepository;
import com.example.DocumentManager.text.TextCleaner;
import com.example.DocumentManager.vision.VisionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final VisionService visionService;
    private final TextCleaner textCleaner;

    @Value("${file.storage.location}")
    private String storageLocation;


    public DocumentService(DocumentRepository documentRepository,
                           VisionService visionService,
                           TextCleaner textCleaner) {
        this.documentRepository = documentRepository;
        this.visionService = visionService;
        this.textCleaner = textCleaner;
    }

    public DocumentEntity uploadDocument(MultipartFile file) throws Exception {

        // 1. Save file to disk
        Path uploadDir = Paths.get(storageLocation);
        if (!Files.exists(uploadDir)) {
            Files.createDirectories(uploadDir);
        }

        String originalFileName = file.getOriginalFilename();
        String savedFileName = System.currentTimeMillis() + "_" + originalFileName;
        Path target = uploadDir.resolve(savedFileName);
        Files.copy(file.getInputStream(), target);

        // 2. Extract text using Vision API
        String rawText = visionService.extractText(file);

        // 3. Clean text
        String cleaned = textCleaner.buildCleanedText(rawText);

        // 4. Save to DB
        DocumentEntity entity = new DocumentEntity();
        entity.setFileName(originalFileName);
        entity.setContentType(file.getContentType());
        entity.setFilePath(target.toString());
        entity.setRawText(rawText);
        entity.setCleanedText(cleaned);
        entity.setCreatedAt(LocalDateTime.now());

        return documentRepository.save(entity);
    }

    public List<DocumentEntity> search(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        return documentRepository.searchByKeyword(query.toLowerCase());
    }

    public DocumentEntity getById(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found: " + id));
    }
}
