package com.example.projectmanager.dto;

import jakarta.validation.constraints.NotBlank;

public class TrelloCardRequest {

    private String listId;

    @NotBlank(message = "Le nom de la carte est obligatoire")
    private String name;

    private String description;

    public TrelloCardRequest() {
    }

    public String getListId() {
        return listId;
    }

    public void setListId(String listId) {
        this.listId = listId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}