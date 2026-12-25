
package tn.esprit.autoloc.repository;

import java.time.LocalDate;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.autoloc.domain.CategorieVehicule;
import tn.esprit.autoloc.domain.StatutReservation;
import tn.esprit.autoloc.domain.StatutVehicule;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.domain.Vehicule;

public interface IVehiculeRepository
        extends JpaRepository<Vehicule, Long> {

    List<Vehicule> findAllByImmatriculationIgnoreCase(String immatriculation);

    @Query("""
            select v from Vehicule v join v.agence a
            where lower(a.ville) = lower(:ville)
              and v.categorie = :categorie
              and v.statut = :disponible
              and not exists (
                  select r.idReservation from Reservation r
                  where r.vehicule = v
                    and r.statut in :statutsBloquants
                    and r.dateDebut <= :dateFin
                    and r.dateFin >= :dateDebut
              )
            order by v.idVehicule
            """)
    List<Vehicule> rechercherVehiculesDisponibles(
            @Param("ville") String ville,
            @Param("categorie") CategorieVehicule categorie,
            @Param("dateDebut") LocalDate dateDebut,
            @Param("dateFin") LocalDate dateFin,
            @Param("disponible") StatutVehicule disponible,
            @Param("statutsBloquants") List<StatutReservation> statutsBloquants);
}
