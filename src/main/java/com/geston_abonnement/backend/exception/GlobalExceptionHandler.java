package com.geston_abonnement.backend.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.core.exc.InputCoercionException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<Map<String, String>> handleDisabledException(DisabledException ex) {
        return buildError(HttpStatus.FORBIDDEN,
                "Accès refusé",
                "Votre compte est désactivé. Veuillez contacter l'administrateur.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentialsException(BadCredentialsException ex) {
        return buildError(HttpStatus.UNAUTHORIZED,
                "Authentification échouée",
                "Email ou mot de passe incorrect.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDeniedException(AccessDeniedException ex) {
        return buildError(HttpStatus.FORBIDDEN,
                "Accès refusé",
                "Vous n'avez pas les permissions nécessaires pour cette action.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("error", "Validation échouée");
        errors.put("message", "Une ou plusieurs données sont invalides.");

        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, String>> handleConstraintViolationException(ConstraintViolationException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("error", "Validation échouée");
        errors.put("message", "Les paramètres envoyés ne respectent pas les contraintes attendues.");

        ex.getConstraintViolations().forEach(violation ->
                errors.put(violation.getPropertyPath().toString(), violation.getMessage()));

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getMostSpecificCause();

        if (cause instanceof InputCoercionException coercionException) {
            String originalMessage = coercionException.getOriginalMessage();
            if (originalMessage != null && originalMessage.contains("out of range of int")) {
                return buildError(HttpStatus.BAD_REQUEST,
                        "JSON invalide",
                        "Une valeur numérique dépasse la plage autorisée pour un entier (int). " +
                                "Utilisez une valeur entre -2147483648 et 2147483647.");
            }
            return buildError(HttpStatus.BAD_REQUEST,
                    "JSON invalide",
                    "Le format d'une valeur numérique est invalide ou hors limites.");
        }

        if (cause instanceof InvalidFormatException invalidFormatException) {
            String fieldPath = invalidFormatException.getPath().stream()
                    .map(ref -> ref.getFieldName())
                    .filter(name -> name != null && !name.isBlank())
                    .reduce((a, b) -> a + "." + b)
                    .orElse("inconnu");

            String targetType = invalidFormatException.getTargetType() != null
                    ? invalidFormatException.getTargetType().getSimpleName()
                    : "type attendu";

            return buildError(HttpStatus.BAD_REQUEST,
                    "JSON invalide",
                    "La valeur fournie pour le champ '" + fieldPath + "' est invalide (type attendu: " + targetType + ").");
        }

        if (cause instanceof MismatchedInputException) {
            return buildError(HttpStatus.BAD_REQUEST,
                    "JSON invalide",
                    "Le corps de la requête est mal formé ou contient des types incompatibles.");
        }

        return buildError(HttpStatus.BAD_REQUEST,
                "JSON invalide",
                "Impossible de lire la requête JSON. Vérifiez la structure et les types envoyés.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        String expected = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "type valide";
        return buildError(HttpStatus.BAD_REQUEST,
                "Paramètre invalide",
                "Le paramètre '" + ex.getName() + "' est invalide. Type attendu: " + expected + ".");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> handleMissingServletRequestParameterException(MissingServletRequestParameterException ex) {
        return buildError(HttpStatus.BAD_REQUEST,
                "Paramètre manquant",
                "Le paramètre requis '" + ex.getParameterName() + "' est manquant.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        String message = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "";
        
        if (message.contains("Data truncation") || message.contains("Data too long") || message.contains("Out of range value")) {
            return buildError(HttpStatus.CONFLICT,
                    "Données invalides",
                    "Une ou plusieurs valeurs saisies dépassent la limite autorisée.");
        } else if (message.contains("Duplicate entry")) {
            return buildError(HttpStatus.CONFLICT,
                    "Doublon détecté",
                    "Cette valeur existe déjà dans notre système.");
        } else {
            return buildError(HttpStatus.CONFLICT,
                    "Erreur d'intégrité des données",
                    "Impossible d'enregistrer les informations en raison d'une violation de contrainte.");
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgumentException(IllegalArgumentException ex) {
        return buildError(HttpStatus.BAD_REQUEST,
                "Requête invalide",
                ex.getMessage());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Une erreur est survenue.";
        HttpStatus status = HttpStatus.BAD_REQUEST;

        String normalized = message.toLowerCase();
        if (normalized.contains("not found") || normalized.contains("introuvable")) {
            status = HttpStatus.NOT_FOUND;
        } else if (normalized.contains("already exists") || normalized.contains("existe déjà") || normalized.contains("duplicate")) {
            status = HttpStatus.CONFLICT;
        }

        return buildError(status,
                "Erreur métier",
                message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGenericException(Exception ex) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erreur interne",
                "Une erreur inattendue est survenue. Veuillez réessayer plus tard.");
    }

    private ResponseEntity<Map<String, String>> buildError(HttpStatus status, String error, String message) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", String.valueOf(status.value()));
        body.put("error", error);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}

