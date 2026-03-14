# Guide d'utilisation - Gestion des Utilisateurs et Rôles

## Vue d'ensemble

Ce guide explique comment créer des rôles et des utilisateurs en tant qu'administrateur dans votre application de gestion d'abonnements.

## Prérequis

1. Vous devez être authentifié en tant qu'**ADMIN**
2. Vous devez avoir un token JWT valide dans l'en-tête `Authorization: Bearer <token>`
3. Les rôles doivent exister dans la base de données avant de créer des utilisateurs

## 1. Gestion des Rôles

### 1.1 Lister tous les rôles disponibles

**Endpoint:** `GET /api/roles`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
```

**Réponse:**
```json
[
  {
    "id": 1,
    "name": "ADMIN",
    "permissions": [...]
  },
  {
    "id": 2,
    "name": "USER",
    "permissions": [...]
  }
]
```

### 1.2 Créer un nouveau rôle

**Endpoint:** `POST /api/roles`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
Content-Type: application/json
```

**Body:**
```json
{
  "name": "MANAGER",
  "permissions": ["READ_USERS", "UPDATE_USERS"]
}
```

**Réponse:**
```json
{
  "id": 3,
  "name": "MANAGER",
  "permissions": [...]
}
```

### 1.3 Modifier un rôle existant

**Endpoint:** `PUT /api/roles/{id}`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
Content-Type: application/json
```

**Body:**
```json
{
  "name": "MANAGER_UPDATED",
  "permissions": ["READ_USERS", "UPDATE_USERS", "DELETE_USERS"]
}
```

### 1.4 Supprimer un rôle

**Endpoint:** `DELETE /api/roles/{id}`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
```

## 2. Gestion des Utilisateurs

### 2.1 Lister tous les utilisateurs

**Endpoint:** `GET /api/users`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
```

**Réponse:**
```json
[
  {
    "id": 1,
    "email": "admin@example.com",
    "firstName": "Admin",
    "lastName": "User",
    "phone": "+1234567890",
    "emailVerified": true,
    "createdAt": "2026-02-05T09:00:00",
    "photo": null
  }
]
```

### 2.2 Créer un nouvel utilisateur

**Endpoint:** `POST /api/users`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
Content-Type: application/json
```

**Body (avec roleId spécifié):**
```json
{
  "email": "nouveau.user@example.com",
  "password": "motdepasse123",
  "firstName": "Nouveau",
  "lastName": "Utilisateur",
  "phone": "+1234567890",
  "roleId": 2
}
```

**Body (sans roleId - utilise USER par défaut):**
```json
{
  "email": "nouveau.user@example.com",
  "password": "motdepasse123",
  "firstName": "Nouveau",
  "lastName": "Utilisateur",
  "phone": "+1234567890"
}
```

**Réponse:**
```json
{
  "id": 5,
  "email": "nouveau.user@example.com",
  "firstName": "Nouveau",
  "lastName": "Utilisateur",
  "phone": "+1234567890",
  "emailVerified": false,
  "createdAt": "2026-02-05T09:30:00",
  "photo": null
}
```

### 2.3 Obtenir les détails d'un utilisateur

**Endpoint:** `GET /api/users/{id}`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
```

### 2.4 Modifier un utilisateur

**Endpoint:** `PUT /api/users/{id}`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
Content-Type: application/json
```

**Body:**
```json
{
  "email": "email.modifie@example.com",
  "firstName": "Prénom Modifié",
  "lastName": "Nom Modifié",
  "phone": "+9876543210",
  "photo": "base64_encoded_image"
}
```

### 2.5 Supprimer un utilisateur

**Endpoint:** `DELETE /api/users/{id}`

**Headers:**
```
Authorization: Bearer <votre_token_jwt>
```

## 3. Workflow Complet

### Scénario: Créer un nouvel utilisateur avec le rôle ADMIN

1. **Étape 1:** Lister les rôles disponibles
   ```
   GET /api/roles
   ```
   Notez l'ID du rôle "ADMIN" (par exemple: `1`)

2. **Étape 2:** Créer l'utilisateur avec le roleId
   ```
   POST /api/users
   Body:
   {
     "email": "nouvel.admin@example.com",
     "password": "SecurePass123!",
     "firstName": "Nouvel",
     "lastName": "Admin",
     "phone": "+1234567890",
     "roleId": 1
   }
   ```

3. **Étape 3:** Vérifier la création
   ```
   GET /api/users
   ```

## 4. Points Importants

### 4.1 Structure de la base de données

- La table `users` contient une colonne `role_id` qui est une **clé étrangère** vers la table `roles`
- Le champ `role` dans `RegisterRequest` a été remplacé par `roleId` (Long)
- Si `roleId` n'est pas fourni lors de la création, le rôle "USER" est assigné par défaut

### 4.2 Sécurité

- Tous les endpoints de gestion des rôles et utilisateurs nécessitent le rôle **ADMIN**
- Les mots de passe sont automatiquement encodés avec BCrypt
- Les tokens JWT doivent être inclus dans toutes les requêtes

### 4.3 Validation

- L'email doit être valide et unique
- Le mot de passe doit contenir au moins 6 caractères
- Le roleId doit exister dans la base de données

## 5. Gestion des Erreurs

### Erreurs courantes:

**Role not found with ID: X**
- Le roleId fourni n'existe pas dans la base de données
- Solution: Vérifiez les rôles disponibles avec `GET /api/roles`

**Email already exists**
- Un utilisateur avec cet email existe déjà
- Solution: Utilisez un email différent

**Default USER role not found in database**
- Le rôle "USER" n'existe pas dans la base de données
- Solution: Créez le rôle "USER" avec `POST /api/roles`

**403 Forbidden**
- Vous n'avez pas les permissions ADMIN
- Solution: Connectez-vous avec un compte administrateur

## 6. Exemple avec cURL

### Créer un rôle:
```bash
curl -X POST http://localhost:8080/api/roles \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "MANAGER",
    "permissions": ["READ_USERS"]
  }'
```

### Créer un utilisateur:
```bash
curl -X POST http://localhost:8080/api/users \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password123",
    "firstName": "John",
    "lastName": "Doe",
    "phone": "+1234567890",
    "roleId": 2
  }'
```

## 7. Accès Swagger UI

Vous pouvez également tester tous ces endpoints via Swagger UI:
- URL: `http://localhost:8080/swagger-ui.html`
- Cliquez sur "Authorize" et entrez votre token JWT
- Testez les endpoints directement depuis l'interface
