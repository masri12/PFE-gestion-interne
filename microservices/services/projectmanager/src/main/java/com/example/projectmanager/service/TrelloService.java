package com.example.projectmanager.service;

import com.example.projectmanager.dto.TrelloCardRequest;
import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.ProjectStatus;
import com.example.projectmanager.model.Tache;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TrelloService {

    private final RestTemplate restTemplate;
    private final ProjectService projectService;

    @Value("${trello.key:}")
    private String trelloKey;

    @Value("${trello.token:}")
    private String trelloToken;

    @Value("${trello.board-id:}")
    private String trelloBoardId;

    @Value("${trello.default-list-name:ProjectsTasks}")
    private String defaultListName;

    public TrelloService(RestTemplate restTemplate, ProjectService projectService) {
        this.restTemplate = restTemplate;
        this.projectService = projectService;
    }

    public Map<String, Object> createCard(TrelloCardRequest request) {
        ensureCredentials();

        String listId = resolveListId(request.getListId());

        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Le nom de la carte est obligatoire.");
        }

        String url = "https://api.trello.com/1/cards";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("idList", listId);
        form.add("name", request.getName().trim());
        form.add("desc", request.getDescription() == null ? "" : request.getDescription().trim());
        form.add("key", trelloKey);
        form.add("token", trelloToken);

        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );

            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide de Trello."));
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de la création de la carte Trello."));
        }
    }

    public Map<String, Object> exportProjectToTrello(Long projectId, String listId) {
        ensureCredentials();

        String resolvedListId = resolveListId(listId);
        Project project = projectService.findEntityWithTaches(projectId);

        String description = buildProjectDescription(project);
        Map<String, Object> card = createProjectCard(resolvedListId, project.getNom(), description);

        String cardId = String.valueOf(card.get("id"));
        Object cardUrl = card.get("url");

        Map<String, Object> checklist = createChecklist(cardId, "Taches");
        String checklistId = String.valueOf(checklist.get("id"));

        if (project.getTaches() != null) {
            for (Tache tache : project.getTaches()) {
                Map<String, Object> checkItem = addChecklistItem(checklistId, buildTaskLine(tache));
                String checkItemId = String.valueOf(checkItem.get("id"));

                if (tache.isTerminee()) {
                    updateChecklistItemState(cardId, checkItemId, "complete");
                }
            }
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "Projet exporté vers Trello avec succès.");
        response.put("projectId", project.getId());
        response.put("projectName", project.getNom());
        response.put("cardId", cardId);
        response.put("cardUrl", cardUrl);
        response.put("checklistId", checklistId);
        response.put("listId", resolvedListId);

        return response;
    }

    public int importProjectFromCard(String cardIdOrUrl) {
        ensureCredentials();

        String cardId = extractCardId(cardIdOrUrl);
        Map<String, Object> card = fetchCard(cardId);

        String cardName = toStringValue(card.get("name"));
        String cardDesc = toStringValue(card.get("desc"));

        if (cardName.isBlank()) {
            throw new IllegalArgumentException("Carte Trello invalide : nom manquant.");
        }

        Project project = new Project();
        project.setNom(cardName.trim());
        project.setStatus(ProjectStatus.EN_COURS);
        project.setDateDebut(LocalDate.now());
        project.setDateFin(LocalDate.now().plusMonths(1));

        if (looksLikeProjectCard(cardDesc)) {
            try {
                ProjectMetadata meta = parseProjectDescription(cardDesc);
                project.setDesignation(meta.designation);
                project.setStatus(meta.status);
                project.setDateDebut(meta.dateDebut);
                project.setDateFin(meta.dateFin);
            } catch (Exception ignored) {}
        }

        List<Tache> taches = parseTachesFromChecklists(card.get("checklists"));

        if (taches.isEmpty()) {
            taches = parseTachesFromDescription(cardDesc);
        }

        if (taches.isEmpty()) {
            Tache defaultTache = new Tache();
            defaultTache.setNom(cardName.trim());
            defaultTache.setDateDebut(project.getDateDebut());
            defaultTache.setDateFin(project.getDateFin());
            defaultTache.setAjoutePar("Trello Import");
            taches.add(defaultTache);
        }

        for (Tache tache : taches) {
            project.addTache(tache);
        }

        return projectService.importExternalProjects(List.of(project));
    }

    private String extractCardId(String cardIdOrUrl) {
        if (cardIdOrUrl == null || cardIdOrUrl.isBlank()) {
            throw new IllegalArgumentException("URL ou ID de carte Trello requis.");
        }
        if (cardIdOrUrl.contains("trello.com/c/")) {
            String[] parts = cardIdOrUrl.split("trello\\.com/c/");
            return parts[1].split("/")[0].trim();
        }
        return cardIdOrUrl.trim();
    }

    private Map<String, Object> fetchCard(String cardId) {
        String url = "https://api.trello.com/1/cards/" + cardId
                + "?checklists=all&fields=name,desc,url"
                + "&key=" + trelloKey + "&token=" + trelloToken;

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url, HttpMethod.GET, new HttpEntity<>(headers),
                    new ParameterizedTypeReference<>() {}
            );
            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide de Trello."));
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Carte Trello introuvable ou accès refusé."));
        }
    }

    public int importProjectsFromTrelloList(String listId) {
        ensureCredentials();

        String resolvedListId = resolveListId(listId);

        List<Map<String, Object>> cards = readCardsFromList(resolvedListId);
        if (cards.isEmpty()) {
            throw new IllegalArgumentException("Aucune carte trouvée dans cette liste Trello.");
        }

        List<Project> projects = new ArrayList<>();

        for (Map<String, Object> card : cards) {
            String cardName = toStringValue(card.get("name"));
            String cardDesc = toStringValue(card.get("desc"));

            if (cardName.isBlank()) {
                continue;
            }

            if (!looksLikeProjectCard(cardDesc)) {
                continue;
            }

            try {
                ProjectMetadata meta = parseProjectDescription(cardDesc);

                Project project = new Project();
                project.setNom(cardName.trim());
                project.setDesignation(meta.designation);
                project.setStatus(meta.status);
                project.setDateDebut(meta.dateDebut);
                project.setDateFin(meta.dateFin);

                List<Tache> taches = parseTachesFromChecklists(card.get("checklists"));

                if (taches.isEmpty()) {
                    taches = parseTachesFromDescription(cardDesc);
                }

                if (taches.isEmpty()) {
                    continue;
                }

                for (Tache tache : taches) {
                    project.addTache(tache);
                }

                projects.add(project);
            } catch (Exception ignored) {
                // ignore les cartes Trello non conformes
            }
        }

        if (projects.isEmpty()) {
            throw new IllegalArgumentException(
                    "Aucun projet valide à importer depuis cette liste Trello. Utilisez une liste dédiée contenant uniquement les cartes exportées par l'application."
            );
        }

        return projectService.importExternalProjects(projects);
    }

    private boolean looksLikeProjectCard(String desc) {
        if (desc == null || desc.isBlank()) {
            return false;
        }

        return desc.contains("PROJECT_DESIGNATION:")
                || desc.contains("PROJECT_STATUS:")
                || desc.contains("STATUS:")
                || desc.contains("PROJECT_DATE_DEBUT:")
                || desc.contains("START_DATE:");
    }

    private String resolveListId(String listId) {
        if (listId != null && !listId.isBlank()) {
            return listId.trim();
        }

        if (trelloBoardId == null || trelloBoardId.isBlank()) {
            throw new IllegalStateException("Configurer trello.board-id pour utiliser la liste Trello par défaut.");
        }

        String url = "https://api.trello.com/1/boards/" + trelloBoardId
                + "/lists?fields=id,name&key=" + trelloKey + "&token=" + trelloToken;

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    new HttpEntity<>(headers),
                    new ParameterizedTypeReference<>() {}
            );

            List<Map<String, Object>> lists = Optional.ofNullable(response.getBody()).orElse(List.of());

            return lists.stream()
                    .filter(list -> defaultListName.equalsIgnoreCase(String.valueOf(list.get("name"))))
                    .map(list -> String.valueOf(list.get("id")))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Liste Trello par défaut introuvable : " + defaultListName
                    ));
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de la récupération de la liste Trello par défaut."));
        }
    }

    private Map<String, Object> createProjectCard(String listId, String projectName, String description) {
        String url = "https://api.trello.com/1/cards";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("idList", listId);
        form.add("name", projectName);
        form.add("desc", description);
        form.add("key", trelloKey);
        form.add("token", trelloToken);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<>() {}
            );

            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide lors de la création de la carte Trello."));
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de la création de la carte Trello."));
        }
    }

    private Map<String, Object> createChecklist(String cardId, String checklistName) {
        String url = "https://api.trello.com/1/checklists";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("idCard", cardId);
        form.add("name", checklistName);
        form.add("key", trelloKey);
        form.add("token", trelloToken);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<>() {}
            );

            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide lors de la création de la checklist Trello."));
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de la création de la checklist Trello."));
        }
    }

    private Map<String, Object> addChecklistItem(String checklistId, String itemName) {
        String url = "https://api.trello.com/1/checklists/" + checklistId + "/checkItems";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("name", itemName);
        form.add("key", trelloKey);
        form.add("token", trelloToken);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(form, headers);

        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    new ParameterizedTypeReference<>() {}
            );

            return Optional.ofNullable(response.getBody())
                    .orElseThrow(() -> new IllegalStateException("Réponse vide lors de l'ajout d'un checkItem Trello."));
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de l'ajout d'un élément à la checklist Trello."));
        }
    }

    private void updateChecklistItemState(String cardId, String checkItemId, String state) {
        String url = "https://api.trello.com/1/cards/" + cardId + "/checkItem/" + checkItemId;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("state", state);
        form.add("key", trelloKey);
        form.add("token", trelloToken);

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(form, headers);

        try {
            restTemplate.exchange(
                    url,
                    HttpMethod.PUT,
                    request,
                    new ParameterizedTypeReference<Map<String, Object>>() {}
            );
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de la mise à jour du statut d'une tâche Trello."));
        }
    }

    private List<Map<String, Object>> readCardsFromList(String listId) {
        String url = "https://api.trello.com/1/lists/" + listId
                + "/cards?fields=name,desc,url&checklists=all"
                + "&key=" + trelloKey
                + "&token=" + trelloToken;

        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        HttpEntity<Void> request = new HttpEntity<>(headers);

        try {
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    request,
                    new ParameterizedTypeReference<>() {}
            );

            return Optional.ofNullable(response.getBody()).orElse(Collections.emptyList());
        } catch (HttpStatusCodeException ex) {
            throw new IllegalStateException(buildTrelloErrorMessage(ex, "Erreur lors de la lecture des cartes Trello."));
        }
    }

    private List<Tache> parseTachesFromChecklists(Object checklistsObj) {
        List<Tache> taches = new ArrayList<>();

        if (!(checklistsObj instanceof List<?> checklists)) {
            return taches;
        }

        for (Object checklistObj : checklists) {
            if (!(checklistObj instanceof Map<?, ?> checklistMap)) {
                continue;
            }

            Object checkItemsObj = checklistMap.get("checkItems");
            if (!(checkItemsObj instanceof List<?> checkItems)) {
                continue;
            }

            for (Object itemObj : checkItems) {
                if (!(itemObj instanceof Map<?, ?> itemMap)) {
                    continue;
                }

                String name = toStringValue(itemMap.get("name"));
                String state = toStringValue(itemMap.get("state"));

                if (name.isBlank()) {
                    continue;
                }

                try {
                    Tache tache = parseTaskLine(name);
                    tache.setTerminee("complete".equalsIgnoreCase(state));
                    taches.add(tache);
                } catch (Exception ignored) {
                }
            }
        }

        return taches;
    }

    private List<Tache> parseTachesFromDescription(String desc) {
        List<Tache> taches = new ArrayList<>();

        if (desc == null || desc.isBlank()) {
            return taches;
        }

        String[] lines = desc.split("\\r?\\n");
        Pattern pattern = Pattern.compile("^-\\s*(.+?)\\s*\\|\\s*(\\d{4}-\\d{2}-\\d{2})\\s*->\\s*(\\d{4}-\\d{2}-\\d{2})\\s*\\|\\s*(.+?)\\s*\\|\\s*(DONE|TODO)\\s*$");

        for (String line : lines) {
            Matcher matcher = pattern.matcher(line.trim());
            if (!matcher.matches()) {
                continue;
            }

            Tache tache = new Tache();
            tache.setNom(matcher.group(1).trim());
            tache.setDateDebut(LocalDate.parse(matcher.group(2).trim()));
            tache.setDateFin(LocalDate.parse(matcher.group(3).trim()));
            tache.setAjoutePar(matcher.group(4).trim());
            tache.setTerminee("DONE".equalsIgnoreCase(matcher.group(5).trim()));
            taches.add(tache);
        }

        return taches;
    }

    private String buildProjectDescription(Project project) {
        return "PROJECT_DESIGNATION: " + safe(project.getDesignation()) + "\n"
                + "PROJECT_STATUS: " + (project.getStatus() != null ? project.getStatus().name() : "") + "\n"
                + "PROJECT_DATE_DEBUT: " + (project.getDateDebut() != null ? project.getDateDebut() : "") + "\n"
                + "PROJECT_DATE_FIN: " + (project.getDateFin() != null ? project.getDateFin() : "");
    }

    private String buildTaskLine(Tache tache) {
        return safe(tache.getNom()) + " | "
                + (tache.getDateDebut() != null ? tache.getDateDebut() : "") + " | "
                + (tache.getDateFin() != null ? tache.getDateFin() : "") + " | "
                + safe(tache.getAjoutePar());
    }

    private Tache parseTaskLine(String line) {
        String[] parts = line.split("\\|");
        if (parts.length != 4) {
            throw new IllegalArgumentException(
                    "Format de tâche Trello invalide. Format attendu : NOM | DATE_DEBUT | DATE_FIN | AJOUTE_PAR"
            );
        }

        Tache tache = new Tache();
        tache.setNom(parts[0].trim());
        tache.setDateDebut(LocalDate.parse(parts[1].trim()));
        tache.setDateFin(LocalDate.parse(parts[2].trim()));
        tache.setAjoutePar(parts[3].trim());

        return tache;
    }

    private ProjectMetadata parseProjectDescription(String desc) {
        Map<String, String> values = new HashMap<>();

        String[] lines = desc == null ? new String[0] : desc.split("\\r?\\n");
        for (String line : lines) {
            int idx = line.indexOf(':');
            if (idx <= 0) {
                continue;
            }

            String key = line.substring(0, idx).trim();
            String value = line.substring(idx + 1).trim();
            values.put(key, value);
        }

        String designation = firstNonBlank(
                values.get("PROJECT_DESIGNATION"),
                values.get("DESIGNATION")
        );

        String statusRaw = firstNonBlank(
                values.get("PROJECT_STATUS"),
                values.get("STATUS")
        );

        String dateDebutRaw = firstNonBlank(
                values.get("PROJECT_DATE_DEBUT"),
                values.get("START_DATE")
        );

        String dateFinRaw = firstNonBlank(
                values.get("PROJECT_DATE_FIN"),
                values.get("END_DATE")
        );

        if (designation == null || designation.isBlank()) {
            throw new IllegalArgumentException("Description Trello invalide : PROJECT_DESIGNATION manquant.");
        }
        if (statusRaw == null || statusRaw.isBlank()) {
            throw new IllegalArgumentException("Description Trello invalide : STATUS manquant.");
        }
        if (dateDebutRaw == null || dateDebutRaw.isBlank()) {
            throw new IllegalArgumentException("Description Trello invalide : DATE_DEBUT manquant.");
        }
        if (dateFinRaw == null || dateFinRaw.isBlank()) {
            throw new IllegalArgumentException("Description Trello invalide : DATE_FIN manquant.");
        }

        ProjectMetadata metadata = new ProjectMetadata();
        metadata.designation = designation.trim();
        metadata.status = ProjectStatus.valueOf(statusRaw.trim().toUpperCase());
        metadata.dateDebut = LocalDate.parse(dateDebutRaw.trim());
        metadata.dateFin = LocalDate.parse(dateFinRaw.trim());

        return metadata;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private void ensureCredentials() {
        if (trelloKey == null || trelloKey.isBlank()) {
            throw new IllegalStateException("Configurer trello.key dans application.properties");
        }
        if (trelloToken == null || trelloToken.isBlank()) {
            throw new IllegalStateException("Configurer trello.token dans application.properties");
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String toStringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String buildTrelloErrorMessage(HttpStatusCodeException ex, String fallback) {
        String responseBody = ex.getResponseBodyAsString();
        if (responseBody != null && !responseBody.isBlank()) {
            return fallback + " Réponse Trello: " + responseBody;
        }
        return fallback + " Code HTTP Trello: " + ex.getStatusCode();
    }

    private static class ProjectMetadata {
        private String designation;
        private ProjectStatus status;
        private LocalDate dateDebut;
        private LocalDate dateFin;
    }
}