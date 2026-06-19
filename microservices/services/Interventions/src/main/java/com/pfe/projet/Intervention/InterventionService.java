package com.pfe.projet.Intervention;

import com.pfe.projet.exception.InterventionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

import static java.lang.String.format;

// CORRECTIONS :
// - @RequiredArgsConstructor : injection via constructeur (fini @Autowired sur champ)
// - Logique JasperReports extraite du controller dans generateReportPdf()
// - Méthodes utilitaires : getById(), save(), getInterventionsByUserId()
// - import @GetMapping et @PathVariable supprimés (n'ont rien à faire dans un Service)
// - @Slf4j pour les logs
@Service
@RequiredArgsConstructor
@Slf4j
public class InterventionService {

    private final InterventionRepository repository;
    private final InterventionMapper mapper;
    private final UserClient userClient;
    private final UserInterventionService userInterventionService;
    private final UserInterventionRepository userInterventionRepository;
    private final ClientServiceClient clientServiceClient;
    private final EmailNotificationService emailNotificationService;

    @Transactional
    public Long createIntervention(InterventionRequest request) {
        Interventions intervention = repository.save(mapper.toIntervention(request));
        List<String> emails = new ArrayList<>();
        if (request.userId() != null) {
            userInterventionService.addUserToIntervention(request.userId(), intervention.getId());
            try {
                UserDTO user = userClient.getUserById(request.userId());
                if (user != null && user.getEmail() != null) emails.add(user.getEmail());
            } catch (Exception e) {
                log.warn("[Mail] Impossible de récupérer l'email pour userId={}", request.userId());
            }
        }
        emailNotificationService.notifyInterventionCreated(intervention, emails);
        return intervention.getId();
    }

    @Transactional
    public void updateIntervention(InterventionRequest request) {
        Interventions intervention = repository.findById(request.id())
                .orElseThrow(() -> new InterventionNotFoundException(
                        format("Cannot update: No Intervention found with ID :: %s", request.id())
                ));
        mergeIntervention(intervention, request);
        repository.save(intervention);

        List<String> emails = new ArrayList<>();
        if (request.userId() != null) {
            userInterventionService.removeUsersFromIntervention(intervention.getId());
            userInterventionService.addUserToIntervention(request.userId(), intervention.getId());
            try {
                UserDTO user = userClient.getUserById(request.userId());
                if (user != null && user.getEmail() != null) emails.add(user.getEmail());
            } catch (Exception e) {
                log.warn("[Mail] Impossible de récupérer l'email pour userId={}", request.userId());
            }
        } else {
            userInterventionService.getUsersForIntervention(intervention.getId())
                .stream().map(UserResponse::getEmail).filter(Objects::nonNull).forEach(emails::add);
        }
        emailNotificationService.notifyInterventionUpdated(intervention, emails);
    }

    @Transactional(readOnly = true)
    public List<InterventionResponse> findAllInterventions() {
        return repository.findAll().stream()
                .map(intervention -> {
                    List<UserResponse> users = userInterventionService.getUsersForIntervention(intervention.getId());
                    InterventionResponse response = mapper.fromIntervention(intervention);
                    response.setResponsable(users);
                    return response;
                })
                .collect(Collectors.toList());
    }

    public boolean existsById(Long interventionId) {
        return repository.existsById(interventionId);
    }

    @Transactional(readOnly = true)
    public InterventionResponse findById(Long interventionId) {
        Interventions intervention = repository.findById(interventionId)
                .orElseThrow(() -> new InterventionNotFoundException(
                        format("No intervention found with ID:: %s", interventionId)
                ));
        List<UserResponse> users = userInterventionService.getUsersForIntervention(interventionId);
        InterventionResponse response = mapper.fromIntervention(intervention);
        response.setResponsable(users);
        return response;
    }

    public Interventions getById(Long interventionId) {
        return repository.findById(interventionId)
                .orElseThrow(() -> new InterventionNotFoundException(
                        format("No intervention found with ID:: %s", interventionId)
                ));
    }

    public void save(Interventions intervention) {
        repository.save(intervention);
    }

    @Transactional
    public void updateInterventionStatus(Long interventionId, StatutIntervention statut) {
        Interventions intervention = repository.findById(interventionId)
                .orElseThrow(() -> new InterventionNotFoundException(
                        format("No intervention found with ID:: %s", interventionId)
                ));
        intervention.setStatut(statut);
        repository.save(intervention);
    }

    @Transactional
    public void deleteIntervention(Long interventionId) {
        Interventions intervention = repository.findById(interventionId)
                .orElseThrow(() -> new InterventionNotFoundException(
                        format("No intervention found with ID:: %s", interventionId)
                ));
        List<String> emails = userInterventionService.getUsersForIntervention(interventionId)
                .stream().map(UserResponse::getEmail).filter(Objects::nonNull).collect(Collectors.toList());
        repository.deleteById(interventionId);
        emailNotificationService.notifyInterventionDeleted(intervention, emails);
    }

    public List<UserResponse> getUsersByIntervention(Long interventionId) {
        return userInterventionService.getUsersForIntervention(interventionId);
    }

    @Transactional(readOnly = true)
    public List<InterventionResponse> getInterventionsByUserId(Long userId) {
        return userInterventionRepository.findByUserId(userId).stream()
                .map(ui -> {
                    try {
                        return findById(ui.getInterventionId());
                    } catch (Exception e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Interventions> getInterventionsByClientId(Long clientId) {
        return repository.findByClientId(clientId);
    }

    @Transactional(readOnly = true)
    public byte[] generateReportPdf(Long id) throws IOException, JRException {
        Interventions intervention = repository.findById(id)
                .orElseThrow(() -> new InterventionNotFoundException("Intervention introuvable : " + id));

        ClientDTO client = null;
        try {
            client = clientServiceClient.getClientById(intervention.getClientId());
        } catch (Exception e) {
            log.warn("Client service inaccessible pour clientId={}", intervention.getClientId());
        }
        String clientName = (client != null) ? client.getNom() : "Nom du client non disponible";

        List<UserResponse> intervenants = userInterventionService.getUsersForIntervention(id);
        String intervenantsString = intervenants.isEmpty()
                ? "Aucun intervenant"
                : intervenants.stream().map(i -> i.getPrenom() + " " + i.getNom()).collect(Collectors.joining(", "));

        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy");

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("Client", clientName);
        parameters.put("DateVisite", intervention.getDate() != null ? sdf.format(intervention.getDate()) : "");
        parameters.put("HeureDebut", intervention.getHeureDebutVisite());
        parameters.put("HeureFin", intervention.getHeureFinVisite());
        parameters.put("Intervenant", intervenantsString);
        parameters.put("Objectifs", formatWithDashes(intervention.getObjectif()));
        parameters.put("Actions", formatWithDashes(intervention.getActionsMiseEnPlace()));
        parameters.put("Statut", intervention.getStatut() != null ? intervention.getStatut().toString() : "");
        parameters.put("Type", intervention.getTypeIntervention() != null ? intervention.getTypeIntervention().toString() : "");
        parameters.put("Moyen", intervention.getMoyenIntervention() != null ? intervention.getMoyenIntervention().toString() : "");
        parameters.put("Categorie", intervention.getCategorieIntervention() != null ? intervention.getCategorieIntervention().toString() : "");
        parameters.put("Nature", intervention.getNatureIntervention() != null ? intervention.getNatureIntervention().toString() : "");
        parameters.put("AccesDev", intervention.isAccesDev() ? "Oui" : "Non");
        parameters.put("Facturation", intervention.isFacturation() ? "Oui" : "Non");
        parameters.put("ObservationFacturation", intervention.getObservationFacturation() != null ? intervention.getObservationFacturation() : "");

        List<Map<String, Object>> usersData = intervention.getUtilisateurs() != null
                ? intervention.getUtilisateurs().stream().map(ui -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("Utilisateur", ui.getNomUtilisateur());
                    m.put("Service", ui.getService());
                    m.put("Points", ui.getPointsADiscuter() != null ? String.join(", ", ui.getPointsADiscuter()) : "");
                    return m;
                }).collect(Collectors.toList())
                : new ArrayList<>();

        if (usersData.isEmpty()) {
            usersData.add(Collections.singletonMap("Utilisateur", "Aucun utilisateur assigné"));
        }

        ClassPathResource templateResource = new ClassPathResource("templates/pv.jrxml");
        if (!templateResource.exists()) {
            throw new IOException("Template JasperReports introuvable : templates/pv.jrxml");
        }

        JasperReport report = JasperCompileManager.compileReport(templateResource.getInputStream());
        JasperPrint print = JasperFillManager.fillReport(report, parameters, new JRBeanCollectionDataSource(usersData));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JasperExportManager.exportReportToPdfStream(print, out);
        return out.toByteArray();
    }

    private void mergeIntervention(Interventions intervention, InterventionRequest request) {
        if (request.clientId() != null) intervention.setClientId(request.clientId());
        if (request.date() != null) intervention.setDate(request.date());
        if (request.objectif() != null && !request.objectif().isEmpty()) intervention.setObjectif(request.objectif());
        if (request.heureDebutVisite() != null && !request.heureDebutVisite().isEmpty()) intervention.setHeureDebutVisite(request.heureDebutVisite());
        if (request.heureFinVisite() != null && !request.heureFinVisite().isEmpty()) intervention.setHeureFinVisite(request.heureFinVisite());
        if (request.actionsMiseEnPlace() != null && !request.actionsMiseEnPlace().isEmpty()) intervention.setActionsMiseEnPlace(request.actionsMiseEnPlace());
        if (request.statut() != null) intervention.setStatut(request.statut());
        if (request.typeIntervention() != null) intervention.setTypeIntervention(request.typeIntervention());
        if (request.moyenIntervention() != null) intervention.setMoyenIntervention(request.moyenIntervention());
        if (request.categorieIntervention() != null) intervention.setCategorieIntervention(request.categorieIntervention());
        if (request.natureIntervention() != null) intervention.setNatureIntervention(request.natureIntervention());
        intervention.setAccesDev(request.accesDev());
        intervention.setFacturation(request.facturation());
        if (request.observationFacturation() != null) intervention.setObservationFacturation(request.observationFacturation());
        if (request.utilisateurs() != null && !request.utilisateurs().isEmpty()) {
            List<UtilisateurIntervention> utilisateurs = request.utilisateurs().stream()
                    .map(req -> {
                        UtilisateurIntervention ui = new UtilisateurIntervention();
                        ui.setNomUtilisateur(req.nomUtilisateur());
                        ui.setService(req.service());
                        ui.setPointsADiscuter(req.pointsADiscuter());
                        return ui;
                    })
                    .collect(Collectors.toList());
            intervention.setUtilisateurs(utilisateurs);
        }
    }

    private String formatWithDashes(String input) {
        if (input == null || input.isBlank()) return "";
        return Arrays.stream(input.split("\n"))
                .map(line -> "- " + line.trim())
                .collect(Collectors.joining("\n"));
    }
}
