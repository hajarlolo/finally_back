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
        this.objectMapper.findAndRegisterModules(); // Support LocalDate
    }
    
    @Override
    public void run() {
        if (apiUrl == null || apiUrl.trim().isEmpty()) {
            log.warn("API URL is null or empty for technology {}. Skipping notification.", 
                    notificationData.getClient() != null ? notificationData.getClient().getTechnology() : "unknown");
            return;
        }
        
        try {
            log.info("Sending notification to technology API: {} for client: {}", 
                    apiUrl, notificationData.getClient().getName());
            
            // Convertir le DTO en JSON
            String jsonBody = objectMapper.writeValueAsString(notificationData);
            
            log.debug("JSON envoyé: {}", jsonBody); // 🔥 utile pour debug
            
            // Client HTTP
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();
            
            // Requête POST
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(apiUrl))
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .timeout(Duration.ofSeconds(30))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
            
            // Envoi
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            
            // Résultat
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
                    apiUrl,
                    notificationData.getClient() != null ? notificationData.getClient().getName() : "unknown",
                    e);
        }
    }
}