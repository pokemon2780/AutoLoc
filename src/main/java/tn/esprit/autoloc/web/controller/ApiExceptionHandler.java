package tn.esprit.autoloc.web.controller;

import java.time.LocalDateTime;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tn.esprit.autoloc.exception.ResourceNotFoundException;
import tn.esprit.autoloc.exception.AssociationConflictException;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> notFound(ResourceNotFoundException exception) {
        return errorBody(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> badRequest(IllegalArgumentException exception) {
        return errorBody(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> validation(MethodArgumentNotValidException exception) {
        Map<String, Object> body = errorBody(HttpStatus.BAD_REQUEST, "Erreur de validation des données");
        Map<String, String> erreurs = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                erreurs.putIfAbsent(error.getField(), error.getDefaultMessage()));
        exception.getBindingResult().getGlobalErrors().forEach(error ->
                erreurs.putIfAbsent(error.getObjectName(), error.getDefaultMessage()));
        body.put("erreurs", erreurs);
        return body;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> invalidJson(HttpMessageNotReadableException exception) {
        return errorBody(HttpStatus.BAD_REQUEST, "Corps JSON invalide ou valeur non reconnue");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> invalidParameter(MethodArgumentTypeMismatchException exception) {
        return errorBody(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + exception.getName());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> conflict(DataIntegrityViolationException exception) {
        return errorBody(HttpStatus.CONFLICT, "Conflit avec les contraintes de la base de données");
    }

    @ExceptionHandler(AssociationConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, Object> associationConflict(AssociationConflictException exception) {
        return errorBody(HttpStatus.CONFLICT, exception.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> constraintViolation(ConstraintViolationException exception) {
        Map<String, Object> body = errorBody(HttpStatus.BAD_REQUEST, "Erreur de validation des données");
        Map<String, String> erreurs = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violation ->
                erreurs.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));
        body.put("erreurs", erreurs);
        return body;
    }

    private Map<String, Object> errorBody(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("statut", status.value());
        body.put("message", message);
        body.put("horodatage", LocalDateTime.now());
        return body;
    }
}
