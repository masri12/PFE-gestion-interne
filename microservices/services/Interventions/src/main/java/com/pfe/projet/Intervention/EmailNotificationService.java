package com.pfe.projet.Intervention;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.List;

@Service
@Slf4j
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.notification.email.from:noreply@interventions.local}")
    private String emailFrom;

    @Value("${app.notification.email.enabled:true}")
    private boolean emailEnabled;

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd/MM/yyyy");

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void notifyInterventionCreated(Interventions intervention, List<String> emails) {
        log.info("[Mail] Intervention créée → id={}", intervention.getId());
        sendToList(emails,
            "🔧 Nouvelle intervention créée",
            buildEmail("Nouvelle intervention créée", "#27ae60",
                "Une nouvelle intervention a été enregistrée.", intervention)
        );
    }

    @Async
    public void notifyInterventionUpdated(Interventions intervention, List<String> emails) {
        log.info("[Mail] Intervention mise à jour → id={}", intervention.getId());
        sendToList(emails,
            "✏️ Intervention mise à jour",
            buildEmail("Intervention mise à jour", "#2980b9",
                "Une intervention a été modifiée.", intervention)
        );
    }

    @Async
    public void notifyInterventionDeleted(Interventions intervention, List<String> emails) {
        log.info("[Mail] Intervention supprimée → id={}", intervention.getId());
        sendToList(emails,
            "🗑️ Intervention supprimée",
            buildEmail("Intervention supprimée", "#e74c3c",
                "Une intervention a été supprimée du système.", intervention)
        );
    }

    // ── Envoi à une liste explicite ────────────────────────────────────────────

    private void sendToList(List<String> emails, String subject, String htmlBody) {
        if (!emailEnabled || emails == null || emails.isEmpty()) return;
        emails.forEach(to -> sendHtml(to, subject, htmlBody));
    }

    private void sendHtml(String to, String subject, String htmlBody) {
        try {
            MimeMessage msg = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(msg, true, "UTF-8");
            helper.setFrom(emailFrom);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(msg);
            log.info("[Mail] ✉ Envoyé à {} — {}", to, subject);
        } catch (MessagingException e) {
            log.error("[Mail] ✗ Échec envoi à {} : {}", to, e.getMessage());
        }
    }

    // ── Template HTML ─────────────────────────────────────────────────────────

    private String buildEmail(String titre, String couleur, String intro, Interventions i) {
        String date   = i.getDate() != null ? DATE_FMT.format(i.getDate()) : "—";
        String statut = i.getStatut() != null ? i.getStatut().name() : "—";
        String type   = i.getTypeIntervention() != null ? i.getTypeIntervention().name() : "—";
        String nature = i.getNatureIntervention() != null ? i.getNatureIntervention().name() : "—";
        String debut  = i.getHeureDebutVisite() != null ? i.getHeureDebutVisite() : "—";
        String fin    = i.getHeureFinVisite() != null ? i.getHeureFinVisite() : "—";
        String obj    = i.getObjectif() != null ? i.getObjectif() : "—";

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
             + "<body style='font-family:Arial,sans-serif;background:#f4f6f8;margin:0;padding:20px'>"
             + "<div style='max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.1)'>"
             + "<div style='background:" + couleur + ";padding:24px 32px'>"
             + "<h1 style='color:#fff;margin:0;font-size:22px'>" + titre + "</h1>"
             + "<p style='color:rgba(255,255,255,.85);margin:6px 0 0'>" + intro + "</p>"
             + "</div>"
             + "<div style='padding:32px'>"
             + "<table style='width:100%;border-collapse:collapse'>"
             + row("ID", String.valueOf(i.getId()))
             + row("Date", date)
             + row("Statut", statut)
             + row("Type", type)
             + row("Nature", nature)
             + row("Heure début", debut)
             + row("Heure fin", fin)
             + row("Objectif", obj)
             + row("Facturation", i.isFacturation() ? "Oui" : "Non")
             + "</table>"
             + "<hr style='border:none;border-top:1px solid #eee;margin:24px 0'>"
             + "<p style='color:#7f8c8d;font-size:13px;margin:0'>📬 Notification automatique — Gestion des Interventions</p>"
             + "</div></div></body></html>";
    }

    private String row(String label, String value) {
        return "<tr>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;color:#555;font-size:14px;width:40%'>" + label + "</td>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;font-weight:bold;font-size:14px'>" + value + "</td>"
             + "</tr>";
    }
}