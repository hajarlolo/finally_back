# Feature: Notification Automatique aux APIs des Technologies

## Description
Lors de l'ajout d'un abonnement, le système envoie automatiquement les informations du client et de l'abonnement aux APIs de toutes les technologies associées aux plans de l'abonnement, via des threads asynchrones.

## Architecture

### 1. DTO de Notification (`TechnologyNotificationDTO.java`)
Contient toutes les informations à envoyer aux APIs des technologies :
- **Informations du client** : ID, nom, email, téléphone, adresse, secteur
- **Informations de l'abonnement** : ID, dates de début/fin, statut
- **Informations du plan** : ID, nom, description, prix, durée, nombre d'utilisateurs, type
- **Informations de l'offre** : dates de début/fin des bénéfices
- **Informations de la technologie** : ID, nom, catégorie

### 2. Thread d'Envoi (`TechnologyNotificationThread.java`)
- Implémente `Runnable` pour exécution asynchrone
- Utilise `HttpClient` Java 11+ pour envoyer des requêtes HTTP POST
- Format JSON pour les données envoyées
- Timeout de 30 secondes pour la requête
- Gestion complète des erreurs avec logs détaillés
- Ne bloque pas l'exécution principale

### 3. Service de Notification (`TechnologyNotificationService.java`)
- Gère l'envoi asynchrone via un `ExecutorService` avec pool de 5 threads
- Parcourt toutes les offres d'un abonnement
- Pour chaque plan, récupère la technologie et son URL API
- Crée un thread d'envoi pour chaque technologie
- Logs détaillés de toutes les opérations

### 4. Intégration dans `SubscriptionServiceImpl.java`
- Appel automatique après la création d'un abonnement
- Exécution asynchrone pour ne pas ralentir la création
- Gestion des erreurs sans bloquer la transaction principale

## Flux d'Exécution

```
1. Utilisateur crée un abonnement via API
   ↓
2. SubscriptionService.createSubscription() sauvegarde l'abonnement
   ↓
3. TechnologyNotificationService.notifyTechnologies() est appelé
   ↓
4. Pour chaque plan/technologie de l'abonnement :
   a. Vérification de l'URL API de la technologie
   b. Construction du TechnologyNotificationDTO
   c. Création d'un TechnologyNotificationThread
   d. Soumission au ExecutorService (thread pool)
   ↓
5. Chaque thread envoie une requête HTTP POST indépendamment
   ↓
6. Logs des succès/échecs
```

## Configuration Requise

### URL API des Technologies
Chaque technologie doit avoir son URL API configurée dans la base de données :

```sql
UPDATE technologies 
SET api_url = 'https://example.com/api/client-notification' 
WHERE id = 1;
```

### Format de la Requête Envoyée

**Méthode** : `POST`

**Headers** :
- `Content-Type: application/json`
- `Accept: application/json`

**Body** (exemple JSON) :
```json
{
  "subscription": {
    "startDate": "2026-02-24",
    "endDate": "2027-02-24"
  },
  "client": {
    "name": "Fatima Zahra",
    "email": "fatima.zahra@gmail.com"
  },
  "plan": {
    "name": "Plan Basique",
    "type": "Test",
    "price": 10000,
    "durationDays": 30,
    "nbUser": 5
  },
  "technology": {
    "name": "Angular"
  }
}
```

## Logs et Monitoring

### Logs de Succès
```
INFO  - Sending notification to technology API: https://api.example.com for client: Entreprise ABC
INFO  - Successfully sent notification to https://api.example.com - Status: 200
```

### Logs d'Erreur
```
WARN  - No API URL configured for technology: CRM System (ID: 1)
ERROR - Failed to send notification to https://api.example.com - Status: 404, Response: Not found
ERROR - Error sending notification to API: https://api.example.com for client: Entreprise ABC
```

## Comportement en Cas d'Erreur

- Si l'URL API n'est pas configurée → Skip avec warning
- Si l'envoi échoue → Log d'erreur mais pas d'interruption
- La création de l'abonnement n'est jamais bloquée par les notifications
- Les threads d'envoi sont indépendants et n'affectent pas les performances

## Avantages

1. **Asynchrone** : N'impacte pas la performance de création d'abonnement
2. **Pool de threads** : Limite à 5 threads simultanés pour éviter la surcharge
3. **Résilient** : Les échecs d'envoi ne bloquent pas le système
4. **Flexible** : Chaque technologie peut avoir sa propre URL API
5. **Tracé** : Logs détaillés pour le debugging et le monitoring
6. **Multiple technologies** : Supporte plusieurs plans/technologies par abonnement

## Exemple d'Utilisation

### Créer un abonnement (déclenchera automatiquement les notifications)
```
POST /api/subscriptions
{
  "clientId": 1,
  "startDate": "2026-02-24",
  "plans": [
    { "id": 1 },
    { "id": 2 }
  ]
}
```

### Les APIs des technologies configurées recevront automatiquement :
- Une notification pour le plan 1 → Technology 1 API
- Une notification pour le plan 2 → Technology 2 API

## Migration/Configuration

1. Ajouter la colonne `api_url` à la table `technologies` (déjà existante)
2. Configurer les URLs API pour chaque technologie
3. S'assurer que les APIs cibles acceptent les requêtes POST avec JSON
4. Vérifier les logs après création d'abonnements

## API Cible - Exemple d'Implémentation

Les APIs des technologies doivent implémenter un endpoint qui :
- Accepte POST avec Content-Type: application/json
- Reçoit le TechnologyNotificationDTO
- Retourne un status 2xx en cas de succès
- Traite les informations du client selon leurs besoins

Exemple de contrôleur côté technologie :
```java
@PostMapping("/api/client-notification")
public ResponseEntity<String> receiveClientNotification(
    @RequestBody TechnologyNotificationDTO notification) {
    // Traiter les informations du client
    // Créer un compte, activer l'accès, etc.
    return ResponseEntity.ok("Notification received");
}
```
