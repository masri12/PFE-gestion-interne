package com.pfe.projet.Routine;

import com.opencsv.CSVWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.List;

@Service
public class CsvExportService {

    @Autowired
    private RoutineService routineService;

    public byte[] exportRoutinesToCsv() throws IOException {
        List<RoutineResponse> routineResponses = routineService.findAllRoutines();

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(byteArrayOutputStream))){

            writer.writeNext(new String[]{"ID", "Nom", "Description", "Date Début", "Date Fin", "Client", "Projet", "Responsable ID", "Statut"});

            for (RoutineResponse r : routineResponses) {
                String[] row = {
                        r.id()        != null ? r.id().toString()              : "",
                        r.nom()       != null ? r.nom()                        : "",
                        r.description()!= null ? r.description()               : "",
                        r.dateDebut() != null ? r.dateDebut().toString()       : "",
                        r.dateFin()   != null ? r.dateFin().toString()         : "",
                        r.clientId()  != null ? r.clientId().toString()        : "",
                        r.projet()    != null ? r.projet()                     : "",
                        r.userId()    != null ? r.userId().toString()          : "",
                        r.statut()    != null ? r.statut().name()              : ""
                };
                writer.writeNext(row);
            }
        }

        return byteArrayOutputStream.toByteArray();
    }
}
