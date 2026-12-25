
package tn.esprit.autoloc.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.autoloc.domain.Maintenance;

public interface IMaintenanceRepository
        extends JpaRepository<Maintenance, Long> {

    List<Maintenance> findAllByDescriptionIgnoreCase(String description);
}
