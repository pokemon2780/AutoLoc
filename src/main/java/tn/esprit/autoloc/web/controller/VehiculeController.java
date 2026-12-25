package tn.esprit.autoloc.web.controller;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import tn.esprit.autoloc.domain.CategorieVehicule;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.dto.VehiculeDTO;
import tn.esprit.autoloc.service.IVehiculeService;

@RestController
@RequestMapping("/vehicules")
@RequiredArgsConstructor
@Tag(name = "Vehicules", description = "Gestion des véhicules AutoLoc")
public class VehiculeController {

    private final IVehiculeService service;

    @Operation(summary = "Lister les véhicules")
    @ApiResponse(responseCode = "200", description = "Liste des véhicules retournée")
    @GetMapping
    public List<VehiculeDTO> findAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un véhicule")
    @ApiResponse(responseCode = "200", description = "Véhicule trouvé")
    @ApiResponse(responseCode = "404", description = "Véhicule introuvable")
    @GetMapping("/{id}")
    public VehiculeDTO findById(
            @Parameter(description = "Identifiant du véhicule")
            @PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un véhicule")
    @ApiResponse(responseCode = "201", description = "Véhicule créé")
    @ApiResponse(responseCode = "400", description = "Données du véhicule invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehiculeDTO create(@Valid @RequestBody VehiculeDTO dto) {
        return service.create(dto);
    }

    @Operation(summary = "Modifier un véhicule")
    @ApiResponse(responseCode = "200", description = "Véhicule modifié")
    @ApiResponse(responseCode = "400", description = "Données du véhicule invalides")
    @ApiResponse(responseCode = "404", description = "Véhicule introuvable")
    @PutMapping("/{id}")
    public VehiculeDTO update(
            @Parameter(description = "Identifiant du véhicule")
            @PathVariable Long id,
            @Valid @RequestBody VehiculeDTO dto) {
        return service.update(id, dto);
    }

    @Operation(summary = "Supprimer un véhicule")
    @ApiResponse(responseCode = "204", description = "Véhicule supprimé")
    @ApiResponse(responseCode = "404", description = "Véhicule introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Identifiant du véhicule")
            @PathVariable Long id) {
        service.deleteById(id);
    }

    @Operation(summary = "Affecter un équipement à un véhicule")
    @ApiResponse(responseCode = "200", description = "Équipement affecté")
    @ApiResponse(responseCode = "400", description = "Identifiants invalides")
    @ApiResponse(responseCode = "404", description = "Véhicule ou équipement introuvable")
    @PutMapping("/{idVehicule}/equipements/{idEquipement}")
    public VehiculeDTO affecterVehiculeAEquipement(
            @PathVariable("idVehicule") Long idVehicule,
            @PathVariable("idEquipement") Long idEquipement) {
        return service.affecterVehiculeAEquipement(idVehicule, idEquipement);
    }

    @Operation(summary = "Affecter une maintenance à un véhicule par immatriculation")
    @ApiResponse(responseCode = "200", description = "Maintenance affectée")
    @ApiResponse(responseCode = "400", description = "Paramètres invalides")
    @ApiResponse(responseCode = "404", description = "Maintenance ou véhicule introuvable")
    @ApiResponse(responseCode = "409", description = "Recherche ambiguë")
    @PutMapping("/affecter-maintenance")
    public VehiculeDTO affecterMaintenanceAvehicule(
            @RequestParam("description") String description,
            @RequestParam("immatriculation") String immatriculation) {
        return service.affecterMaintenanceAvehicule(description, immatriculation);
    }

    @Operation(summary = "Atelier 9 - Véhicules disponibles par ville, catégorie et période (JPQL)")
    @ApiResponse(responseCode = "200", description = "Véhicules disponibles sans réservation chevauchante")
    @ApiResponse(responseCode = "400", description = "Ville, catégorie ou période invalide")
    @GetMapping("/disponibles")
    public List<VehiculeDTO> rechercherVehiculesDisponibles(
            @RequestParam("ville") String ville,
            @RequestParam("categorie") CategorieVehicule categorie,
            @RequestParam("dateDebut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam("dateFin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return service.rechercherVehiculesDisponibles(ville, categorie, dateDebut, dateFin);
    }
}
