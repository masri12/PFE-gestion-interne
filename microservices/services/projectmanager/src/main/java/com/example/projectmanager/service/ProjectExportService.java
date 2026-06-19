package com.example.projectmanager.service;

import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.Tache;
import com.itextpdf.text.Document;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProjectExportService {

    public byte[] exportToExcel(List<Project> projects) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Projects");

            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("ID");
            header.createCell(1).setCellValue("Nom");
            header.createCell(2).setCellValue("Designation");
            header.createCell(3).setCellValue("Status");
            header.createCell(4).setCellValue("Date debut projet");
            header.createCell(5).setCellValue("Date fin projet");
            header.createCell(6).setCellValue("Taches");

            int rowIdx = 1;
            for (Project project : projects) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(project.getId() != null ? project.getId() : 0);
                row.createCell(1).setCellValue(project.getNom() != null ? project.getNom() : "");
                row.createCell(2).setCellValue(project.getDesignation() != null ? project.getDesignation() : "");
                row.createCell(3).setCellValue(project.getStatus() != null ? project.getStatus().name() : "");
                row.createCell(4).setCellValue(project.getDateDebut() != null ? project.getDateDebut().toString() : "");
                row.createCell(5).setCellValue(project.getDateFin() != null ? project.getDateFin().toString() : "");
                row.createCell(6).setCellValue(formatTaches(project.getTaches()));
            }

            for (int i = 0; i < 7; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du fichier Excel", e);
        }
    }

    public byte[] exportToPdf(List<Project> projects) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);

            document.open();
            document.add(new Paragraph("Liste des projets"));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);

            table.addCell(new Phrase("ID"));
            table.addCell(new Phrase("Nom"));
            table.addCell(new Phrase("Designation"));
            table.addCell(new Phrase("Status"));
            table.addCell(new Phrase("Date debut"));
            table.addCell(new Phrase("Date fin"));
            table.addCell(new Phrase("Taches"));

            for (Project project : projects) {
                table.addCell(project.getId() != null ? String.valueOf(project.getId()) : "");
                table.addCell(project.getNom() != null ? project.getNom() : "");
                table.addCell(project.getDesignation() != null ? project.getDesignation() : "");
                table.addCell(project.getStatus() != null ? project.getStatus().name() : "");
                table.addCell(project.getDateDebut() != null ? project.getDateDebut().toString() : "");
                table.addCell(project.getDateFin() != null ? project.getDateFin().toString() : "");
                table.addCell(formatTaches(project.getTaches()));
            }

            document.add(table);
            document.close();

            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du fichier PDF", e);
        }
    }

    private String formatTaches(List<Tache> taches) {
        if (taches == null || taches.isEmpty()) {
            return "";
        }

        return taches.stream()
                .map(t -> t.getNom() + " [" + t.getDateDebut() + " -> " + t.getDateFin() + "] par " + t.getAjoutePar())
                .collect(Collectors.joining(" ; "));
    }
}