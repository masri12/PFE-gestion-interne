package com.pfe.projet.Routine;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.pfe.projet.user.UserResponse;

// CORRECTION : @RequiredArgsConstructor → injection uniquement via constructeur (fini @Autowired sur champ)
@RestController
@RequestMapping("api/v1/Routines")
@RequiredArgsConstructor
public class RoutineController {

    private final RoutineService service;
    private final CsvExportService csvExportService;

    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportRoutinesToCsv() throws IOException {
        byte[] csvContent = csvExportService.exportRoutinesToCsv();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=routines.csv")
                .header(HttpHeaders.CONTENT_TYPE, "text/csv")
                .body(csvContent);
    }

    @PostMapping
    public ResponseEntity<Long> createRoutine(@RequestBody @Valid RoutineRequest request) {
        return ResponseEntity.ok(service.createRoutine(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateRoutine(
            @PathVariable Long id,
            @RequestBody @Valid RoutineRequest request
    ) {
        service.updateRoutine(id, request);
        return ResponseEntity.accepted().build();
    }

    @GetMapping
    public ResponseEntity<List<RoutineResponse>> findAll() {
        return ResponseEntity.ok(service.findAllRoutines());
    }

    @GetMapping("/exist/{routine-id}")
    public ResponseEntity<Boolean> existsById(@PathVariable("routine-id") Long routineId) {
        return ResponseEntity.ok(service.existsById(routineId));
    }

    @GetMapping("/{routine-id}")
    public ResponseEntity<RoutineResponse> findById(@PathVariable("routine-id") Long routineId) {
        return ResponseEntity.ok(service.findById(routineId));
    }

    @DeleteMapping("/{routine-id}")
    public ResponseEntity<Void> delete(@PathVariable("routine-id") Long routineId) {
        service.deleteRoutine(routineId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/loadResponsable/{routineIds}")
    public ResponseEntity<List<UserResponse>> loadResponsablesForRoutines(@PathVariable List<Long> routineIds) {
        return ResponseEntity.ok(service.loadResponsableForRoutine(routineIds));
    }

    @PostMapping("/{routineId}/users")
    public ResponseEntity<Void> assignUsersToRoutine(
            @PathVariable Long routineId,
            @RequestBody List<Long> userIds
    ) {
        if (userIds != null && !userIds.isEmpty()) {
            service.updateUserId(routineId, userIds.get(0));
        }
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{routineId}/documents")
    public ResponseEntity<Void> addDocument(
            @PathVariable Long routineId,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        service.addDocumentToRoutine(routineId, file);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/{routineId}/documents")
    public ResponseEntity<String> getDocuments(@PathVariable Long routineId) {
        return ResponseEntity.ok(service.getDocuments(routineId));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        service.updateStatus(id, body.get("statut"));
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{routineId}/responsables")
    public ResponseEntity<Void> updateResponsables(
            @PathVariable Long routineId,
            @RequestBody Map<String, List<Long>> body
    ) {
        List<Long> userIds = body.getOrDefault("userIds", List.of());
        if (!userIds.isEmpty()) {
            service.updateUserId(routineId, userIds.get(0));
        }
        return ResponseEntity.accepted().build();
    }
}
