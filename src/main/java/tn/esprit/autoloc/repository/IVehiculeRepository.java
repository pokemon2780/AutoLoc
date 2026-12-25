
package tn.esprit.autoloc.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.domain.Vehicule;

public interface IVehiculeRepository
        extends JpaRepository<Vehicule, Long> {

    List<Vehicule> findAllByImmatriculationIgnoreCase(String immatriculation);
}
