package com.example.projectmanager.controller;

import com.example.projectmanager.dto.ProjectImportResponse;
import com.example.projectmanager.dto.TrelloCardRequest;
import com.example.projectmanager.service.GoogleDriveService;
import com.example.projectmanager.service.GoogleSheetsService;
import com.example.projectmanager.service.TrelloService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/Integrations")
@CrossOrigin(origins = "*")
public class IntegrationController {

    private final TrelloService trelloService;
    private final GoogleDriveService googleDriveService;
    private final GoogleSheetsService googleSheetsService;

    public IntegrationController(TrelloService trelloService,
                                 GoogleDriveService googleDriveService,
                                 GoogleSheetsService googleSheetsService) {
        this.trelloService = trelloService;
        this.googleDriveService = googleDriveService;
        this.googleSheetsService = googleSheetsService;
    }

    @PostMapping("/trello/card")
    public ResponseEntity<Map<String, Object>> createTrelloCard(@Valid @RequestBody TrelloCardRequest request) {
        try {
            return ResponseEntity.ok(trelloService.createCard(request));
        } catch (Exception e) {
            return integrationError("Trello", e);
        }
    }

    @PostMapping("/trello/export/{projectId}")
    public ResponseEntity<Map<String, Object>> exportProjectToTrello(@PathVariable Long projectId) {
        try {
            return ResponseEntity.ok(trelloService.exportProjectToTrello(projectId, null));
        } catch (Exception e) {
            return integrationError("Trello", e);
        }
    }

    @PostMapping("/trello/import")
    public ResponseEntity<ProjectImportResponse> importProjectsFromTrello(
            @RequestParam(required = false) String listId
    ) {
        try {
            int count = trelloService.importProjectsFromTrelloList(listId);
            return ResponseEntity.ok(new ProjectImportResponse(count, "Import Trello effectué avec succès."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ProjectImportResponse(0, "Erreur Trello : " + e.getMessage()));
        }
    }

    @PostMapping("/trello/import-card")
    public ResponseEntity<ProjectImportResponse> importProjectFromTrelloCard(
            @RequestParam String cardUrl
    ) {
        try {
            int count = trelloService.importProjectFromCard(cardUrl);
            return ResponseEntity.ok(new ProjectImportResponse(count, "Carte Trello importée avec succès."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ProjectImportResponse(0, "Erreur Trello : " + e.getMessage()));
        }
    }

    @PostMapping("/google-drive/upload-text")
    public ResponseEntity<Map<String, Object>> uploadTextToDrive(
            @RequestParam String fileName,
            @RequestBody String content
    ) {
        try {
            return ResponseEntity.ok(googleDriveService.uploadTextFile(fileName, content));
        } catch (Exception e) {
            return integrationError("Google Drive", e);
        }
    }

    @PostMapping("/google-sheets/export/{projectId}")
    public ResponseEntity<Map<String, Object>> exportProjectToGoogleSheets(
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "ProjectsTasks") String sheetName
    ) {
        try {
            return ResponseEntity.ok(googleSheetsService.exportProjectToSheet(projectId, sheetName));
        } catch (Exception e) {
            return integrationError("Google Sheets", e);
        }
    }

    @PostMapping("/google-sheets/import")
    public ResponseEntity<ProjectImportResponse> importProjectsFromGoogleSheets(
            @RequestParam(required = false) String spreadsheetId,
            @RequestParam(defaultValue = "ProjectsTasks") String sheetName
    ) {
        try {
            int count = googleSheetsService.importProjectsFromSheet(spreadsheetId, sheetName);
            return ResponseEntity.ok(new ProjectImportResponse(count, "Import Google Sheets effectué avec succès."));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ProjectImportResponse(0, "Erreur Google Sheets : " + e.getMessage()));
        }
    }

    private ResponseEntity<Map<String, Object>> integrationError(String service, Exception e) {
        boolean isAuthError = e.getMessage() != null &&
                (e.getMessage().contains("401") || e.getMessage().contains("UNAUTHORIZED"));
        String message = isAuthError
                ? "Le token " + service + " a expiré. Veuillez renouveler le token dans application.properties."
                : "Erreur " + service + " : " + e.getMessage();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("error", true);
        body.put("message", message);
        HttpStatus status = isAuthError ? HttpStatus.UNAUTHORIZED : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(body);
    }
}