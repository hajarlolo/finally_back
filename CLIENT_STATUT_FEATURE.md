# Feature: Attribut Statut pour les Clients

## Description
Ajout d'un attribut `statut` (Boolean) à l'entité Client permettant de désactiver des clients. Les clients désactivés ne sont pas affichés lors de l'ajout d'un abonnement.

## Modifications effectuées

### 1. Entité Client (`Client.java`)
- Ajout de l'attribut `statut` (Boolean) avec valeur par défaut `true`
- Configuration en tant que colonne non nullable en base de données

```java
@Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT TRUE")
private Boolean statut = true;
```

### 2. DTO Client (`ClientDTO.java`)
- Ajout du champ `statut` dans le DTO
- Mise à jour de la méthode `from()` pour inclure le statut

### 3. Repository (`ClientRepository.java`)
- Ajout de la méthode `findByStatutTrue()` pour récupérer uniquement les clients actifs

### 4. Service (`ClientService.java` et `ClientServiceImpl.java`)
- Ajout de la méthode `getActiveClients()` pour récupérer les clients actifs
- Mise à jour de `createClient()` pour initialiser le statut (par défaut `true`)
- Mise à jour de `updateClient()` pour permettre la modification du statut

### 5. Controller (`ClientController.java`)
- Ajout de l'endpoint `GET /api/clients/active` pour récupérer les clients actifs

## Utilisation

### Récupérer tous les clients (actifs et inactifs)
```
GET /api/clients
```

### Récupérer uniquement les clients actifs
```
GET /api/clients/active
```
**Utilisez cet endpoint lors de l'ajout d'un abonnement pour n'afficher que les clients actifs.**

### Créer un client
```
POST /api/clients
{
  "nom": "Client Example",
  "email": "client@example.com",
  "statut": true  // Optionnel, par défaut true
}
```

### Désactiver un client
```
PUT /api/clients/{id}
{
  "nom": "Client Example",
  "email": "client@example.com",
  "statut": false  // Met le client en inactif
}
```

### Réactiver un client
```
PUT /api/clients/{id}
{
  "nom": "Client Example",
  "email": "client@example.com",
  "statut": true  // Réactive le client
}
```

## Migration de base de données
Après déploiement, la colonne `statut` sera ajoutée à la table `clients`. Les clients existants auront automatiquement `statut = true` grâce à la valeur par défaut.

## Notes importantes
- Le statut `true` = client actif
- Le statut `false` = client désactivé
- Lors de l'ajout d'un abonnement, utilisez l'endpoint `/api/clients/active` pour ne lister que les clients actifs
- La suppression physique des clients reste possible mais la désactivation est recommandée pour préserver l'historique
