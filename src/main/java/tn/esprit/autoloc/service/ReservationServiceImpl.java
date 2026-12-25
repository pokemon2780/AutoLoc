package tn.esprit.autoloc.service;

import java.time.LocalDate;

import java.util.List;
import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.autoloc.domain.Reservation;
import tn.esprit.autoloc.domain.Client;
import tn.esprit.autoloc.domain.Contrat;
import tn.esprit.autoloc.domain.Vehicule;
import tn.esprit.autoloc.dto.ReservationDTO;
import tn.esprit.autoloc.dto.ReservationResponseDTO;
import tn.esprit.autoloc.dto.ReservationWithContratRequestDTO;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.mapper.ReservationMapper;
import tn.esprit.autoloc.repository.IReservationRepository;
import tn.esprit.autoloc.repository.IContratRepository;
import tn.esprit.autoloc.repository.IClientRepository;
import tn.esprit.autoloc.repository.IVehiculeRepository;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationServiceImpl implements IReservationService {

    private final IReservationRepository repository;
    private final IClientRepository clientRepository;
    private final IVehiculeRepository vehiculeRepository;
    private final ReservationMapper mapper;
    private final IContratRepository contratRepository;
    private final Validator validator;

    @Override
    public List<ReservationDTO> findAll() {
        return repository.findAll().stream().map(mapper::toDTO).toList();
    }

    @Override
    public ReservationDTO findById(Long id) {
        return mapper.toDTO(findEntityById(id));
    }

    private Reservation findEntityById(Long id) {
        Objects.requireNonNull(id, "L'identifiant est obligatoire");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation", id));
    }

    @Override
    @Transactional
    public ReservationDTO create(ReservationDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        if (dto.getIdReservation() != null) {
            throw new IllegalArgumentException("Une création ne doit pas avoir d'identifiant");
        }
        validate(dto);
        Reservation entity = mapper.toEntity(dto);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public ReservationDTO update(Long id, ReservationDTO dto) {
        Objects.requireNonNull(dto, "Les données sont obligatoires");
        Reservation entity = findEntityById(id);
        validate(dto);
        mapper.updateEntity(dto, entity);
        applyAssociations(dto, entity);
        return mapper.toDTO(repository.save(entity));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Reservation", id);
        }
        repository.deleteById(id);
    }

    private void applyAssociations(ReservationDTO dto, Reservation entity) {
        if (dto.getIdClient() != null) {
            entity.setClient(clientRepository.findById(dto.getIdClient())
                    .orElseThrow(() -> new ResourceNotFoundException("Client", dto.getIdClient())));
        }
        if (dto.getIdVehicule() != null) {
            entity.setVehicule(vehiculeRepository.findById(dto.getIdVehicule())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicule", dto.getIdVehicule())));
        }
    }

    private void validate(ReservationDTO reservation) {
        if (reservation.getDateDebut() != null
                && reservation.getDateFin() != null
                && reservation.getDateFin().isBefore(reservation.getDateDebut())) {
            throw new IllegalArgumentException("La date de fin doit suivre la date de debut");
        }
    }

    @Override
    @Transactional
    public ReservationResponseDTO affecterReservationAClient(Long idReservation, String nom, String prenom) {
        AssociationLookup.requireId(idReservation, "idReservation");
        String nomRecherche = AssociationLookup.requireText(nom, "Le nom", 255);
        String prenomRecherche = AssociationLookup.requireText(prenom, "Le prénom", 255);
        Reservation reservation = findEntityById(idReservation);
        Client client = AssociationLookup.unique(
                clientRepository.findAllByNomIgnoreCaseAndPrenomIgnoreCase(nomRecherche, prenomRecherche),
                "le client " + nomRecherche + " " + prenomRecherche);
        associerClient(reservation, client);
        return mapper.toResponseDTO(repository.saveAndFlush(reservation));
    }

    @Override
    @Transactional
    public ReservationResponseDTO creerReservationEtContratAssocie(ReservationWithContratRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new IllegalArgumentException("Les données de réservation et de contrat sont obligatoires");
        }
        var violations = validator.validate(requestDTO);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        Client client = clientRepository.findById(requestDTO.getIdClient())
                .orElseThrow(() -> new ResourceNotFoundException("Client", requestDTO.getIdClient()));
        Vehicule vehicule = vehiculeRepository.findById(requestDTO.getIdVehicule())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicule", requestDTO.getIdVehicule()));

        Reservation reservation = new Reservation();
        reservation.setDateDebut(requestDTO.getDateDebut());
        reservation.setDateFin(requestDTO.getDateFin());
        reservation.setStatut(requestDTO.getStatut());
        // Le côté propriétaire de ces relations contient les clés étrangères.
        reservation.setClient(client);
        reservation.setVehicule(vehicule);
        Reservation saved = repository.saveAndFlush(reservation);

        Contrat contrat = new Contrat();
        contrat.setDateSignature(requestDTO.getDateSignature());
        contrat.setMontantTotal(requestDTO.getMontantTotal());
        contrat.setValide(requestDTO.isValide());
        contrat.setReservation(saved);
        saved.setContrat(contrat);
        Contrat savedContrat = contratRepository.saveAndFlush(contrat);
        saved.setContrat(savedContrat);

        return mapper.toResponseDTO(saved);
    }

    private void associerClient(Reservation reservation, Client client) {
        Client ancien = reservation.getClient();
        if (ancien != null && ancien != client) {
            ancien.getReservations().remove(reservation);
        }
        reservation.setClient(client);
        if (!client.getReservations().contains(reservation)) {
            client.getReservations().add(reservation);
        }
    }

    @Override
    public List<ReservationDTO> rechercherReservations(Long idClient, Long idVehicule,
                                                       LocalDate dateDebut, LocalDate dateFin) {
        AssociationLookup.requireId(idClient, "idClient");
        AssociationLookup.requireId(idVehicule, "idVehicule");
        AssociationLookup.requirePeriod(dateDebut, dateFin);
        return repository.findAllByClient_IdClientAndVehicule_IdVehiculeAndDateFinBetweenOrderByDateFinDescIdReservationDesc(
                idClient, idVehicule, dateDebut, dateFin).stream().map(mapper::toDTO).toList();
    }
}
