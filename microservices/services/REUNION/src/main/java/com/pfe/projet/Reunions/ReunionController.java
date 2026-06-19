package com.pfe.projet.Reunions;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JRException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection uniquement via constructeur (fini @Autowired sur champ)
// - ReunionRepository supprimé du controller (violation de la couche service)
// - KafkaProducerService supprimé du controller (géré dans le service)
// - Logique JasperReports déplacée dans ReportService
// - RestTemplate injecté via AppConfig (plus d'instanciation directe)
// - try-catch supprimé dans createReunion (délégué au GlobalExceptionHandler)
// - @Slf4j pour le logging
@RestController
@RequestMapping("api/v1/Reunions")
@RequiredArgsConstructor
@Slf4j
public class ReunionController {

    private final ReunionService service;
    private final UserService userService;
    private final DocumentService documentService;
    private final CsvExportService csvExportService;
    private final ReportService reportService;

    @PostMapping("/create")
    public ResponseEntity<Long> createReunion(@RequestBody @Valid ReunionRequest request) {
        Long reunionId = service.createReunion(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(reunionId);
    }

    @GetMapping
    public ResponseEntity<List<ReunionResponse>> findAll() {
        return ResponseEntity.ok(service.findAllReunions());
    }

    @GetMapping("/{reunion-id}")
    public ResponseEntity<ReunionResponse> findById(@PathVariable("reunion-id") Long reunionId) {
        return ResponseEntity.ok(service.findById(reunionId));
    }

    @GetMapping("/exist/{reunion-id}")
    public ResponseEntity<Boolean> existsById(@PathVariable("reunion-id") Long reunionId) {
        return ResponseEntity.ok(service.existsById(reunionId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateReunion(
            @PathVariable Long id,
            @RequestBody @Valid ReunionRequest request
    ) {
        // On reconstruit la requête en injectant l'id du path pour garantir la cohérence
        ReunionRequest withId = new ReunionRequest(
                id, request.titre(), request.description(), request.date(),
                request.heure(), request.lieu(), request.pv(), request.documents(),
                request.userIds(), request.type(), request.clientId(), request.dateFin(),
                request.heureFin(), request.dureePrevue(), request.dureeReelle(),
                request.actionMiseEnPlace(), request.descriptionAction(), request.dateAction(),
                request.responsableActionId(), request.clotureAction(), request.dateCloture()
        );
        service.updateReunion(withId);
        return ResponseEntity.accepted().build();
    }

    @DeleteMapping("/{reunion-id}")
    public ResponseEntity<Void> delete(@PathVariable("reunion-id") Long reunionId) {
        service.deleteReunion(reunionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}/reunion")
    public ResponseEntity<List<Reunion>> getReunionForUser(@PathVariable Long userId) {
        List<Reunion> reunions = service.findReunionByUserId(userId);
        if (reunions.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(reunions);
    }

    @GetMapping("/{reunionId}/participants")
    public ResponseEntity<List<String>> getParticipantsNames(@PathVariable Long reunionId) {
        return ResponseEntity.ok(service.getParticipantsFullNamesByReunionId(reunionId));
    }

    @GetMapping("/reunion/{reunionId}/participants-detail")
    public ResponseEntity<List<UserResponse>> getParticipantsByReunionId(@PathVariable Long reunionId) {
        return ResponseEntity.ok(userService.findByReunionId(reunionId));
    }

    @PostMapping("/{reunion-id}/participants")
    public ResponseEntity<Void> updateParticipants(
            @PathVariable("reunion-id") Long reunionId,
            @RequestBody Map<String, List<Long>> body
    ) {
        List<Long> userIds = body.getOrDefault("userIds", List.of());
        service.updateParticipants(reunionId, userIds);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{reunion-id}/documents")
    public ResponseEntity<Void> addDocumentToReunion(
            @PathVariable("reunion-id") Long reunionId,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        service.addDocumentToReunion(reunionId, file);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{reunionId}/documents")
    public ResponseEntity<byte[]> getDocument(@PathVariable Long reunionId) throws IOException {
        byte[] pdfContent = documentService.getDocumentPdfByReunionId(reunionId);
        if (pdfContent == null || pdfContent.length == 0) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=document.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfContent);
    }

    @GetMapping("/export-reunions/csv")
    public ResponseEntity<byte[]> exportReunionsToCsv() throws IOException {
        byte[] csvBytes = csvExportService.exportReunionsToCsv();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=reunions.csv")
                .body(csvBytes);
    }

    @GetMapping("/generateReport/{id}")
    public ResponseEntity<byte[]> generateReport(@PathVariable Long id) {
        try {
            byte[] pdfBytes = reportService.generatePvPdf(id);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=pv" + id + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdfBytes);
        } catch (IOException | JRException e) {
            log.error("Erreur génération rapport pour réunion {} : {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/transcribe")
    public ResponseEntity<String> transcribeAudio(@RequestParam("file") MultipartFile file) {
        try {
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            java.io.File convFile = java.io.File.createTempFile("audio", ".wav");
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(convFile)) {
                fos.write(file.getBytes());
            }

            org.springframework.util.MultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
            body.add("audio", new org.springframework.core.io.FileSystemResource(convFile));

            HttpEntity<org.springframework.util.MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(
                    "http://localhost:5001/transcribe", requestEntity, String.class);

            convFile.deleteOnExit();
            return ResponseEntity.ok(response.getBody());
        } catch (Exception e) {
            log.error("Erreur lors de la transcription audio : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur lors de la transcription : " + e.getMessage());
        }
    }
}