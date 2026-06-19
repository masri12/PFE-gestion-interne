package com.pfe.projet.Reunions;

import com.pfe.projet.exception.ReunionNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// NOUVEAU : logique JasperReports extraite du Controller vers ce Service
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final ReunionService reunionService;
    private final UserService userService;

    public byte[] generatePvPdf(Long reunionId) throws IOException, JRException {
        Reunion reunion = reunionService.getReunionById(reunionId)
                .orElseThrow(() -> new ReunionNotFoundException("Réunion introuvable avec l'ID : " + reunionId));

        List<UserResponse> users = userService.getUsersByIds(
                reunion.getUserIds() != null ? reunion.getUserIds() : List.of()
        );

        String participantsFormatted = users.stream()
                .map(u -> u.getNom() + " " + u.getPrenom())
                .collect(Collectors.joining(", "));

        List<String> userNames = users.stream()
                .map(u -> u.getNom() + " " + u.getPrenom())
                .collect(Collectors.toList());

        SimpleDateFormat fmt = new SimpleDateFormat("dd MMM yyyy");

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("titre", reunion.getTitre());
        parameters.put("description", reunion.getDescription());
        parameters.put("date", reunion.getDate() != null ? fmt.format(reunion.getDate()) : "");
        parameters.put("heure", reunion.getHeure());
        parameters.put("lieu", reunion.getLieu());
        parameters.put("pv", reunion.getPv());
        parameters.put("documents", reunion.getDocuments());
        parameters.put("userIds", userNames);
        parameters.put("participants", participantsFormatted);
        parameters.put("type", reunion.getType() != null ? reunion.getType().name() : "");
        parameters.put("clientId", reunion.getClientId() != null ? reunion.getClientId().toString() : "");
        parameters.put("dateFin", reunion.getDateFin() != null ? fmt.format(reunion.getDateFin()) : "");
        parameters.put("heureFin", reunion.getHeureFin());
        parameters.put("dureePrevue", reunion.getDureePrevue());
        parameters.put("dureeReelle", reunion.getDureeReelle());
        parameters.put("actionMiseEnPlace", booleanToOuiNon(reunion.getActionMiseEnPlace()));
        parameters.put("descriptionAction", reunion.getDescriptionAction() != null ? reunion.getDescriptionAction() : "");
        parameters.put("dateAction", reunion.getDateAction() != null ? fmt.format(reunion.getDateAction()) : "");
        parameters.put("responsableActionId", reunion.getResponsableActionId() != null ? reunion.getResponsableActionId().toString() : "");
        parameters.put("clotureAction", booleanToOuiNon(reunion.getClotureAction()));
        parameters.put("dateCloture", reunion.getDateCloture() != null ? fmt.format(reunion.getDateCloture()) : "");

        ClassPathResource templateResource = new ClassPathResource("templates/pv.jrxml");
        if (!templateResource.exists()) {
            throw new IOException("Template JasperReports introuvable : templates/pv.jrxml");
        }

        JasperReport report = JasperCompileManager.compileReport(templateResource.getInputStream());
        JRDataSource dataSource = new JREmptyDataSource();
        JasperPrint print = JasperFillManager.fillReport(report, parameters, dataSource);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        JasperExportManager.exportReportToPdfStream(print, out);
        return out.toByteArray();
    }

    private String booleanToOuiNon(Boolean value) {
        if (value == null) return "";
        return value ? "Oui" : "Non";
    }
}