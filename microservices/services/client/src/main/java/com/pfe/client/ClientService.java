package com.pfe.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

// CORRECTION : @RequiredArgsConstructor + final field → injection via constructeur (fini @Autowired sur champ)
@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;

    public Long createClient(Client client) {
        if (clientRepository.existsByMail(client.getMail())) {
            throw new RuntimeException("Un client avec cet email existe déjà: " + client.getMail());
        }
        return clientRepository.save(client).getId();
    }

    public void updateClient(Client client) {
        if (!clientRepository.existsById(client.getId())) {
            throw new RuntimeException("Client non trouvé avec ID: " + client.getId());
        }
        if (clientRepository.existsByMailAndIdNot(client.getMail(), client.getId())) {
            throw new RuntimeException("Un client avec cet email existe déjà: " + client.getMail());
        }
        clientRepository.save(client);
    }

    public List<Client> findAllClients() {
        return clientRepository.findAll();
    }

    public Client findClientById(Long id) {
        return clientRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Client non trouvé avec ID: " + id));
    }

    public void deleteClient(Long id) {
        if (!clientRepository.existsById(id)) {
            throw new RuntimeException("Client non trouvé avec ID: " + id);
        }
        clientRepository.deleteById(id);
    }
}
