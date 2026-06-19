package com.example.projectmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "integration_state")
public class IntegrationState {

    @Id
    @Column(length = 100)
    private String stateKey;

    @Column(length = 255)
    private String stateValue;

    public IntegrationState() {
    }

    public IntegrationState(String stateKey, String stateValue) {
        this.stateKey = stateKey;
        this.stateValue = stateValue;
    }

    public String getStateKey() {
        return stateKey;
    }

    public void setStateKey(String stateKey) {
        this.stateKey = stateKey;
    }

    public String getStateValue() {
        return stateValue;
    }

    public void setStateValue(String stateValue) {
        this.stateValue = stateValue;
    }
}