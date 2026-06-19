package com.example.projectmanager.service;

import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.ProjectStatus;
import com.example.projectmanager.model.Tache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;

@Service
public class GoogleSheetsService {

    private final RestTemplate restTemplate;
    private final ProjectService projectService;
    private final IntegrationStateService integrationStateService;
    private final GoogleTokenService googleTokenService;

    @Value("${google.sheets.default-sheet-name:ProjectsTasks}")
    private String defaultSheetName;

    public GoogleSheetsService(
            RestTemplate restTemplate,
            ProjectService projectService,
            IntegrationStateService integrationStateService,
            GoogleTokenService googleTokenService
    ) {
        this.restTemplate = restTemplate;
        this.projectService = projectService;
        this.integrationStateService = integrationStateService;
        this.googleTokenService = googleTokenService;
    }

    public Map<String, Object> exportProjectToSheet(Long projectId, String sheetName) {
        ensureAccessToken();

        Project project = projectService.findEntityWithTaches(projectId);
        String finalSheetName = (sheetName == null || sheetName.isBlank())
                ? defaultSheetName
                : sheetName.trim();

        Map<String, Object> spreadsheet = createSpreadsheet(project.getNom(), finalSheetName);
        String spreadsheetId = String.valueOf(spreadsheet.get("spreadsheetId"));
        String spreadsheetUrl = String.valueOf(spreadsheet.get("spreadsheetUrl"));

        writeProjectData(spreadsheetId, finalSheetName, project);

        integrationStateService.saveLastSpreadsheetId(spreadsheetId);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Projet exporté vers Google Sheets avec succès.");
        response.put("projectId", project.getId());
        response.put("projectName", project.getNom());
        response.put("spreadsheetId", spreadsheetId);
        response.put("spreadsheetUrl", spreadsheetUrl);
        response.put("sheetName", finalSheetName);
        return response;
    }

    public int importProjectsFromSheet(String spreadsheetId, String sheetName) {
        ensureAccessToken();

        String resolvedSpreadsheetId = resolveSpreadsheetId(spreadsheetId);
        String finalSheetName = (sheetName == null || sheetName.isBlank())
                ? defaultSheetName
                : sheetName.trim();

        List<List<Object>> rows = readSheetValues(resolvedSpreadsheetId, finalSheetName);

        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("La feuille Google Sheets est vide.");
        }

        if (rows.size() == 1) {
            throw new IllegalArgumentException("La feuille ne contient que l'en-tête, aucune donnée à importer.");
        }

        validateHeader(rows.get(0));

        Map<String, Project> projectMap = new LinkedHashMap<>();

        for (int i = 1; i < rows.size(); i++) {
            List<Object> row = rows.get(i);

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

        return projectService.importExternalProjects(new ArrayList<>(projectMap.values()));
    }

    private String extractSpreadsheetId(String idOrUrl) {
        if (idOrUrl.contains("docs.google.com/spreadsheets/d/")) {
            String[] parts = idOrUrl.split("/spreadsheets/d/");
            return parts[1].split("/")[0].split("\\?")[0].trim();
        }
        return idOrUrl.trim();
    }

    private String resolveSpreadsheetId(String spreadsheetId) {
        if (spreadsheetId != null && !spreadsheetId.isBlank()) {
            return extractSpreadsheetId(spreadsheetId);
        }

        String lastSpreadsheetId = integrationStateService.getLastSpreadsheetId();
        if (lastSpreadsheetId == null || lastSpreadsheetId.isBlank()) {
            throw new IllegalArgumentException(
                    "Aucun spreadsheetId fourni et aucun dernier export Google Sheets disponible. Exportez d'abord un projet vers Google Sheets."
            );
        }

        return lastSpreadsheetId;
    }

    private Map<String, Object> createSpreadsheet(String projectName, String sheetName) {
        String url = "https://sheets.googleapis.com/v4/spreadsheets";

        HttpHeaders headers = defaultJsonHeaders();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("properties", Map.of("title", "Project_" + sanitizeTitle(projectName)));

        Map<String, Object> sheetProperties = new LinkedHashMap<>();
        sheetProperties.put("title", sheetName);

        Map<String, Object> sheet = new LinkedHashMap<>();
        sheet.put("properties", sheetProperties);

        body.put("sheets", List.of(sheet));

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );

            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide lors de la création du fichier Google Sheets."));
        } catch (HttpStatusCodeException ex) {
            throw googleError(ex);
        }
    }

    private void writeProjectData(String spreadsheetId, String sheetName, Project project) {
        String range = "'" + escapeSheetName(sheetName) + "'!A1";

        String url = "https://sheets.googleapis.com/v4/spreadsheets/"
                + spreadsheetId
                + "/values/"
                + range
                + "?valueInputOption=RAW";

        HttpHeaders headers = defaultJsonHeaders();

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

        if (project.getTaches() == null || project.getTaches().isEmpty()) {
            values.add(List.of(
                    safe(project.getNom()),
                    safe(project.getDesignation()),
                    project.getStatus() != null ? project.getStatus().name() : "",
                    project.getDateDebut() != null ? project.getDateDebut().toString() : "",
                    project.getDateFin() != null ? project.getDateFin().toString() : "",
                    "",
                    "",
                    "",
                    "",
                    "false"
            ));
        } else {
            for (Tache tache : project.getTaches()) {
                values.add(List.of(
                        safe(project.getNom()),
                        safe(project.getDesignation()),
                        project.getStatus() != null ? project.getStatus().name() : "",
                        project.getDateDebut() != null ? project.getDateDebut().toString() : "",
                        project.getDateFin() != null ? project.getDateFin().toString() : "",
                        safe(tache.getNom()),
                        tache.getDateDebut() != null ? tache.getDateDebut().toString() : "",
                        tache.getDateFin() != null ? tache.getDateFin().toString() : "",
                        safe(tache.getAjoutePar()),
                        String.valueOf(tache.isTerminee())
                ));
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("majorDimension", "ROWS");
        body.put("values", values);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            restTemplate.exchange(
                    url,
                    HttpMethod.PUT,
                    entity,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            );
        } catch (HttpStatusCodeException ex) {
            throw googleError(ex);
        }
    }

    private List<List<Object>> readSheetValues(String spreadsheetId, String sheetName) {
        String range = "'" + escapeSheetName(sheetName) + "'";

        String url = "https://sheets.googleapis.com/v4/spreadsheets/"
                + spreadsheetId
                + "/values/"
                + range;

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(googleTokenService.getValidAccessToken());
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );

            Map<String, Object> body = response.getBody();
            if (body == null || !body.containsKey("values")) {
                return Collections.emptyList();
            }

            Object valuesObj = body.get("values");
            if (!(valuesObj instanceof List<?> rows)) {
                return Collections.emptyList();
            }

            List<List<Object>> result = new ArrayList<>();
            for (Object rowObj : rows) {
                if (rowObj instanceof List<?> rowList) {
                    result.add(new ArrayList<>(rowList));
                }
            }

            return result;
        } catch (HttpStatusCodeException ex) {
            throw googleError(ex);
        }
    }

    private HttpHeaders defaultJsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(googleTokenService.getValidAccessToken());
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        return headers;
    }

    private void ensureAccessToken() {
        googleTokenService.getValidAccessToken();
    }

    private void validateHeader(List<Object> headerRow) {
        List<String> expected = List.of(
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
        );

        for (int i = 0; i < expected.size(); i++) {
            String actual = i < headerRow.size() && headerRow.get(i) != null
                    ? String.valueOf(headerRow.get(i)).trim()
                    : "";

            if (!expected.get(i).equalsIgnoreCase(actual)) {
                throw new IllegalArgumentException(
                        "En-tête Google Sheets invalide. Colonne attendue à la position "
                                + (i + 1) + " : " + expected.get(i)
                );
            }
        }
    }

    private boolean isBlankRow(List<Object> row) {
        if (row == null) {
            return true;
        }
        for (Object value : row) {
            if (value != null && !String.valueOf(value).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String getCell(List<Object> row, int index, boolean required, String columnName, int lineNumber) {
        String value = index < row.size() && row.get(index) != null
                ? String.valueOf(row.get(index)).trim()
                : "";

        if (required && value.isBlank()) {
            throw new IllegalArgumentException(
                    "La colonne '" + columnName + "' est vide à la ligne " + lineNumber
            );
        }

        return value;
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

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String sanitizeTitle(String value) {
        if (value == null || value.isBlank()) {
            return "Projet";
        }
        return value.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
    }

    private String escapeSheetName(String value) {
        return value.replace("'", "''");
    }

    private IllegalStateException googleError(HttpStatusCodeException ex) {
        String responseBody = ex.getResponseBodyAsString();
        if (responseBody != null && !responseBody.isBlank()) {
            return new IllegalStateException("Erreur Google Sheets: " + responseBody);
        }
        return new IllegalStateException("Erreur Google Sheets: " + ex.getStatusCode());
    }
}