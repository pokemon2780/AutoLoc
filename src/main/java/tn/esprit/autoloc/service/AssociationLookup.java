package tn.esprit.autoloc.service;

import java.time.LocalDate;
import java.util.List;
import tn.esprit.autoloc.exception.AssociationConflictException;
import tn.esprit.autoloc.exception.ResourceNotFoundException;

/** Contrôles communs aux opérations d'affectation. */
final class AssociationLookup {

    private AssociationLookup() {
    }

    static <T> T unique(List<T> results, String criteria) {
        if (results.isEmpty()) {
            throw new ResourceNotFoundException("Aucun résultat pour " + criteria);
        }
        if (results.size() > 1) {
            throw new AssociationConflictException("Plusieurs résultats pour " + criteria);
        }
        return results.get(0);
    }

    static void requireId(Long id, String name) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(name + " doit être un identifiant positif");
        }
    }

    static String requireText(String value, String name, int maxLength) {
        if (value == null || value.isBlank() || value.trim().length() > maxLength) {
            throw new IllegalArgumentException(name + " est obligatoire (maximum " + maxLength + " caractères)");
        }
        return value.trim();
    }

    static void requirePeriod(LocalDate dateDebut, LocalDate dateFin) {
        if (dateDebut == null || dateFin == null || dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException("La période de réservation est invalide");
        }
    }
}
