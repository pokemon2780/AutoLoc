package tn.esprit.autoloc.dto;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;
import java.math.BigDecimal;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ContratDTO {

    @Positive
    private Long idContrat;

    @NotNull
    private LocalDate dateSignature;

    @NotNull
    @PositiveOrZero
    @Digits(integer = 36, fraction = 2)
    private BigDecimal montantTotal;

    private boolean valide;

    @Positive
    private Long idReservation;

    @NotNull
    private List<@NotNull @Valid PaiementDTO> paiements = new ArrayList<>();
}
