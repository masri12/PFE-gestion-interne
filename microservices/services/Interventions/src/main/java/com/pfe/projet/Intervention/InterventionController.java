package com.pfe.projet.Intervention;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

// CORRECTIONS :
// - @RequiredArgsConstructor → injection uniquement via constructeur
// - InterventionRepository supprimé du controller (délégué au service)
// - ClientServiceClient supprimé du controller (délégué au service)
// - RestTemplate injecté (depuis AppConfig), plus d'instanciation directe
// - e.printStackTrace() → log.error()
@RestController
@RequestMapping("api/v1/Interventions")
@RequiredArgsConstructor
@Slf4j
public class InterventionController {

    private final InterventionService service;
    private final UserInterventionService userInterventionService;
    private final CsvExportService csvExportService;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @PostMapping("/{interventionId}/users/{userId}")
    public ResponseEntity<Void> addUserToIntervention(
            @PathVariable Long userId,
            @PathVariable Long interventionId
    ) {
        userInterventionService.addUserToIntervention(userId, interventionId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{interventionId}/users")
    public ResponseEntity<Void> addUsersToIntervention(
            @PathVariable Long interventionId,
            @RequestBody List<Long> userIds
    ) {
        userInterventionService.removeUsersFromIntervention(interventionId);
        userIds.forEach(userId -> userInterventionService.addUserToIntervention(userId, interventionId));
        return ResponseEntity.ok().build();
    }

    @PostMapping
    public ResponseEntity<Long> createIntervention(@RequestBody @Valid InterventionRequest request) {
        return ResponseEntity.ok(service.createIntervention(request));
    }

    @GetMapping("/export-interventions/csv")
    public ResponseEntity<byte[]> exportInterventionsToCsv() throws IOException {
        byte[] csvData = csvExportService.exportInterventionsToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=interventions.csv")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                .body(csvData);
    }

    @PutMapping("/{interventionId}")
    public ResponseEntity<Void> updateIntervention(
            @PathVariable Long interventionId,
            @RequestBody @Valid InterventionRequest request
    ) {
        InterventionRequest withId = new InterventionRequest(
                interventionId, request.clientId(), request.date(), request.objectif(),
                request.statut(), request.heureDebutVisite(), request.heureFinVisite(),
                request.actionsMiseEnPlace(), request.userId(), request.utilisateurs(),
                request.typeIntervention(), request.moyenIntervention(),
                request.categorieIntervention(), request.natureIntervention(),
                request.accesDev(), request.facturation(), request.observationFacturation()
        );
        service.updateIntervention(withId);
        return ResponseEntity.accepted().build();
    }

    @PatchMapping("/{interventionId}/status")
    public ResponseEntity<Void> updateInterventionStatus(
            @PathVariable Long interventionId,
            @RequestBody Map<String, String> body
    ) {
        StatutIntervention statut = StatutIntervention.valueOf(body.get("statut"));
        service.updateInterventionStatus(interventionId, statut);
        return ResponseEntity.accepted().build();
    }

    @GetMapping
    public ResponseEntity<List<InterventionResponse>> findAll() {
        return ResponseEntity.ok(service.findAllInterventions());
    }

    @GetMapping("/exist/{intervention-id}")
    public ResponseEntity<Boolean> existsById(@PathVariable("intervention-id") Long interventionId) {
        return ResponseEntity.ok(service.existsById(interventionId));
    }

    @GetMapping("/{intervention-id}")
    public ResponseEntity<InterventionResponse> findById(@PathVariable("intervention-id") Long interventionId) {
        return ResponseEntity.ok(service.findById(interventionId));
    }

    @DeleteMapping("/{intervention-id}")
    public ResponseEntity<Void> delete(@PathVariable("intervention-id") Long interventionId) {
        service.deleteIntervention(interventionId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<InterventionResponse>> getInterventionsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getInterventionsByUserId(userId));
    }

    @GetMapping("/{intervention-id}/users")
    public ResponseEntity<List<UserResponse>> getUsersByIntervention(
            @PathVariable("intervention-id") Long interventionId
    ) {
        List<UserResponse> users = service.getUsersByIntervention(interventionId);
        if (users.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(users);
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<Interventions>> getInterventionsByClientId(@PathVariable Long clientId) {
        return ResponseEntity.ok(service.getInterventionsByClientId(clientId));
    }

    @GetMapping("/generateReport/{id}")
    public ResponseEntity<byte[]> generateReport(@PathVariable Long id) {
        try {
            byte[] pdf = service.generateReportPdf(id);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=fiche_intervention_" + id + ".pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        } catch (Exception e) {
            log.error("Erreur génération rapport intervention {} : {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/{interventionId}/transcribe")
    public ResponseEntity<String> updateInterventionFromAudio(
            @PathVariable Long interventionId,
            @RequestParam("file") MultipartFile file,
            @RequestParam("type") String type
    ) {
        try {
            String plainText = transcribeFile(file);

            Interventions intervention = service.getById(interventionId);
            if ("objectif".equalsIgnoreCase(type)) {
                intervention.setObjectif(plainText);
            } else if ("actions".equalsIgnoreCase(type)) {
                intervention.setActionsMiseEnPlace(plainText);
            } else {
                return ResponseEntity.badRequest().body("Type invalide. Utiliser 'objectif' ou 'actions'");
            }
            service.save(intervention);
            return ResponseEntity.ok(plainText);
        } catch (Exception e) {
            log.error("Erreur traitement audio : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Erreur traitement audio");
        }
    }

    @PostMapping(value = "/create-from-audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Long> createInterventionFromAudio(
            @RequestParam(value = "objectifFile", required = false) MultipartFile objectifFile,
            @RequestParam(value = "actionsFile", required = false) MultipartFile actionsFile,
            @RequestParam("clientId") Long clientId,
            @RequestParam("date") @DateTimeFormat(pattern = "yyyy-MM-dd") Date date,
            @RequestParam("heureDebut") String heureDebut,
            @RequestParam("heureFin") String heureFin,
            @RequestParam("userId") Long userId,
            @RequestParam("typeIntervention") TypeIntervention typeIntervention,
            @RequestParam("moyenIntervention") MoyenIntervention moyenIntervention,
            @RequestParam("categorieIntervention") CategorieIntervention categorieIntervention,
            @RequestParam("natureIntervention") NatureIntervention natureIntervention,
            @RequestParam("accesDev") boolean accesDev,
            @RequestParam("facturation") boolean facturation,
            @RequestParam(value = "observationFacturation", required = false) String observationFacturation
    ) {
        try {
            String objectif = (objectifFile != null && !objectifFile.isEmpty()) ? transcribeFile(objectifFile) : null;
            String actions = (actionsFile != null && !actionsFile.isEmpty()) ? transcribeFile(actionsFile) : null;

            InterventionRequest request = new InterventionRequest(
                    null, clientId, date, objectif, StatutIntervention.EN_ATTENTE,
                    heureDebut, heureFin, actions, userId, null,
                    typeIntervention, moyenIntervention, categorieIntervention,
                    natureIntervention, accesDev, facturation, observationFacturation
            );
            return ResponseEntity.ok(service.createIntervention(request));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur traitement audio", e);
        }
    }

    @PostMapping("/transcribe")
    public ResponseEntity<String> transcribeAudio(@RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(transcribeFile(file));
        } catch (Exception e) {
            log.error("Erreur transcription : {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Erreur lors de la transcription : " + e.getMessage());
        }
    }

    private String transcribeFile(MultipartFile file) throws IOException {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        File convFile = convertToTempFile(file);
        org.springframework.util.MultiValueMap<String, Object> body = new org.springframework.util.LinkedMultiValueMap<>();
        body.add("audio", new FileSystemResource(convFile));
        HttpEntity<org.springframework.util.MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity("http://localhost:5001/transcribe", requestEntity, String.class);
        convFile.deleteOnExit();
        if (response.getBody() == null) return "";
        try {
            JsonNode node = objectMapper.readTree(response.getBody());
            return node.has("text") ? node.get("text").asText() : response.getBody();
        } catch (Exception e) {
            return response.getBody();
        }
    }

    private File convertToTempFile(MultipartFile file) throws IOException {
        File convFile = File.createTempFile("audio", ".wav");
        try (FileOutputStream fos = new FileOutputStream(convFile)) {
            fos.write(file.getBytes());
        }
        return convFile;
    }
}
