package tn.esprit.autoloc.web.controller;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.dto.ReservationDTO;
import tn.esprit.autoloc.dto.ReservationResponseDTO;
import tn.esprit.autoloc.dto.ReservationWithContratRequestDTO;
import tn.esprit.autoloc.service.IReservationService;

@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservations", description = "Gestion des réservations")
public class ReservationController {

    private final IReservationService service;

    @Operation(summary = "Lister les réservations")
    @ApiResponse(responseCode = "200", description = "Liste des réservations retournée")
    @GetMapping
    public List<ReservationDTO> findAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter une réservation")
    @ApiResponse(responseCode = "200", description = "Réservation trouvée")
    @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    @GetMapping("/{id}")
    public ReservationDTO findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer une réservation")
    @ApiResponse(responseCode = "201", description = "Réservation créée")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDTO create(@Valid @RequestBody ReservationDTO dto) {
        return service.create(dto);
    }

    @Operation(summary = "Modifier une réservation")
    @ApiResponse(responseCode = "200", description = "Réservation modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    @PutMapping("/{id}")
    public ReservationDTO update(
            @PathVariable Long id,
            @Valid @RequestBody ReservationDTO dto) {
        return service.update(id, dto);
    }

    @Operation(summary = "Supprimer une réservation")
    @ApiResponse(responseCode = "204", description = "Réservation supprimée")
    @ApiResponse(responseCode = "404", description = "Réservation introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.deleteById(id);
    }

    @Operation(summary = "Affecter une réservation à un client par nom et prénom")
    @ApiResponse(responseCode = "200", description = "Réservation affectée")
    @ApiResponse(responseCode = "400", description = "Paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Réservation ou client introuvable")
    @ApiResponse(responseCode = "409", description = "Plusieurs clients correspondent")
    @PutMapping("/{idReservation}/affecter-client")
    public ReservationResponseDTO affecterReservationAClient(
            @PathVariable("idReservation") Long idReservation,
            @RequestParam("nom") String nom,
            @RequestParam("prenom") String prenom) {
        return service.affecterReservationAClient(idReservation, nom, prenom);
    }

    @Operation(summary = "Créer une réservation et son contrat dans une transaction")
    @ApiResponse(responseCode = "201", description = "Réservation et contrat créés")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @ApiResponse(responseCode = "404", description = "Client ou véhicule introuvable")
    @PostMapping("/avec-contrat")
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationResponseDTO creerReservationEtContratAssocie(
            @Valid @RequestBody ReservationWithContratRequestDTO requestDTO) {
        return service.creerReservationEtContratAssocie(requestDTO);
    }

    @Operation(summary = "Atelier 9 - Réservations par client, véhicule et date de fin (keyword)")
    @ApiResponse(responseCode = "200", description = "Réservations triées par date de fin décroissante")
    @ApiResponse(responseCode = "400", description = "Identifiants ou dates invalides")
    @GetMapping("/recherche")
    public List<ReservationDTO> rechercherReservations(
            @RequestParam("idClient") Long idClient,
            @RequestParam("idVehicule") Long idVehicule,
            @RequestParam("dateDebut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam("dateFin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return service.rechercherReservations(idClient, idVehicule, dateDebut, dateFin);
    }
}
