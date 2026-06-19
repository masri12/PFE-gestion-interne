package com.example.projectmanager.service;

import org.springframework.stereotype.Service;

@Service
public class IntegrationMemoryService {

    private String lastSpreadsheetId;

    public String getLastSpreadsheetId() {
        return lastSpreadsheetId;
    }

    public void setLastSpreadsheetId(String lastSpreadsheetId) {
        this.lastSpreadsheetId = lastSpreadsheetId;
    }
}