package tn.esprit.autoloc.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.ModePaiement;
import tn.esprit.autoloc.domain.Paiement;
import tn.esprit.autoloc.dto.ContratDTO;
import tn.esprit.autoloc.dto.PaiementDTO;
import tn.esprit.autoloc.mapper.ContratMapper;
import tn.esprit.autoloc.mapper.PaiementMapper;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContratServiceTest {

    private IContratRepository repository;
    private ContratServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(IContratRepository.class);
        PaiementMapper paiementMapper = new PaiementMapper();
        service = new ContratServiceImpl(repository, mock(IReservationRepository.class),
                new ContratMapper(paiementMapper), paiementMapper);
    }

    private PaiementDTO paiementDTO() {
        PaiementDTO dto = new PaiementDTO();
        dto.setMontant(BigDecimal.TEN);
        dto.setDatePaiement(LocalDate.of(2026, 11, 2));
        dto.setModePaiement(ModePaiement.CARTE);
        return dto;
    }

    @Test
    void createMaintainsBothSidesAndReturnsPaymentIdentifiers() {
        ContratDTO input = new ContratDTO();
        input.setMontantTotal(BigDecimal.TEN);
        input.setPaiements(List.of(paiementDTO()));
        when(repository.saveAndFlush(any(Contrat.class))).thenAnswer(invocation -> {
            Contrat entity = invocation.getArgument(0);
            entity.setIdContrat(1L);
            Paiement paiement = entity.getPaiements().get(0);
            assertSame(entity, paiement.getContrat());
            paiement.setIdPaiement(2L);
            return entity;
        });

        ContratDTO output = service.create(input);

        assertEquals(1L, output.getIdContrat());
        assertEquals(1, output.getPaiements().size());
        assertEquals(2L, output.getPaiements().get(0).getIdPaiement());
        assertEquals(1L, output.getPaiements().get(0).getIdContrat());
    }

    @Test
    void updateDoesNotReplacePayments() {
        Contrat entity = new Contrat();
        entity.setIdContrat(1L);
        Paiement paiement = new Paiement();
        paiement.setIdPaiement(2L);
        entity.ajouterPaiement(paiement);
        when(repository.findById(1L)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);
        ContratDTO dto = new ContratDTO();
        dto.setMontantTotal(BigDecimal.valueOf(20));

        ContratDTO output = service.update(1L, dto);

        assertEquals(BigDecimal.valueOf(20), output.getMontantTotal());
        assertEquals(1, output.getPaiements().size());
        assertSame(paiement, entity.getPaiements().get(0));
        assertSame(entity, paiement.getContrat());
    }

    @Test
    void createRejectsPaymentWithExistingIdentifier() {
        PaiementDTO paiement = paiementDTO();
        paiement.setIdPaiement(2L);
        ContratDTO dto = new ContratDTO();
        dto.setPaiements(List.of(paiement));
        assertThrows(IllegalArgumentException.class, () -> service.create(dto));
        verifyNoInteractions(repository);
    }
}
