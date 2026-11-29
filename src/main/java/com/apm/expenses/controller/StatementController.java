package com.apm.expenses.controller;

import com.apm.expenses.constant.Constants;
import com.apm.expenses.service.BankFormatRegistry;
import com.apm.expenses.service.StatementService;
import com.apm.expenses.utility.ExpensesUtility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class StatementController {

    @Autowired
    StatementService statementService;

    @Autowired
    BankFormatRegistry bankFormatRegistry;

    @Autowired
    ExpensesUtility expensesUtility;

    /** Reads, classifies and stores the statements uploaded earlier. */
    @PostMapping("/bankstatement")
    public Map<String, String> updatebankstatement(@RequestParam String bankAccountNumber,
                                                   @RequestParam(value = "bankName", required = false) String bankName) throws IOException {
        statementService.updateStatement(bankAccountNumber, bankName);
        return Map.of("status", "SUCCESS");
    }

    /** Exports the stored statements for the date range as an Excel file. */
    @GetMapping("/bankstatement")
    public ResponseEntity<FileSystemResource> getbankstatement(
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) throws IOException {
        Path file = statementService.getAndExportStatement(from, to);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFileName() + "\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(new FileSystemResource(file));
    }

    /** Loads the default categories and tags into MongoDB. */
    @PostMapping("/insertConfigs")
    public Map<String, String> insertConfigs() {
        return Map.of("status", statementService.insertConfigs());
    }

    /** Lists the banks whose statements can be read. */
    @GetMapping("/supportedBanks")
    public List<String> supportedBanks() {
        return bankFormatRegistry.supportedBanks();
    }

    @PostMapping("/upload")
    public ResponseEntity<String> uploadFile(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please select a file to upload.");
        }
        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("The file has no name.");
        }
        try {
            // Each user's files live in their own folder, the same one the statement import reads from.
            Path uploadPath = Paths.get(Constants.APP_FILES_PATH, expensesUtility.getUserName(), Constants.INPUT_FILE);
            Files.createDirectories(uploadPath);
            // Keep only the file name so a crafted name can't write outside the upload folder.
            Path filePath = uploadPath.resolve(Paths.get(originalName).getFileName().toString());
            file.transferTo(filePath.toFile());
            return ResponseEntity.ok("File uploaded successfully: " + filePath.getFileName());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("File upload failed: " + e.getMessage());
        }
    }
}
