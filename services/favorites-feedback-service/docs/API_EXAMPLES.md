# Favorites & Feedback – exemples HTTP
Base URL : `http://localhost:8083`
- `GET /api/v1/users/10/favorites` : favoris d'une utilisatrice
- `POST /api/v1/favorites` : ajouter un favori
- `DELETE /api/v1/users/10/favorites/25` : retirer un favori
- `GET /api/v1/products/25/feedback` : avis d'un produit
- `GET /api/v1/users/10/feedback` : avis d'une utilisatrice
- `POST /api/v1/feedback` : ajouter un avis
- `PUT /api/v1/feedback/3` : modifier un avis
- `DELETE /api/v1/feedback/3` : supprimer un avis
JSON favori : `{"userId":10,"productId":25}`
JSON avis : `{"userId":10,"productId":25,"rating":5,"comment":"Très bonne qualité"}`
La note doit être comprise entre 1 et 5.
