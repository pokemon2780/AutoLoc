package tn.esprit.autoloc.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;
import java.math.BigDecimal;
import tn.esprit.autoloc.domain.ModePaiement;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PaiementDTO {

    @Positive
    private Long idPaiement;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 36, fraction = 2)
    private BigDecimal montant;

    @NotNull
    private LocalDate datePaiement;

    @NotNull
    private ModePaiement modePaiement;

    @Positive
    private Long idContrat;
}
