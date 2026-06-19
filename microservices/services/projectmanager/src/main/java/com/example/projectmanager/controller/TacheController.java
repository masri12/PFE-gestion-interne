package com.example.projectmanager.controller;

import com.example.projectmanager.dto.TacheRequest;
import com.example.projectmanager.dto.TacheResponse;
import com.example.projectmanager.service.TacheService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin(origins = "*")
public class TacheController {

    private final TacheService tacheService;

    public TacheController(TacheService tacheService) {
        this.tacheService = tacheService;
    }

    /** Modifier une tâche existante */
    @PutMapping("/api/v1/Taches/{id}")
    public ResponseEntity<TacheResponse> update(@PathVariable Long id,
                                                @RequestBody TacheRequest request) {
        return ResponseEntity.ok(tacheService.update(id, request));
    }

    /** Supprimer une tâche */
    @DeleteMapping("/api/v1/Taches/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        tacheService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Marquer une tâche comme terminée */
    @PutMapping("/api/v1/Taches/{id}/terminer")
    public ResponseEntity<TacheResponse> terminer(@PathVariable Long id) {
        return ResponseEntity.ok(tacheService.marquerCommeTerminee(id));
    }
}