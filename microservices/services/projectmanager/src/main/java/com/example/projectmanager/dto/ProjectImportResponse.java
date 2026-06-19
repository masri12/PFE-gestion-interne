package com.example.projectmanager.dto;

public class ProjectImportResponse {

    private int importedCount;
    private String message;
    private String spreadsheetId;

    public ProjectImportResponse() {
    }

    public ProjectImportResponse(int importedCount, String message) {
        this.importedCount = importedCount;
        this.message = message;
    }

    public ProjectImportResponse(int importedCount, String message, String spreadsheetId) {
        this.importedCount = importedCount;
        this.message = message;
        this.spreadsheetId = spreadsheetId;
    }

    public int getImportedCount() {
        return importedCount;
    }

    public void setImportedCount(int importedCount) {
        this.importedCount = importedCount;
    }

    public String getMessage() {
        return message;
    }

    public String getSpreadsheetId() {
        return spreadsheetId;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setSpreadsheetId(String spreadsheetId) {
        this.spreadsheetId = spreadsheetId;
    }
}