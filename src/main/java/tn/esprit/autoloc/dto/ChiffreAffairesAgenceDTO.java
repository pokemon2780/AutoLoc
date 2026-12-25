package tn.esprit.autoloc.dto;

import java.math.BigDecimal;

/** Somme des montants contractuels, y compris les agences sans contrat. */
public record ChiffreAffairesAgenceDTO(Long idAgence, String nomAgence, BigDecimal chiffreAffaires) {
    public ChiffreAffairesAgenceDTO {
        if (chiffreAffaires == null) {
            chiffreAffaires = BigDecimal.ZERO;
        }
    }
}
