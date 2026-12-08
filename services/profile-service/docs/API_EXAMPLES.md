
# Profile Service – exemples Postman

Base URL : `http://localhost:8081`

### 1. Créer un profil

`POST /api/profiles` – Body JSON :

```json
{
  "fullName": "Amina Ben Ali",
  "email": "amina@example.com",
  "stylePreference": "Casual",
  "favoriteColors": "Black, Beige",
  "budget": 150.00
}
```

Réponse attendue : `201 Created`. Noter l'`id` retourné.

### 2. Lister les profils

`GET /api/profiles` – Réponse attendue : `200 OK`.

### 3. Consulter un profil

`GET /api/profiles/1` – Remplacer `1` par l'ID retourné par la création.

### 4. Modifier les préférences

`PUT /api/profiles/1` – Body JSON :

```json
{
  "fullName": "Amina Ben Ali",
  "email": "amina@example.com",
  "stylePreference": "Elegant",
  "favoriteColors": "Beige, White",
  "budget": 200.00
}
```

Réponse attendue : `200 OK`.

### 5. Tester une validation invalide

`POST /api/profiles` avec `email` égal à `amina-email` ou un `budget` négatif. Réponse attendue : `400 Bad Request`.

### 6. Supprimer un profil

`DELETE /api/profiles/1` – Réponse attendue : `204 No Content`.
