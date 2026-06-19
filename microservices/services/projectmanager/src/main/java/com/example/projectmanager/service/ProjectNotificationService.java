package com.example.projectmanager.service;

import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.Tache;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Service
@Slf4j
public class ProjectNotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.notification.email.from:noreply@projectmanager.local}")
    private String emailFrom;

    @Value("${app.notification.email.enabled:true}")
    private boolean emailEnabled;

    // Liste de destinataires séparés par des virgules dans application.properties
    @Value("${app.notification.email.recipients:}")
    private String recipientsRaw;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ProjectNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // ── Événements projet ────────────────────────────────────────────────────────

    @Async
    public void notifyProjectCreated(Project project) {
        log("créé", project);
        sendToTeam(
            "✅ Nouveau projet créé : " + project.getNom(),
            buildProjectEmail("Nouveau projet créé", "#27ae60", project,
                "Un nouveau projet a été créé dans le système de gestion.")
        );
    }

    @Async
    public void notifyProjectUpdated(Project project) {
        log("mis à jour", project);
        sendToTeam(
            "✏️ Projet mis à jour : " + project.getNom(),
            buildProjectEmail("Projet mis à jour", "#2980b9", project,
                "Un projet a été modifié dans le système de gestion.")
        );
    }

    @Async
    public void notifyProjectDeleted(Project project) {
        log("supprimé", project);
        sendToTeam(
            "🗑️ Projet supprimé : " + project.getNom(),
            buildProjectEmail("Projet supprimé", "#e74c3c", project,
                "Un projet a été supprimé du système de gestion.")
        );
    }

    @Async
    public void notifyTacheAdded(Project project, Tache tache) {
        log("tâche ajoutée au projet", project);
        sendToTeam(
            "📋 Nouvelle tâche : " + tache.getNom() + " [" + project.getNom() + "]",
            buildTacheEmail("Nouvelle tâche ajoutée", "#8e44ad", project, tache,
                "Une nouvelle tâche a été ajoutée au projet.")
        );
    }

    @Async
    public void notifyTacheUpdated(Tache tache) {
        log.info("[Mail] Tâche mise à jour → id={}", tache.getId());
        sendToTeam(
            "✏️ Tâche mise à jour : " + tache.getNom(),
            buildTacheEmail("Tâche mise à jour", "#2980b9", null, tache,
                "Une tâche a été modifiée.")
        );
    }

    @Async
    public void notifyTacheDeleted(Tache tache) {
        log.info("[Mail] Tâche supprimée → id={}", tache.getId());
        sendToTeam(
            "🗑️ Tâche supprimée : " + tache.getNom(),
            buildTacheEmail("Tâche supprimée", "#e74c3c", null, tache,
                "Une tâche a été supprimée.")
        );
    }

    @Async
    public void notifyTacheTerminee(Tache tache) {
        log.info("[Mail] Tâche terminée → id={}", tache.getId());
        sendToTeam(
            "✅ Tâche terminée : " + tache.getNom(),
            buildTacheEmail("Tâche marquée comme terminée", "#27ae60", null, tache,
                "Une tâche a été marquée comme terminée.")
        );
    }

    // ── Envoi à toute l'équipe ───────────────────────────────────────────────────

    private void sendToTeam(String subject, String htmlBody) {
        if (!emailEnabled) return;

        List<String> recipients = getRecipients();
        if (recipients.isEmpty()) {
            System.out.println("[Mail] Aucun destinataire configuré dans app.notification.email.recipients");
            return;
        }

        for (String recipient : recipients) {
            sendHtml(recipient.trim(), subject, htmlBody);
        }
    }

    private List<String> getRecipients() {
        if (recipientsRaw == null || recipientsRaw.isBlank()) return List.of();
        return Arrays.stream(recipientsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    private void sendHtml(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(emailFrom);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.info("[Mail] ✉ Envoyé à {} — {}", to, subject);
        } catch (MessagingException e) {
            log.error("[Mail] ✗ Échec envoi à {} : {}", to, e.getMessage());
        }
    }

    // ── Templates HTML ───────────────────────────────────────────────────────────

    private String buildProjectEmail(String titre, String couleur, Project project, String intro) {
        String dateDebut   = project.getDateDebut()   != null ? project.getDateDebut().format(DATE_FMT) : "—";
        String dateFin     = project.getDateFin()     != null ? project.getDateFin().format(DATE_FMT)   : "—";
        String budget      = project.getBudget()      != null ? project.getBudget() + " €"              : "—";
        String responsable = project.getResponsable() != null ? project.getResponsable()                : "—";
        int    nbTaches    = project.getTaches()      != null ? project.getTaches().size()              : 0;

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
             + "<body style='font-family:Arial,sans-serif;background:#f4f6f8;margin:0;padding:20px'>"
             + "<div style='max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.1)'>"
             + "<div style='background:" + couleur + ";padding:24px 32px'>"
             + "<h1 style='color:#fff;margin:0;font-size:22px'>" + titre + "</h1>"
             + "<p style='color:rgba(255,255,255,.85);margin:6px 0 0'>" + intro + "</p>"
             + "</div>"
             + "<div style='padding:32px'>"
             + "<table style='width:100%;border-collapse:collapse'>"
             + row("Nom du projet",    project.getNom())
             + row("Statut",          project.getStatus() != null ? project.getStatus().name() : "—")
             + row("Responsable",     responsable)
             + row("Date de début",   dateDebut)
             + row("Date de fin",     dateFin)
             + row("Budget",          budget)
             + row("Nombre de tâches", String.valueOf(nbTaches))
             + "</table>"
             + teamFooter()
             + "</div></div></body></html>";
    }

    private String buildTacheEmail(String titre, String couleur, Project project, Tache tache, String intro) {
        String dateDebut  = tache.getDateDebut() != null ? tache.getDateDebut().format(DATE_FMT) : "—";
        String dateFin    = tache.getDateFin()   != null ? tache.getDateFin().format(DATE_FMT)   : "—";
        String priorite   = tache.getPriorite()  != null ? tache.getPriorite().name()            : "—";
        String statut     = tache.getStatut()    != null ? tache.getStatut().name()              : "—";
        String projetNom  = project != null ? project.getNom() : "—";

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
             + "<body style='font-family:Arial,sans-serif;background:#f4f6f8;margin:0;padding:20px'>"
             + "<div style='max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.1)'>"
             + "<div style='background:" + couleur + ";padding:24px 32px'>"
             + "<h1 style='color:#fff;margin:0;font-size:22px'>" + titre + "</h1>"
             + "<p style='color:rgba(255,255,255,.85);margin:6px 0 0'>" + intro + "</p>"
             + "</div>"
             + "<div style='padding:32px'>"
             + "<table style='width:100%;border-collapse:collapse'>"
             + row("Tâche",        tache.getNom())
             + row("Projet",       projetNom)
             + row("Description",  tache.getDescription() != null ? tache.getDescription() : "—")
             + row("Statut",       statut)
             + row("Priorité",     priorite)
             + row("Date de début", dateDebut)
             + row("Date de fin",  dateFin)
             + row("Ajouté par",   tache.getAjoutePar() != null ? tache.getAjoutePar() : "—")
             + "</table>"
             + teamFooter()
             + "</div></div></body></html>";
    }

    private String row(String label, String value) {
        return "<tr>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;color:#555;font-size:14px;width:40%'>" + label + "</td>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;font-weight:bold;font-size:14px'>" + value + "</td>"
             + "</tr>";
    }

    private String teamFooter() {
        return "<hr style='border:none;border-top:1px solid #eee;margin:24px 0'>"
             + "<p style='color:#7f8c8d;font-size:13px;margin:0'>"
             + "📬 Notification automatique envoyée à toute l'équipe — Gestion de Projets"
             + "</p>";
    }

    private void log(String action, Project project) {
        log.info("[Notification] Projet {} → id={}, nom={}", action, project.getId(), project.getNom());
    }
}