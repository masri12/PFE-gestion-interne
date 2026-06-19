package com.example.projectmanager.service;

import com.example.projectmanager.model.IntegrationState;
import com.example.projectmanager.repository.IntegrationStateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class IntegrationStateService {

    private static final String LAST_SPREADSHEET_ID_KEY = "last_google_spreadsheet_id";

    private final IntegrationStateRepository repository;

    public IntegrationStateService(IntegrationStateRepository repository) {
        this.repository = repository;
    }

    public void saveLastSpreadsheetId(String spreadsheetId) {
        if (spreadsheetId == null || spreadsheetId.isBlank()) {
            return;
        }

        IntegrationState state = new IntegrationState(LAST_SPREADSHEET_ID_KEY, spreadsheetId.trim());
        repository.save(state);
    }

    @Transactional(readOnly = true)
    public String getLastSpreadsheetId() {
        return repository.findById(LAST_SPREADSHEET_ID_KEY)
                .map(IntegrationState::getStateValue)
                .orElse(null);
    }
}