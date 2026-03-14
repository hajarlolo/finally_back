package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.ClientDTO;
import java.util.List;

public interface ClientService {
    List<ClientDTO> getAllClients();
    List<ClientDTO> getActiveClients();
    ClientDTO getClientById(Long id);
    ClientDTO createClient(ClientDTO clientDTO);
    ClientDTO updateClient(Long id, ClientDTO clientDTO);
    void deleteClient(Long id);
    byte[] exportClientsToPdf();
    byte[] exportClientsToExcel();
}
