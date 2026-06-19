package com.example.projectmanager.service;

import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.ProjectStatus;
import com.example.projectmanager.model.Tache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

@Service
public class GoogleDriveService {

    private final RestTemplate restTemplate;

    @Value("${google.drive.access-token:}")
    private String accessToken;

    public GoogleDriveService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Map<String, Object> uploadTextFile(String fileName, String content) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new IllegalStateException("Configurer google.drive.access-token dans application.properties");
        }

        String url = "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart";

        HttpHeaders metadataHeaders = new HttpHeaders();
        metadataHeaders.setContentType(MediaType.APPLICATION_JSON);

        String metadataJson = """
                {
                  "name": "%s",
                  "mimeType": "text/plain"
                }
                """.formatted(fileName);

        HttpEntity<String> metadataPart = new HttpEntity<>(metadataJson, metadataHeaders);

        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.TEXT_PLAIN);

        ByteArrayResource fileResource = new ByteArrayResource(content.getBytes(StandardCharsets.UTF_8)) {
            @Override
            public String getFilename() {
                return fileName;
            }
        };

        HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(fileResource, fileHeaders);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("metadata", metadataPart);
        body.add("file", filePart);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                requestEntity,
                Map.class
        );

        return response.getBody();
    }

    @Service
    public static class GoogleSheetsService {

        private final RestTemplate restTemplate;
        private final ProjectService projectService;

        @Value("${google.drive.access-token:}")
        private String accessToken;

        public GoogleSheetsService(RestTemplate restTemplate, ProjectService projectService) {
            this.restTemplate = restTemplate;
            this.projectService = projectService;
        }

        public Map<String, Object> exportProjectToSheet(Long projectId, String sheetName) {
            ensureAccessToken();

            Project project = projectService.findEntityWithTaches(projectId);
            String finalSheetName = (sheetName == null || sheetName.isBlank()) ? "ProjectsTasks" : sheetName.trim();

            Map<String, Object> spreadsheet = createSpreadsheet(project.getNom(), finalSheetName);
            String spreadsheetId = String.valueOf(spreadsheet.get("spreadsheetId"));
            Object spreadsheetUrl = spreadsheet.get("spreadsheetUrl");

            writeProjectRows(spreadsheetId, finalSheetName, project);

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("message", "Projet exporté vers Google Sheets avec succès.");
            response.put("spreadsheetId", spreadsheetId);
            response.put("spreadsheetUrl", spreadsheetUrl);
            response.put("sheetName", finalSheetName);
            response.put("projectId", project.getId());
            response.put("projectName", project.getNom());

            return response;
        }

        public int importProjectsFromSheet(String spreadsheetId, String sheetName) {
            ensureAccessToken();

            if (spreadsheetId == null || spreadsheetId.isBlank()) {
                throw new IllegalArgumentException("Le spreadsheetId est obligatoire.");
            }

            String finalSheetName = (sheetName == null || sheetName.isBlank()) ? "ProjectsTasks" : sheetName.trim();
            List<List<String>> rows = readSheetValues(spreadsheetId.trim(), finalSheetName);

            if (rows.isEmpty()) {
                throw new IllegalArgumentException("La feuille Google Sheets est vide.");
            }

            if (rows.size() == 1) {
                throw new IllegalArgumentException("La feuille ne contient que l'en-tête, aucune donnée à importer.");
            }

            Map<String, Project> projectMap = new LinkedHashMap<>();

            for (int i = 1; i < rows.size(); i++) {
                List<String> row = rows.get(i);

                if (isBlankRow(row)) {
                    continue;
                }

                String projectNom = getCell(row, 0, true, "project_nom", i + 1);
                String projectDesignation = getCell(row, 1, true, "project_designation", i + 1);
                String projectStatusRaw = getCell(row, 2, true, "project_status", i + 1);
                String projectDateDebutRaw = getCell(row, 3, true, "project_date_debut", i + 1);
                String projectDateFinRaw = getCell(row, 4, true, "project_date_fin", i + 1);

                String tacheNom = getCell(row, 5, true, "tache_nom", i + 1);
                String tacheDateDebutRaw = getCell(row, 6, true, "tache_date_debut", i + 1);
                String tacheDateFinRaw = getCell(row, 7, true, "tache_date_fin", i + 1);
                String ajoutePar = getCell(row, 8, true, "ajoute_par", i + 1);
                String termineeRaw = getCell(row, 9, false, "terminee", i + 1);

                ProjectStatus status = parseStatus(projectStatusRaw);
                LocalDate projectDateDebut = parseDate(projectDateDebutRaw, "project_date_debut", i + 1);
                LocalDate projectDateFin = parseDate(projectDateFinRaw, "project_date_fin", i + 1);
                LocalDate tacheDateDebut = parseDate(tacheDateDebutRaw, "tache_date_debut", i + 1);
                LocalDate tacheDateFin = parseDate(tacheDateFinRaw, "tache_date_fin", i + 1);
                boolean terminee = parseBoolean(termineeRaw);

                String projectKey = projectNom.trim() + "|" + projectDesignation.trim() + "|" + status.name()
                        + "|" + projectDateDebut + "|" + projectDateFin;

                Project project = projectMap.computeIfAbsent(projectKey, key -> {
                    Project p = new Project();
                    p.setNom(projectNom.trim());
                    p.setDesignation(projectDesignation.trim());
                    p.setStatus(status);
                    p.setDateDebut(projectDateDebut);
                    p.setDateFin(projectDateFin);
                    return p;
                });

                Tache tache = new Tache();
                tache.setNom(tacheNom.trim());
                tache.setDateDebut(tacheDateDebut);
                tache.setDateFin(tacheDateFin);
                tache.setAjoutePar(ajoutePar.trim());
                tache.setTerminee(terminee);

                project.addTache(tache);
            }

            List<Project> projects = new ArrayList<>(projectMap.values());
            return projectService.importExternalProjects(projects);
        }

        private Map<String, Object> createSpreadsheet(String projectName, String sheetName) {
            String url = "https://sheets.googleapis.com/v4/spreadsheets";

            Map<String, Object> properties = new LinkedHashMap<>();
            properties.put("title", "Export Projet - " + safeString(projectName));

            Map<String, Object> sheetProperties = new LinkedHashMap<>();
            sheetProperties.put("title", sheetName);

            Map<String, Object> sheet = new LinkedHashMap<>();
            sheet.put("properties", sheetProperties);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("properties", properties);
            body.put("sheets", List.of(sheet));

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, buildJsonHeaders());

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<>() {
                    }
            );

            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide de Google Sheets lors de la création du fichier."));
        }

        private void writeProjectRows(String spreadsheetId, String sheetName, Project project) {
            String encodedRange = encode(sheetName + "!A1");
            String url = "https://sheets.googleapis.com/v4/spreadsheets/" + spreadsheetId
                    + "/values/" + encodedRange
                    + "?valueInputOption=USER_ENTERED";

            List<List<Object>> values = new ArrayList<>();
            values.add(List.of(
                    "project_nom",
                    "project_designation",
                    "project_status",
                    "project_date_debut",
                    "project_date_fin",
                    "tache_nom",
                    "tache_date_debut",
                    "tache_date_fin",
                    "ajoute_par",
                    "terminee"
            ));

            for (Tache tache : project.getTaches()) {
                values.add(List.of(
                        safeString(project.getNom()),
                        safeString(project.getDesignation()),
                        project.getStatus() != null ? project.getStatus().name() : "",
                        project.getDateDebut() != null ? project.getDateDebut().toString() : "",
                        project.getDateFin() != null ? project.getDateFin().toString() : "",
                        safeString(tache.getNom()),
                        tache.getDateDebut() != null ? tache.getDateDebut().toString() : "",
                        tache.getDateFin() != null ? tache.getDateFin().toString() : "",
                        safeString(tache.getAjoutePar()),
                        String.valueOf(tache.isTerminee())
                ));
            }

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("range", sheetName + "!A1");
            body.put("majorDimension", "ROWS");
            body.put("values", values);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, buildJsonHeaders());

            restTemplate.exchange(
                    url,
                    HttpMethod.PUT,
                    request,
                    new ParameterizedTypeReference<Map<String, Object>>() {
                    }
            );
        }

        private List<List<String>> readSheetValues(String spreadsheetId, String sheetName) {
            String encodedRange = encode(sheetName + "!A:J");
            String url = "https://sheets.googleapis.com/v4/spreadsheets/" + spreadsheetId + "/values/" + encodedRange;

            HttpEntity<Void> request = new HttpEntity<>(buildJsonHeaders());

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    request,
                    new ParameterizedTypeReference<>() {
                    }
            );

            Map<String, Object> body = response.getBody();
            if (body == null || !body.containsKey("values")) {
                return Collections.emptyList();
            }

            Object valuesObj = body.get("values");
            if (!(valuesObj instanceof List<?> rawRows)) {
                return Collections.emptyList();
            }

            List<List<String>> result = new ArrayList<>();
            for (Object rowObj : rawRows) {
                if (rowObj instanceof List<?> rawRow) {
                    List<String> row = new ArrayList<>();
                    for (Object cell : rawRow) {
                        row.add(cell == null ? "" : String.valueOf(cell));
                    }
                    result.add(row);
                }
            }

            return result;
        }

        private HttpHeaders buildJsonHeaders() {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setAccept(List.of(MediaType.APPLICATION_JSON));
            return headers;
        }

        private void ensureAccessToken() {
            if (accessToken == null || accessToken.isBlank()) {
                throw new IllegalStateException("Configurer google.drive.access-token dans application.properties");
            }
        }

        private String getCell(List<String> row, int index, boolean required, String columnName, int lineNumber) {
            String value = index < row.size() ? row.get(index) : "";
            if (required && (value == null || value.trim().isEmpty())) {
                throw new IllegalArgumentException("La colonne '" + columnName + "' est vide à la ligne " + lineNumber);
            }
            return value == null ? "" : value.trim();
        }

        private boolean isBlankRow(List<String> row) {
            return row == null || row.stream().allMatch(v -> v == null || v.trim().isEmpty());
        }

        private ProjectStatus parseStatus(String rawStatus) {
            try {
                return ProjectStatus.valueOf(rawStatus.trim().toUpperCase());
            } catch (Exception e) {
                throw new IllegalArgumentException("Status invalide : " + rawStatus);
            }
        }

        private LocalDate parseDate(String rawValue, String columnName, int lineNumber) {
            try {
                return LocalDate.parse(rawValue.trim());
            } catch (Exception e) {
                throw new IllegalArgumentException(
                        "Date invalide dans la colonne '" + columnName + "' à la ligne " + lineNumber + " : " + rawValue
                );
            }
        }

        private boolean parseBoolean(String rawValue) {
            if (rawValue == null || rawValue.isBlank()) {
                return false;
            }
            return Boolean.parseBoolean(rawValue.trim());
        }

        private String encode(String value) {
            return URLEncoder.encode(value, StandardCharsets.UTF_8);
        }

        private String safeString(String value) {
            return value == null ? "" : value;
        }
    }
}