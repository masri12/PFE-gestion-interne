package com.pfe.projet.User;

import com.opencsv.CSVWriter;
import com.pfe.projet.keycloak.KeycloakUserDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.List;

@Service
public class CsvExportService {

    @Autowired
    private UserService userService;

    public byte[] exportUsersToCsv() throws IOException {
        List<KeycloakUserDto> users = userService.findAllUsersFromKeycloak();

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (CSVWriter writer = new CSVWriter(
                new OutputStreamWriter(byteArrayOutputStream))) {
            writer.writeNext(new String[]{"ID", "Nom", "Prénom", "Email", "Role"});
            for (KeycloakUserDto user : users) {
                String[] row = {
                        user.keycloakId(),
                        user.nom(),
                        user.prenom(),
                        user.email(),
                        user.role() != null ? user.role() : ""
                };
                writer.writeNext(row);
            }
        }

        return byteArrayOutputStream.toByteArray();
    }
}
