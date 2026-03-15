package com.geston_abonnement.backend.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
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
import org.springframework.transaction.TransactionSystemException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestionnaire d'exceptions global optimisé pour les Services, Clients et Abonnements.
 * Fournit des messages simples et rassurants pour l'utilisateur final.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // --- SÉCURITÉ ET ACCÈS ---

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<Map<String, String>> handleDisabledException(DisabledException ex) {
        return buildError(HttpStatus.FORBIDDEN, "Accès bloqué", 
            "Votre compte est actuellement désactivé. Veuillez contacter votre responsable.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentialsException(BadCredentialsException ex) {
        return buildError(HttpStatus.UNAUTHORIZED, "Connexion échouée", 
            "L'email ou le mot de passe est incorrect. Veuillez réessayer.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDeniedException(AccessDeniedException ex) {
        return buildError(HttpStatus.FORBIDDEN, "Permission refusée", 
            "Vous n'avez pas les droits nécessaires pour effectuer cette modification.");
    }

    // --- VALIDATION DES FORMULAIRES (CLIENTS, ABONNEMENTS, SERVICES) ---

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("timestamp", LocalDateTime.now().toString());
        errors.put("status", "400");
        errors.put("error", "Vérifiez vos informations");
        errors.put("message", "Le formulaire contient des erreurs. Veuillez corriger les champs indiqués.");

        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, String>> handleConstraintViolationException(ConstraintViolationException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "Format invalide", 
            "Certaines données (comme le numéro de téléphone ou l'email) n'ont pas le bon format.");
    }

    @ExceptionHandler(TransactionSystemException.class)
    public ResponseEntity<Map<String, String>> handleTransactionException(TransactionSystemException ex) {
        Throwable cause = ex.getRootCause();
        if (cause instanceof ConstraintViolationException) {
            return handleConstraintViolationException((ConstraintViolationException) cause);
        }
        return buildError(HttpStatus.BAD_REQUEST, "Erreur de saisie", 
            "Les informations saisies ne respectent pas les règles de l'application.");
    }

    // --- ERREURS DE STRUCTURE (PRIX TROP ÉLEVÉ, DATES INCORRECTES) ---

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getMostSpecificCause();

        if (cause instanceof InputCoercionException) {
            return buildError(HttpStatus.BAD_REQUEST, "Nombre trop grand", 
                "Le montant ou la valeur saisie est trop élevé pour le système.");
        }

        if (cause instanceof InvalidFormatException) {
            return buildError(HttpStatus.BAD_REQUEST, "Format incorrect", 
                "Une des dates ou une valeur numérique n'est pas écrite correctement.");
        }

        return buildError(HttpStatus.BAD_REQUEST, "Données corrompues", 
            "Une erreur s'est produite lors de la lecture des données envoyées.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "Identifiant incorrect", 
            "L'identifiant utilisé dans l'adresse de la page est invalide.");
    }

    // --- ERREURS DE BASE DE DONNÉES (DOUBLONS, TEXTE TROP LONG) ---

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        String message = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "";
        
        if (message.contains("Duplicate entry")) {
            return buildError(HttpStatus.CONFLICT, "Information déjà utilisée", 
                "Cette information (probablement l'email ou le nom) existe déjà dans la base.");
        }

        if (message.contains("Data too long") || message.contains("Data truncation")) {
            return buildError(HttpStatus.BAD_REQUEST, "Texte trop long", 
                "Vous avez écrit trop de texte dans l'un des champs (ex: adresse ou description).");
        }
        
        if (message.contains("Out of range value")) {
            return buildError(HttpStatus.BAD_REQUEST, "Valeur hors limites", 
                "Le prix ou la quantité saisie est trop grande.");
        }
        
        return buildError(HttpStatus.CONFLICT, "Conflit de données", 
            "Impossible d'enregistrer car ces données sont liées à d'autres éléments ou sont invalides.");
    }

    // --- ERREURS MÉTIER (CLIENTS, ABONNEMENTS, OFFRES) ---

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) {
        String msg = ex.getMessage() != null ? ex.getMessage() : "";
        
        // Gestion des cas spécifiques "Not Found"
        if (msg.toLowerCase().contains("not found") || msg.toLowerCase().contains("introuvable")) {
            String element = "L'élément";
            if (msg.toLowerCase().contains("client")) element = "Le client";
            else if (msg.toLowerCase().contains("subscription") || msg.toLowerCase().contains("abonnement")) element = "L'abonnement";
            else if (msg.toLowerCase().contains("plan") || msg.toLowerCase().contains("offre")) element = "L'offre";
            else if (msg.toLowerCase().contains("technology") || msg.toLowerCase().contains("service")) element = "Le service";
            
            return buildError(HttpStatus.NOT_FOUND, element + " introuvable", 
                element + " que vous cherchez n'existe pas ou a été supprimé.");
        }

        // Gestion des doublons explicites dans le code
        if (msg.toLowerCase().contains("already exists") || msg.toLowerCase().contains("existe déjà")) {
            return buildError(HttpStatus.CONFLICT, "Doublon détecté", 
                "Une fiche avec ces informations existe déjà.");
        }

        // Gestion des erreurs de disponibilité des offres
        if (msg.contains("pas encore disponible") || msg.contains("a expiré") || msg.contains("désactivée")) {
            return buildError(HttpStatus.BAD_REQUEST, "Offre indisponible", msg);
        }

        // Cas des champs obligatoires
        if (msg.contains("required") || msg.contains("obligatoire")) {
            return buildError(HttpStatus.BAD_REQUEST, "Information manquante", 
                "L'identifiant du client ou le choix d'un service est obligatoire.");
        }
        
        if (msg.contains("Unauthorized")) {
            return buildError(HttpStatus.FORBIDDEN, "Accès refusé", 
                "Vous ne pouvez pas modifier cet élément car il ne vous appartient pas.");
        }

        return buildError(HttpStatus.BAD_REQUEST, "Erreur d'action", 
            msg.isEmpty() ? "L'opération n'a pas pu aboutir." : msg);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgumentException(IllegalArgumentException ex) {
        return buildError(HttpStatus.BAD_REQUEST, "Donnée non acceptée", 
            ex.getMessage());
    }

    // --- ERREUR GÉNÉRIQUE ---

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGenericException(Exception ex) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "Problème technique", 
            "Un souci technique est survenu. Veuillez rafraîchir la page ou réessayer plus tard.");
    }

    // --- UTILITAIRE ---

    private ResponseEntity<Map<String, String>> buildError(HttpStatus status, String error, String message) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", String.valueOf(status.value()));
        body.put("error", error);
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }
}
