package com.example.projectmanager.controller;

import com.example.projectmanager.dto.*;
import com.example.projectmanager.model.ProjectStatus;
import com.example.projectmanager.service.ProjectExportService;
import com.example.projectmanager.service.ProjectImportService;
import com.example.projectmanager.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/Projects")
@CrossOrigin(origins = "*")
public class ProjectController {

    private final ProjectService service;
    private final ProjectExportService exportService;
    private final ProjectImportService importService;

    public ProjectController(ProjectService service,
                             ProjectExportService exportService,
                             ProjectImportService importService) {
        this.service       = service;
        this.exportService = exportService;
        this.importService = importService;
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────────

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.status(201).body(service.create(request));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProjectResponse> update(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProjectResponse>> getAll() {
        return ResponseEntity.ok(service.findAll());
    }

    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProjectResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ── Tâches ────────────────────────────────────────────────────────────────────

    /** Retourne toutes les tâches d'un projet */
    @GetMapping(value = "/{id}/taches", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TacheResponse>> getTaches(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTachesByProject(id));
    }

    /** Ajoute une tâche à un projet existant */
    @PostMapping(value = "/{id}/taches",
                 consumes = MediaType.APPLICATION_JSON_VALUE,
                 produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TacheResponse> addTache(@PathVariable Long id,
                                                   @RequestBody TacheRequest request) {
        return ResponseEntity.status(201).body(service.addTache(id, request));
    }

    // ── Stats ─────────────────────────────────────────────────────────────────────

    @GetMapping(value = "/stats", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProjectStatsResponse> stats() {
        return ResponseEntity.ok(service.getStats());
    }

    @GetMapping(value = "/stats/monthly", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProjectMonthlyCountResponse>> monthlyStats() {
        return ResponseEntity.ok(service.getMonthlyStats());
    }

    // ── Search ────────────────────────────────────────────────────────────────────

    @GetMapping(value = "/search", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProjectResponse>> searchByName(@RequestParam String nom) {
        return ResponseEntity.ok(service.searchByName(nom));
    }

    @GetMapping(value = "/search/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProjectResponse>> searchByStatus(@RequestParam ProjectStatus status) {
        return ResponseEntity.ok(service.searchByStatus(status));
    }

    @GetMapping(value = "/filter", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<ProjectResponse>> filter(
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(service.filter(nom, status, month, year));
    }

    // ── Export / Import ────────────────────────────────────────────────────────────

    @PostMapping(value = "/import/csv",
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
                 produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ProjectImportResponse> importCsv(@RequestParam("file") MultipartFile file) {
        int count = importService.importCsv(file);
        return ResponseEntity.ok(new ProjectImportResponse(count, "Import CSV effectué avec succès."));
    }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportExcel() {
        byte[] data = exportService.exportToExcel(service.findAllEntities());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("projects.xlsx").build());
        return ResponseEntity.ok().headers(headers).body(data);
    }

    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf() {
        byte[] data = exportService.exportToPdf(service.findAllEntities());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename("projects.pdf").build());
        return ResponseEntity.ok().headers(headers).body(data);
    }
}