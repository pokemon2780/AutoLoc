package tn.esprit.autoloc.web.controller;

import tn.esprit.autoloc.dto.ContratEcheanceDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.autoloc.dto.ContratDTO;
import tn.esprit.autoloc.service.IContratService;

@RestController
@RequestMapping("/contrats")
@RequiredArgsConstructor
@Tag(name = "Contrats", description = "Gestion des contrats de location")
public class ContratController {

    private final IContratService service;

    @Operation(summary = "Lister les contrats")
    @ApiResponse(responseCode = "200", description = "Liste des contrats retournée")
    @GetMapping
    public List<ContratDTO> findAll() {
        return service.findAll();
    }

    @Operation(summary = "Consulter un contrat")
    @ApiResponse(responseCode = "200", description = "Contrat trouvé")
    @ApiResponse(responseCode = "404", description = "Contrat introuvable")
    @GetMapping("/{id}")
    public ContratDTO findById(
            @Parameter(description = "Identifiant du contrat")
            @PathVariable Long id) {
        return service.findById(id);
    }

    @Operation(summary = "Créer un contrat")
    @ApiResponse(responseCode = "201", description = "Contrat créé")
    @ApiResponse(responseCode = "400", description = "Données du contrat invalides")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContratDTO create(@Valid @RequestBody ContratDTO dto) {
        return service.create(dto);
    }

    @Operation(summary = "Modifier un contrat")
    @ApiResponse(responseCode = "200", description = "Contrat modifié")
    @ApiResponse(responseCode = "400", description = "Données du contrat invalides")
    @ApiResponse(responseCode = "404", description = "Contrat introuvable")
    @PutMapping("/{id}")
    public ContratDTO update(
            @Parameter(description = "Identifiant du contrat")
            @PathVariable Long id,
            @Valid @RequestBody ContratDTO dto) {
        return service.update(id, dto);
    }

    @Operation(summary = "Supprimer un contrat")
    @ApiResponse(responseCode = "204", description = "Contrat supprimé")
    @ApiResponse(responseCode = "404", description = "Contrat introuvable")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Identifiant du contrat")
            @PathVariable Long id) {
        service.deleteById(id);
    }

    @Operation(summary = "Affecter un contrat à une réservation par leurs dates")
    @ApiResponse(responseCode = "200", description = "Contrat affecté")
    @ApiResponse(responseCode = "400", description = "Dates invalides")
    @ApiResponse(responseCode = "404", description = "Contrat ou réservation introuvable")
    @ApiResponse(responseCode = "409", description = "Recherche ambiguë ou contrat déjà associé")
    @PutMapping("/affecter-reservation")
    public ContratDTO affecterContratAReservation(
            @RequestParam("dateSignature") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateSignature,
            @RequestParam("dateDebut") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam("dateFin") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin) {
        return service.affecterContratAReservation(dateSignature, dateDebut, dateFin);
    }

    @Operation(summary = "Atelier 9 - Contrats d'un client par nom et prénom (keyword)")
    @ApiResponse(responseCode = "200", description = "Contrats correspondants")
    @ApiResponse(responseCode = "400", description = "Nom ou prénom invalide")
    @GetMapping("/par-client")
    public List<ContratDTO> rechercherContratsParClient(@RequestParam("nom") String nom,
                                                       @RequestParam("prenom") String prenom) {
        return service.rechercherContratsParClient(nom, prenom);
    }

    @Operation(summary = "Atelier 9 - Contrats arrivant à échéance sous N heures (JPQL)",
            description = "La date de fin est une LocalDate : les dates civiles de la fenêtre sont incluses.")
    @ApiResponse(responseCode = "200", description = "Contrats arrivant à échéance")
    @ApiResponse(responseCode = "400", description = "Nombre d'heures invalide")
    @GetMapping("/echeances")
    public List<ContratEcheanceDTO> rechercherContratsSousHeures(@RequestParam("heures") int heures) {
        return service.rechercherContratsSousHeures(heures);
    }
}
