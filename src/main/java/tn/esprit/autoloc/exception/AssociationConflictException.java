package tn.esprit.autoloc.exception;

public class AssociationConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AssociationConflictException(String message) {
        super(message);
    }
}
