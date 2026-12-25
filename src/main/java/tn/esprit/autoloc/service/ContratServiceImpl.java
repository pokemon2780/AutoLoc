package tn.esprit.autoloc.service;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.dto.ContratEcheanceDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.dto.ContratDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.exception.AssociationConflictException;
import tn.esprit.autoloc.mapper.ContratMapper;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.domain.Paiement;
import tn.esprit.autoloc.dto.PaiementDTO;
import tn.esprit.autoloc.mapper.PaiementMapper;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ContratServiceImpl implements IContratService {

    private final IContratRepository repository;
    private final IReservationRepository reservationRepository;
    private final ContratMapper mapper;
    private final PaiementMapper paiementMapper;

    @Override
    public List<ContratDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDTO).toList();
    }

    @Override
    public ContratDTO findById(Long id) {
        return mapper.toDTO(findEntityById(id));
    }

    private Contrat findEntityById(Long id) {
        Objects.requireNonNull(id, "L'identifiant est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Contrat", id));
    }

    @Override
    @Transactional
    public ContratDTO create(ContratDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        if (dto.getIdContrat() != null) {
            throw new IllegalArgumentException("Une création ne doit pas avoir d'identifiant");
        }
        validate(dto);
        Contrat entity = mapper.toEntity(dto);
        applyAssociations(dto, entity);
        if (dto.getPaiements() == null) {
            throw new IllegalArgumentException("La liste des paiements est obligatoire");
        }
        for (PaiementDTO paiement : dto.getPaiements()) {
            entity.ajouterPaiement(newPaiement(paiement));
        }
        return mapper.toDTO(repository.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public ContratDTO update(Long id, ContratDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        Contrat entity = findEntityById(id);
        validate(dto);
        mapper.updateEntity(dto, entity);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Contrat entity = findEntityById(id);
        if (entity.getReservation() != null) {
            entity.getReservation().setContrat(null);
            entity.setReservation(null);
        }
        repository.delete(entity);
    }

    @Override
    @Transactional
    public ContratDTO addPaiement(Long contratId, PaiementDTO dto) {
        Contrat contrat = findEntityById(contratId);
        contrat.ajouterPaiement(newPaiement(dto));
        return mapper.toDTO(repository.saveAndFlush(contrat));
    }

    @Override
    @Transactional
    public ContratDTO removePaiement(Long contratId, Long paiementId) {
        Objects.requireNonNull(paiementId, "L'identifiant du paiement est obligatoire");
        Contrat contrat = findEntityById(contratId);
        Paiement paiement = contrat.getPaiements().stream()
                .filter(p -> paiementId.equals(p.getIdPaiement()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Paiement", paiementId));
        contrat.retirerPaiement(paiement);
        return mapper.toDTO(repository.saveAndFlush(contrat));
    }

    private Paiement newPaiement(PaiementDTO dto) {
        if (dto == null || dto.getIdPaiement() != null || dto.getIdContrat() != null) {
            throw new IllegalArgumentException("Un nouveau paiement ne doit pas avoir d'identifiant ni de contrat");
        }
        if (dto.getMontant() == null || dto.getMontant().signum() < 0
                || dto.getDatePaiement() == null || dto.getModePaiement() == null) {
            throw new IllegalArgumentException("Les données du paiement sont invalides");
        }
        return paiementMapper.toEntity(dto);
    }

    private void applyAssociations(ContratDTO dto, Contrat entity) {
        if (dto.getIdReservation() != null) {
            Reservation reservation = reservationRepository.findById(dto.getIdReservation())
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation", dto.getIdReservation()));
            if (entity.getReservation() != null && entity.getReservation() != reservation) {
                entity.getReservation().setContrat(null);
            }
            entity.setReservation(reservation);
            reservation.setContrat(entity);
        }
    }

    private void validate(ContratDTO contrat) {
        if (contrat.getMontantTotal() != null
                && contrat.getMontantTotal().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le montant total ne peut pas etre negatif");
        }
    }

    @Override
    @Transactional
    public ContratDTO affecterContratAReservation(LocalDate dateSignature, LocalDate dateDebut, LocalDate dateFin) {
        if (dateSignature == null) {
            throw new IllegalArgumentException("La date de signature est obligatoire");
        }
        AssociationLookup.requirePeriod(dateDebut, dateFin);
        Contrat contrat = AssociationLookup.unique(repository.findAllByDateSignature(dateSignature),
                "le contrat signé le " + dateSignature);
        Reservation reservation = AssociationLookup.unique(
                reservationRepository.findAllByDateDebutAndDateFin(dateDebut, dateFin),
                "la réservation du " + dateDebut + " au " + dateFin);

        if (contrat.getReservation() != null && contrat.getReservation() != reservation) {
            throw new AssociationConflictException("Ce contrat est déjà associé à une autre réservation");
        }
        if (reservation.getContrat() != null && reservation.getContrat() != contrat) {
            throw new AssociationConflictException("Cette réservation possède déjà un contrat");
        }
        contrat.setReservation(reservation);
        reservation.setContrat(contrat);
        return mapper.toDTO(repository.saveAndFlush(contrat));
    }

    @Override
    public List<ContratDTO> rechercherContratsParClient(String nom, String prenom) {
        String nomRecherche = AssociationLookup.requireText(nom, "Le nom", 255);
        String prenomRecherche = AssociationLookup.requireText(prenom, "Le prénom", 255);
        return repository.findAllByReservation_Client_NomIgnoreCaseAndReservation_Client_PrenomIgnoreCaseOrderByIdContratAsc(
                nomRecherche, prenomRecherche).stream().map(mapper::toDTO).toList();
    }

    @Override
    public List<ContratEcheanceDTO> rechercherContratsSousHeures(int heures) {
        if (heures <= 0) {
            throw new IllegalArgumentException("Le nombre d'heures doit être strictement positif");
        }
        // Les fins de locations sont stockées sans heure. On conserve la convention
        // de l'atelier 8 : toutes les dates civiles de la fenêtre sont incluses.
        ZonedDateTime maintenant = ZonedDateTime.now(ZoneId.of("Africa/Tunis"));
        return repository.findContratsArrivantAEcheance(
                StatutReservation.CONFIRMEE,
                maintenant.toLocalDate(), maintenant.plusHours(heures).toLocalDate());
    }
}
