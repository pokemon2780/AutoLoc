package tn.esprit.autoloc.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.domain.Maintenance;
import tn.esprit.autoloc.domain.Agence;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.domain.StatutVehicule;
import tn.esprit.autoloc.repository.IAgenceRepository;
import tn.esprit.autoloc.repository.IEquipementRepository;
import tn.esprit.autoloc.repository.IMaintenanceRepository;
import tn.esprit.autoloc.dto.VehiculeDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.VehiculeMapper;
import tn.esprit.autoloc.repository.IVehiculeRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VehiculeServiceTest {

    private IVehiculeRepository repository;
    private IAgenceRepository agenceRepository;
    private VehiculeServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(IVehiculeRepository.class);
        agenceRepository = mock(IAgenceRepository.class);
        service = new VehiculeServiceImpl(repository, agenceRepository, new VehiculeMapper(),
                mock(IEquipementRepository.class), mock(IMaintenanceRepository.class));
    }

    private VehiculeDTO validDTO() {
        VehiculeDTO dto = new VehiculeDTO();
        dto.setImmatriculation("123TUN4567");
        dto.setMarque("Peugeot");
        dto.setModele("208");
        dto.setCategorie(CategorieVehicule.CITADINE);
        dto.setTarifJournalier(BigDecimal.TEN);
        dto.setStatut(StatutVehicule.DISPONIBLE);
        return dto;
    }

    @Test
    void createReturnsTheSavedDTO() {
        when(repository.save(any(Vehicule.class))).thenAnswer(invocation -> {
            Vehicule saved = invocation.getArgument(0);
            saved.setIdVehicule(1L);
            return saved;
        });

        VehiculeDTO result = service.create(validDTO());

        assertEquals(1L, result.getIdVehicule());
        assertEquals(validDTO().getMarque(), result.getMarque());
    }

    @Test
    void createRejectsAnExistingIdentifier() {
        VehiculeDTO input = validDTO();
        input.setIdVehicule(1L);
        assertThrows(IllegalArgumentException.class, () -> service.create(input));
        verifyNoInteractions(repository);
    }

    @Test
    void readReturnsDTOs() {
        Vehicule entity = new Vehicule();
        entity.setIdVehicule(1L);
        when(repository.findAll()).thenReturn(List.of(entity));
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        assertEquals(1, service.findAll().size());
        assertEquals(1L, service.findAll().get(0).getIdVehicule());
        assertEquals(1L, service.findById(1L).getIdVehicule());
    }

    @Test
    void updatePreservesIdentifierAndAssociations() {
        Vehicule existing = new Vehicule();
        existing.setIdVehicule(1L);
        List<Maintenance> links = new ArrayList<>();
        links.add(new Maintenance());
        existing.setMaintenances(links);
        Agence agence = new Agence();
        agence.setIdAgence(7L);
        existing.setAgence(agence);
        VehiculeDTO input = validDTO();
        input.setIdVehicule(99L);
        input.setMarque("Valeur modifiée");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        VehiculeDTO result = service.update(1L, input);

        assertEquals(1L, result.getIdVehicule());
        assertEquals("Valeur modifiée", result.getMarque());
        assertSame(links, existing.getMaintenances());
        assertEquals(1, existing.getMaintenances().size());
        assertEquals(7L, result.getIdAgence());
        assertSame(agence, existing.getAgence());
    }

    @Test
    void missingEntityCannotBeReadUpdatedOrDeleted() {
        when(repository.findById(404L)).thenReturn(Optional.empty());
        when(repository.existsById(404L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.findById(404L));
        assertThrows(ResourceNotFoundException.class, () -> service.update(404L, validDTO()));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteById(404L));
        verify(repository, never()).save(any(Vehicule.class));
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
        VehiculeDTO input = validDTO();
        input.setTarifJournalier(BigDecimal.valueOf(-1));
        assertThrows(IllegalArgumentException.class, () -> service.create(input));
        verifyNoInteractions(repository);
    }

    @Test
    void createResolvesAgency() {
        Agence agence = new Agence();
        agence.setIdAgence(7L);
        VehiculeDTO input = validDTO();
        input.setIdAgence(7L);
        when(agenceRepository.findById(7L)).thenReturn(Optional.of(agence));
        when(repository.save(any(Vehicule.class))).thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals(7L, service.create(input).getIdAgence());
    }

    @Test
    void createRejectsUnknownAgency() {
        VehiculeDTO input = validDTO();
        input.setIdAgence(404L);
        when(agenceRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(input));
        verifyNoInteractions(repository);
    }
}
