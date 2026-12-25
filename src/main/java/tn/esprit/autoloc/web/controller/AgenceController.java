package tn.esprit.autoloc.web.controller;

import java.math.BigDecimal;
import tn.esprit.autoloc.dto.ChiffreAffairesAgenceDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.dto.AgenceDTO;
import tn.esprit.autoloc.service.IAgenceService;

@RestController
@RequestMapping("/agences")
@RequiredArgsConstructor
@Tag(name = "Agences", description = "Gestion des agences AutoLoc")
public class AgenceController {

    private final IAgenceService service;

    @Operation(summary = "Lister les agences")
    @ApiResponse(responseCode = "200", description = "Liste des agences retournée")
    @GetMapping
    public List<AgenceDTO> findAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter une agence")
    @ApiResponse(responseCode = "200", description = "Agence trouvée")
    @ApiResponse(responseCode = "404", description = "Agence introuvable")
    @GetMapping("/{id}")
    public AgenceDTO findById(
            @Parameter(description = "Identifiant de l'agence")
            @PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer une agence")
    @ApiResponse(responseCode = "201", description = "Agence créée")
    @ApiResponse(responseCode = "400", description = "Données de l'agence invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AgenceDTO create(@Valid @RequestBody AgenceDTO dto) {
        return service.create(dto);
    }

    @Operation(summary = "Modifier une agence")
    @ApiResponse(responseCode = "200", description = "Agence modifiée")
    @ApiResponse(responseCode = "400", description = "Données de l'agence invalides")
    @ApiResponse(responseCode = "404", description = "Agence introuvable")
    @PutMapping("/{id}")
    public AgenceDTO update(
            @Parameter(description = "Identifiant de l'agence")
            @PathVariable Long id,
            @Valid @RequestBody AgenceDTO dto) {
        return service.update(id, dto);
    }

    @Operation(summary = "Supprimer une agence")
    @ApiResponse(responseCode = "204", description = "Agence supprimée")
    @ApiResponse(responseCode = "404", description = "Agence introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Identifiant de l'agence")
            @PathVariable Long id) {
        service.deleteById(id);
    }

    @Operation(summary = "Atelier 9 - Agences avec un contrat supérieur à un montant (keyword)")
    @ApiResponse(responseCode = "200", description = "Agences correspondantes sans doublon")
    @ApiResponse(responseCode = "400", description = "Montant invalide")
    @GetMapping("/contrats-superieurs")
    public List<AgenceDTO> rechercherAgencesParMontantContrat(@RequestParam("montant") BigDecimal montant) {
        return service.rechercherAgencesParMontantContrat(montant);
    }

    @Operation(summary = "Atelier 9 - Chiffre d'affaires par agence (JPQL)")
    @ApiResponse(responseCode = "200", description = "Somme des montants des contrats par agence")
    @GetMapping("/chiffre-affaires")
    public List<ChiffreAffairesAgenceDTO> calculerChiffreAffairesParAgence() {
        return service.calculerChiffreAffairesParAgence();
    }
}
