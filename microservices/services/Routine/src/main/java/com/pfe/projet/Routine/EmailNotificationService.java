package com.pfe.projet.Routine;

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

    @Value("${app.notification.email.from:noreply@routine.local}")
    private String emailFrom;

    @Value("${app.notification.email.enabled:true}")
    private boolean emailEnabled;

    private static final SimpleDateFormat DATE_FMT = new SimpleDateFormat("dd/MM/yyyy");

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void notifyRoutineCreated(Routine routine, List<String> emails) {
        log.info("[Mail] Routine créée → id={}", routine.getId());
        sendToList(emails,
            "🔄 Nouvelle routine créée : " + routine.getNom(),
            buildEmail("Nouvelle routine créée", "#27ae60",
                "Une nouvelle routine a été ajoutée au système.", routine)
        );
    }

    @Async
    public void notifyRoutineUpdated(Routine routine, List<String> emails) {
        log.info("[Mail] Routine mise à jour → id={}", routine.getId());
        sendToList(emails,
            "✏️ Routine mise à jour : " + routine.getNom(),
            buildEmail("Routine mise à jour", "#2980b9",
                "Une routine a été modifiée.", routine)
        );
    }

    @Async
    public void notifyRoutineDeleted(Routine routine, List<String> emails) {
        log.info("[Mail] Routine supprimée → id={}", routine.getId());
        sendToList(emails,
            "🗑️ Routine supprimée : " + routine.getNom(),
            buildEmail("Routine supprimée", "#e74c3c",
                "Une routine a été supprimée du système.", routine)
        );
    }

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

    private String buildEmail(String titre, String couleur, String intro, Routine r) {
        String dateDebut = r.getDateDebut() != null ? DATE_FMT.format(r.getDateDebut()) : "—";
        String dateFin   = r.getDateFin()   != null ? DATE_FMT.format(r.getDateFin())   : "—";
        String statut    = r.getStatut()    != null ? r.getStatut().name()              : "—";
        String projet    = r.getProjet()    != null ? r.getProjet()                     : "—";
        String desc      = r.getDescription() != null ? r.getDescription()              : "—";

        return "<!DOCTYPE html><html><head><meta charset='UTF-8'></head>"
             + "<body style='font-family:Arial,sans-serif;background:#f4f6f8;margin:0;padding:20px'>"
             + "<div style='max-width:600px;margin:auto;background:#fff;border-radius:8px;overflow:hidden;box-shadow:0 2px 8px rgba(0,0,0,.1)'>"
             + "<div style='background:" + couleur + ";padding:24px 32px'>"
             + "<h1 style='color:#fff;margin:0;font-size:22px'>" + titre + "</h1>"
             + "<p style='color:rgba(255,255,255,.85);margin:6px 0 0'>" + intro + "</p>"
             + "</div>"
             + "<div style='padding:32px'>"
             + "<table style='width:100%;border-collapse:collapse'>"
             + row("Nom",          r.getNom() != null ? r.getNom() : "—")
             + row("Description",  desc)
             + row("Statut",       statut)
             + row("Projet",       projet)
             + row("Date début",   dateDebut)
             + row("Date fin",     dateFin)
             + "</table>"
             + "<hr style='border:none;border-top:1px solid #eee;margin:24px 0'>"
             + "<p style='color:#7f8c8d;font-size:13px;margin:0'>📬 Notification automatique — Gestion des Routines</p>"
             + "</div></div></body></html>";
    }

    private String row(String label, String value) {
        return "<tr>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;color:#555;font-size:14px;width:40%'>" + label + "</td>"
             + "<td style='padding:10px 12px;border-bottom:1px solid #f0f0f0;font-weight:bold;font-size:14px'>" + value + "</td>"
             + "</tr>";
    }
}