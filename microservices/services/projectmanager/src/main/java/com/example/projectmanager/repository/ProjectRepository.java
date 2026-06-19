package com.example.projectmanager.repository;

import com.example.projectmanager.model.Project;
import com.example.projectmanager.model.ProjectStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    @Override
    @EntityGraph(attributePaths = {"taches"})
    Optional<Project> findById(Long id);

    @EntityGraph(attributePaths = {"taches"})
    @Query("""
        SELECT DISTINCT p
        FROM Project p
        LEFT JOIN FETCH p.taches
        ORDER BY p.id ASC
        """)
    List<Project> findAllWithTaches();

    @EntityGraph(attributePaths = {"taches"})
    @Query("""
        SELECT DISTINCT p
        FROM Project p
        LEFT JOIN FETCH p.taches
        WHERE LOWER(p.nom) LIKE LOWER(CONCAT('%', :nom, '%'))
        ORDER BY p.id ASC
        """)
    List<Project> findByNomContainingIgnoreCaseWithTaches(String nom);

    @EntityGraph(attributePaths = {"taches"})
    @Query("""
        SELECT DISTINCT p
        FROM Project p
        LEFT JOIN FETCH p.taches
        WHERE p.status = :status
        ORDER BY p.id ASC
        """)
    List<Project> findByStatusWithTaches(ProjectStatus status);
}