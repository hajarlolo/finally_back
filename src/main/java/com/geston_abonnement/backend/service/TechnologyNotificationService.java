package com.geston_abonnement.backend.service;

import com.geston_abonnement.backend.model.dto.TechnologyNotificationDTO;
import com.geston_abonnement.backend.model.entity.Client;
import com.geston_abonnement.backend.model.entity.Subscription;
import com.geston_abonnement.backend.model.entity.SubscriptionOffer;
import com.geston_abonnement.backend.model.entity.SubscriptionPlan;
import com.geston_abonnement.backend.model.entity.Technology;
import com.geston_abonnement.backend.thread.TechnologyNotificationThread;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service pour gérer l'envoi asynchrone des notifications aux APIs des
 * technologies
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TechnologyNotificationService {

        private final ExecutorService executorService = Executors.newFixedThreadPool(5);

        /**
         * Envoie les informations du client et de l'abonnement aux APIs de toutes les
         * technologies
         * associées aux plans de l'abonnement
         * 
         * @param subscription L'abonnement créé
         */
        private String generateUsername(String clientName) {
                if (clientName == null || clientName.trim().isEmpty()) {
                        return "admin";
                }

                String firstWord = clientName.trim().split("\\s+")[0];

                return "admin." + firstWord.toLowerCase();
        }

        public void notifyTechnologies(Subscription subscription) {
                log.info("Starting technology notification process for subscription ID: {}", subscription.getId());

                Client client = subscription.getClient();

                if (subscription.getOffers() == null || subscription.getOffers().isEmpty()) {
                        log.warn("No offers found for subscription ID: {}", subscription.getId());
                        return;
                }

                // Pour chaque offre dans l'abonnement
                for (SubscriptionOffer offer : subscription.getOffers()) {
                        SubscriptionPlan plan = offer.getPlan();
                        Technology technology = plan.getTechnology();

                        // Vérifier si l'URL API est disponible
                        if (technology.getApiUrl() == null || technology.getApiUrl().trim().isEmpty()) {
                                log.warn("No API URL configured for technology: {} (ID: {})",
                                                technology.getNom(), technology.getId());
                                continue;
                        }

                        String username = generateUsername(client.getNom());
                        TechnologyNotificationDTO notificationDTO = TechnologyNotificationDTO.builder()
                                        .client(TechnologyNotificationDTO.ClientInfo.builder()
                                                        .name(client.getNom())
                                                        .technology(technology.getNom())
                                                        .adminUser(TechnologyNotificationDTO.AdminUser.builder()
                                                                        .username(username)
                                                                        .fullName(client.getNom()) // ou autre champ si
                                                                                                   // tu veux
                                                                        .email(client.getEmail())
                                                                        .password("$2a$10$bBnxS6s/QIMBcEdM5WwHJO6gMzgreB455LlTO0hEiad2tWqVQK5GG") // inchangé
                                                                        .build())
                                                        .build())

                                        .subscription(TechnologyNotificationDTO.SubscriptionInfo.builder()
                                                        .startDate(offer.getBenefitStartDate())
                                                        .endDate(offer.getBenefitEndDate())
                                                        .status("ACTIVE")
                                                        .build())

                                        .build();

                        // Créer et lancer le thread pour envoyer la notification
                        TechnologyNotificationThread thread = new TechnologyNotificationThread(
                                        technology.getApiUrl(),
                                        notificationDTO);

                        // Exécuter dans un thread pool pour éviter de bloquer
                        executorService.submit(thread);

                        log.info("Queued notification for technology: {} at URL: {}",
                                        technology.getNom(), technology.getApiUrl());
                }

                log.info("Technology notification process completed for subscription ID: {}", subscription.getId());
        }

        /**
         * Fermer proprement l'executor service lors de l'arrêt de l'application
         */
        public void shutdown() {
                log.info("Shutting down TechnologyNotificationService executor");
                executorService.shutdown();
        }
}
