package com.pfe.projet.Reunions;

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
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.notification.email.from:noreply@reunion.local}")
    private String emailFrom;

    @Value("${app.notification.email.enabled:true}")
    private boolean emailEnabled;

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd/MM/yyyy");

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void notifyReunionCreated(Reunion reunion, List<String> participantEmails) {
        log.info("[Mail] Réunion créée → id={}", reunion.getId());
        sendToList(participantEmails,
            "📅 Nouvelle réunion planifiée : " + reunion.getTitre(),
            buildEmail("Nouvelle réunion planifiée", "#27ae60",
                "Une nouvelle réunion a été planifiée.", reunion)
        );
    }

    @Async
    public void notifyReunionUpdated(Reunion reunion, List<String> participantEmails) {
        log.info("[Mail] Réunion mise à jour → id={}", reunion.getId());
        sendToList(participantEmails,
            "✏️ Réunion mise à jour : " + reunion.getTitre(),
            buildEmail("Réunion mise à jour", "#2980b9",
                "Une réunion a été modifiée.", reunion)
        );
    }

    @Async
    public void notifyReunionDeleted(Reunion reunion, List<String> participantEmails) {
        log.info("[Mail] Réunion supprimée → id={}", reunion.getId());
        sendToList(participantEmails,
            "🗑️ Réunion annulée : " + reunion.getTitre(),
            buildEmail("Réunion supprimée", "#e74c3c",
                "Une réunion a été supprimée du planning.", reunion)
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

    private String buildEmail(String titre, String couleur, String intro, Reunion r) {
        String date    = r.getDate() != null ? DATE_FMT.format(r.getDate()) : "—";
        String dateFin = r.getDateFin() != null ? DATE_FMT.format(r.getDateFin()) : "—";
        String heure   = r.getHeure() != null ? r.getHeure() : "—";
        String lieu    = r.getLieu() != null ? r.getLieu() : "—";
        String type    = r.getType() != null ? r.getType().name() : "—";
        String desc    = r.getDescription() != null ? r.getDescription() : "—";
        int nbPart     = r.getUserIds() != null ? r.getUserIds().size() : 0;

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
             + "<body style='font-family:Arial,sans-serif;background:#f4f6f8;margin:0;padding:20px'>"
             + "<div style='max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.1)'>"
             + "<div style='background:" + couleur + ";padding:24px 32px'>"
             + "<h1 style='color:#fff;margin:0;font-size:22px'>" + titre + "</h1>"
             + "<p style='color:rgba(255,255,255,.85);margin:6px 0 0'>" + intro + "</p>"
             + "</div>"
             + "<div style='padding:32px'>"
             + "<table style='width:100%;border-collapse:collapse'>"
             + row("Titre",         r.getTitre() != null ? r.getTitre() : "—")
             + row("Type",          type)
             + row("Date",          date)
             + row("Heure",         heure)
             + row("Lieu",          lieu)
             + row("Date de fin",   dateFin)
             + row("Participants",  nbPart + " personne(s)")
             + row("Description",   desc)
             + "</table>"
             + "<hr style='border:none;border-top:1px solid #eee;margin:24px 0'>"
             + "<p style='color:#7f8c8d;font-size:13px;margin:0'>📬 Notification automatique envoyée à toute l'équipe — Gestion des Réunions</p>"
             + "</div></div></body></html>";
    }

    private String row(String label, String value) {
        return "<tr>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;color:#555;font-size:14px;width:40%'>" + label + "</td>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;font-weight:bold;font-size:14px'>" + value + "</td>"
             + "</tr>";
    }
}