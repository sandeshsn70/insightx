package com.insightx.controller;

import com.insightx.model.UploadedFile;
import com.insightx.repository.UploadedFileRepository;
import com.insightx.service.FileParserService;
import com.insightx.service.RagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/files")
public class FileUploadController {

    @Autowired
    private UploadedFileRepository uploadedFileRepository;

    @Autowired
    private FileParserService fileParserService;

    @Autowired
    private RagService ragService;

    @PostMapping("/upload")
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) {
        String name = file.getOriginalFilename();
        String type = detectType(name);

        UploadedFile uploadedFile = new UploadedFile();
        uploadedFile.setFileName(name);
        uploadedFile.setFileType(type);
        uploadedFile.setStatus("PROCESSING");
        uploadedFile.setUploadedAt(LocalDateTime.now());
        uploadedFile = uploadedFileRepository.save(uploadedFile);

        int rowsProcessed = 0;
        try {
            if (type.equals("CSV")) {
                rowsProcessed = fileParserService.parseCsv(file, uploadedFile.getId());
            } else if (type.equals("EXCEL")) {
                rowsProcessed = fileParserService.parseExcel(file, uploadedFile.getId());
            } else if (type.equals("PDF")) {
                List<String> chunks = fileParserService.extractPdfChunks(file);
                ragService.storeChunks(uploadedFile.getId(), chunks);
                rowsProcessed = chunks.size();
            } else {
                uploadedFile.setStatus("FAILED");
                uploadedFileRepository.save(uploadedFile);
                return Map.of("error", "Unsupported file type. Please upload .csv, .xlsx, .xls or .pdf");
            }
            uploadedFile.setStatus("PROCESSED");
        } catch (Exception e) {
            uploadedFile.setStatus("FAILED");
        }
        uploadedFileRepository.save(uploadedFile);

        return Map.of(
            "id", uploadedFile.getId(),
            "fileName", uploadedFile.getFileName(),
            "type", type,
            "status", uploadedFile.getStatus(),
            "rowsProcessed", rowsProcessed
        );
    }

    @GetMapping
    public List<UploadedFile> listFiles() {
        return uploadedFileRepository.findAll();
    }

    private String detectType(String fileName) {
        if (fileName == null) return "UNKNOWN";
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".csv")) return "CSV";
        if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) return "EXCEL";
        if (lower.endsWith(".pdf")) return "PDF";
        return "UNKNOWN";
    }
}
