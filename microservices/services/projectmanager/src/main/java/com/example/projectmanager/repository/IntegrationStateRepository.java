package com.example.projectmanager.repository;

import com.example.projectmanager.model.IntegrationState;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationStateRepository extends JpaRepository<IntegrationState, String> {
}