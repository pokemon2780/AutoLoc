package tn.esprit.autoloc.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AgenceDTO {

    @Positive
    private Long idAgence;

    @NotBlank
    @Size(max = 255)
    private String nom;

    @Size(max = 255)
    private String ville;

    @Size(max = 255)
    private String adresse;

    @Size(max = 255)
    private String telephone;
}
