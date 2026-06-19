package com.pfe.projet.Reunions;

import com.opencsv.CSVWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.List;

// CORRECTIONS :
// - @RequiredArgsConstructor + final fields : injection via constructeur
// - Suppression du ReunionMapper inutilisé
// - Ajout du BOM UTF-8 pour compatibilité Excel
// - Gestion des nulls pour les dates
@Service
@RequiredArgsConstructor
public class CsvExportService {

    private final ReunionRepository reunionRepository;

    public byte[] exportReunionsToCsv() throws IOException {
        List<Reunion> reunions = reunionRepository.findAll();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        // BOM UTF-8 pour compatibilité Excel
        byteArrayOutputStream.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        try (CSVWriter writer = new CSVWriter(new OutputStreamWriter(byteArrayOutputStream, StandardCharsets.UTF_8))) {
            writer.writeNext(new String[]{
                    "ID", "Titre", "Description", "Date", "Heure", "Lieu",
                    "Type", "Client ID", "Participants", "Procès-verbal"
            });

            for (Reunion r : reunions) {
                String participants = r.getUserIds() != null
                        ? r.getUserIds().stream().map(Object::toString).reduce("", (a, b) -> a.isEmpty() ? b : a + "|" + b)
                        : "";
                writer.writeNext(new String[]{
                        r.getId() != null ? r.getId().toString() : "",
                        r.getTitre() != null ? r.getTitre() : "",
                        r.getDescription() != null ? r.getDescription() : "",
                        r.getDate() != null ? dateFormat.format(r.getDate()) : "",
                        r.getHeure() != null ? r.getHeure() : "",
                        r.getLieu() != null ? r.getLieu() : "",
                        r.getType() != null ? r.getType().name() : "",
                        r.getClientId() != null ? r.getClientId().toString() : "",
                        participants,
                        r.getPv() != null ? r.getPv() : ""
                });
            }
        }

        return byteArrayOutputStream.toByteArray();
    }

    public List<Reunion> getReunionsList() {
        return reunionRepository.findAll();
    }
}