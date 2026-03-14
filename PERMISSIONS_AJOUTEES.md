# Permissions ajoutées pour Abonnements et Technologies

## Date: 2026-02-05

### Nouvelles Permissions Ajoutées

#### Permissions pour les Abonnements (Subscriptions)
1. **subscription:read** - Permet de voir les abonnements
2. **subscription:create** - Permet de créer des abonnements
3. **subscription:edit** - Permet de modifier des abonnements
4. **subscription:delete** - Permet de supprimer des abonnements

#### Permissions pour les Technologies
1. **technology:read** - Permet de voir les technologies
2. **technology:create** - Permet de créer des technologies
3. **technology:edit** - Permet de modifier des technologies
4. **technology:delete** - Permet de supprimer des technologies

### Attribution des Permissions par Rôle

#### Rôle ADMIN
L'administrateur a **toutes les permissions** :
- Offres : read, create, edit, delete
- Utilisateurs : read, edit, delete
- Abonnements : read, create, edit, delete
- Technologies : read, create, edit, delete

#### Rôle USER
L'utilisateur standard a les permissions de **lecture uniquement** :
- Offres : read
- Abonnements : read
- Technologies : read

#### Rôle CLIENT
Le client a les mêmes permissions que USER (lecture uniquement) :
- Offres : read
- Abonnements : read
- Technologies : read

### Fichier Modifié
- `DataInitializer.java` - Ajout des nouvelles permissions et mise à jour des rôles

### Comment vérifier les permissions en base de données

Pour vérifier que les permissions ont été correctement créées, vous pouvez exécuter ces requêtes SQL :

```sql
-- Voir toutes les permissions
SELECT * FROM permissions ORDER BY name;

-- Voir les permissions par rôle
SELECT r.name as role_name, p.name as permission_name, p.description
FROM roles r
LEFT JOIN role_permissions rp ON r.id = rp.role_id
LEFT JOIN permissions p ON rp.permission_id = p.id
ORDER BY r.name, p.name;

-- Compter les permissions par rôle
SELECT r.name as role_name, COUNT(p.id) as permission_count
FROM roles r
LEFT JOIN role_permissions rp ON r.id = rp.role_id
LEFT JOIN permissions p ON rp.permission_id = p.id
GROUP BY r.name;
```

### Utilisation dans les Controllers

Pour utiliser ces permissions dans vos controllers, utilisez l'annotation `@PreAuthorize` :

```java
// Exemple pour SubscriptionController
@PreAuthorize("hasAuthority('subscription:read')")
@GetMapping
public ResponseEntity<List<SubscriptionDTO>> getAllSubscriptions() {
    // ...
}

@PreAuthorize("hasAuthority('subscription:create')")
@PostMapping
public ResponseEntity<SubscriptionDTO> createSubscription(@RequestBody SubscriptionDTO dto) {
    // ...
}

@PreAuthorize("hasAuthority('subscription:edit')")
@PutMapping("/{id}")
public ResponseEntity<SubscriptionDTO> updateSubscription(@PathVariable Long id, @RequestBody SubscriptionDTO dto) {
    // ...
}

@PreAuthorize("hasAuthority('subscription:delete')")
@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteSubscription(@PathVariable Long id) {
    // ...
}
```

```java
// Exemple pour TechnologyController
@PreAuthorize("hasAuthority('technology:read')")
@GetMapping
public ResponseEntity<List<TechnologyDTO>> getAllTechnologies() {
    // ...
}

@PreAuthorize("hasAuthority('technology:create')")
@PostMapping
public ResponseEntity<TechnologyDTO> createTechnology(@RequestBody TechnologyDTO dto) {
    // ...
}

@PreAuthorize("hasAuthority('technology:edit')")
@PutMapping("/{id}")
public ResponseEntity<TechnologyDTO> updateTechnology(@PathVariable Long id, @RequestBody TechnologyDTO dto) {
    // ...
}

@PreAuthorize("hasAuthority('technology:delete')")
@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteTechnology(@PathVariable Long id) {
    // ...
}
```

### Prochaines Étapes

1. ✅ Permissions créées dans DataInitializer
2. ⏳ Redémarrage de l'application en cours
3. ⏳ Vérifier que les permissions sont bien en base de données
4. 📝 Ajouter les annotations @PreAuthorize dans les controllers si nécessaire
