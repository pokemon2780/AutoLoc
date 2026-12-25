package tn.esprit.autoloc.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.dto.ClientDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.ClientMapper;
import tn.esprit.autoloc.repository.IClientRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClientServiceTest {

    private IClientRepository repository;
    private ClientServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(IClientRepository.class);
        service = new ClientServiceImpl(repository, new ClientMapper());
    }

    private ClientDTO validDTO() {
        ClientDTO dto = new ClientDTO();
        dto.setNom("Ben Salah");
        dto.setPrenom("Ahmed");
        dto.setEmail("ahmed@example.com");
        return dto;
    }

    @Test
    void createReturnsTheSavedDTO() {
        when(repository.save(any(Client.class))).thenAnswer(invocation -> {
            Client saved = invocation.getArgument(0);
            saved.setIdClient(1L);
            return saved;
        });

        ClientDTO result = service.create(validDTO());

        assertEquals(1L, result.getIdClient());
        assertEquals(validDTO().getNom(), result.getNom());
    }

    @Test
    void createRejectsAnExistingIdentifier() {
        ClientDTO input = validDTO();
        input.setIdClient(1L);
        assertThrows(IllegalArgumentException.class, () -> service.create(input));
        verifyNoInteractions(repository);
    }

    @Test
    void readReturnsDTOs() {
        Client entity = new Client();
        entity.setIdClient(1L);
        when(repository.findAll()).thenReturn(List.of(entity));
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        assertEquals(1, service.findAll().size());
        assertEquals(1L, service.findAll().get(0).getIdClient());
        assertEquals(1L, service.findById(1L).getIdClient());
    }

    @Test
    void updatePreservesIdentifierAndAssociations() {
        Client existing = new Client();
        existing.setIdClient(1L);
        List<Reservation> links = new ArrayList<>();
        links.add(new Reservation());
        existing.setReservations(links);
        ClientDTO input = validDTO();
        input.setIdClient(99L);
        input.setNom("Valeur modifiée");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        ClientDTO result = service.update(1L, input);

        assertEquals(1L, result.getIdClient());
        assertEquals("Valeur modifiée", result.getNom());
        assertSame(links, existing.getReservations());
        assertEquals(1, existing.getReservations().size());
    }

    @Test
    void missingEntityCannotBeReadUpdatedOrDeleted() {
        when(repository.findById(404L)).thenReturn(Optional.empty());
        when(repository.existsById(404L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.findById(404L));
        assertThrows(ResourceNotFoundException.class, () -> service.update(404L, validDTO()));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteById(404L));
        verify(repository, never()).save(any(Client.class));
        verify(repository, never()).deleteById(anyLong());
    }

    @Test
    void deleteRemovesTheExistingEntity() {
        when(repository.existsById(1L)).thenReturn(true);
        service.deleteById(1L);
        verify(repository).existsById(1L);
        verify(repository).deleteById(1L);
    }

    @Test
    void createRejectsInvalidData() {
        ClientDTO input = validDTO();
        input.setEmail("");
        assertThrows(IllegalArgumentException.class, () -> service.create(input));
        verifyNoInteractions(repository);
    }
}
