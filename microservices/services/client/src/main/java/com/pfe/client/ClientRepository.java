package com.pfe.client;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {
    boolean existsByMail(String mail);
    boolean existsByMailAndIdNot(String mail, Long id);
}
