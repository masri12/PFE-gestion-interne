package com.pfe.projet.Reunions;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;

// CORRECTIONS :
// - @RequiredArgsConstructor : suppression du @Autowired sur constructeur (inutile avec un seul constructeur)
// - @Slf4j : logger SLF4J au lieu de System.out.println
@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final ReunionRepository reunionRepository;

    public byte[] getDocumentPdfByReunionId(Long reunionId) throws IOException {
        Reunion reunion = reunionRepository.findById(reunionId).orElse(null);

        if (reunion == null || reunion.getDocuments() == null || reunion.getDocuments().isEmpty()) {
            log.info("Aucun document trouvé pour la réunion ID : {}", reunionId);
            return null;
        }

        String documents = reunion.getDocuments();
        if (isBase64(documents)) {
            try {
                return Base64.getDecoder().decode(documents);
            } catch (IllegalArgumentException e) {
                log.error("Erreur de décodage Base64 pour la réunion ID {} : {}", reunionId, e.getMessage());
                throw new IOException("Erreur de décodage du document", e);
            }
        }

        File file = new File(documents);
        if (!file.exists()) {
            log.warn("Fichier introuvable pour la réunion ID : {}", reunionId);
            return null;
        }
        return Files.readAllBytes(file.toPath());
    }

    private boolean isBase64(String value) {
        try {
            Base64.getDecoder().decode(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
