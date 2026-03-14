package com.geston_abonnement.backend.thread;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.geston_abonnement.backend.model.dto.TechnologyNotificationDTO;
import lombok.extern.slf4j.Slf4j;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Thread pour envoyer les informations du client à l'API d'une technologie
 */
@Slf4j
public class TechnologyNotificationThread implements Runnable {
    
    private final String apiUrl;
    private final TechnologyNotificationDTO notificationData;
    private final ObjectMapper objectMapper;
    
    public TechnologyNotificationThread(String apiUrl, TechnologyNotificationDTO notificationData) {
        this.apiUrl = apiUrl;
        this.notificationData = notificationData;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.findAndRegisterModules(); // Pour supporter LocalDate, etc.
    }
    
    @Override
    public void run() {
        if (apiUrl == null || apiUrl.trim().isEmpty()) {
            log.warn("API URL is null or empty for technology {}. Skipping notification.", 
                    notificationData.getTechnology() != null ? notificationData.getTechnology().getName() : "unknown");
            return;
        }
        
        try {
            log.info("Sending notification to technology API: {} for client: {}", 
                    apiUrl, notificationData.getClient().getName());
            
            // Convertir le DTO en JSON
            String jsonBody = objectMapper.writeValueAsString(notificationData);
            
            // Créer le client HTTP
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            
            // Créer la requête POST
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
            
            // Envoyer la requête
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            // Vérifier le code de réponse
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("Successfully sent notification to {} - Status: {}", 
                        apiUrl, response.statusCode());
                log.debug("Response body: {}", response.body());
            } else {
                log.error("Failed to send notification to {} - Status: {}, Response: {}", 
                        apiUrl, response.statusCode(), response.body());
            }
            
        } catch (Exception e) {
            log.error("Error sending notification to API: {} for client: {}", 
                    apiUrl, notificationData.getClient() != null ? notificationData.getClient().getName() : "unknown", e);
        }
    }
}
