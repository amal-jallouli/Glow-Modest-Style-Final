# Catalog Service – exemples HTTP
Base URL : `http://localhost:8082`
- `GET /api/v1/products` : tous les produits
- `GET /api/v1/products/1` : un produit
- `POST /api/v1/products` : créer
- `PUT /api/v1/products/1` : modifier
- `DELETE /api/v1/products/1` : supprimer
- `GET /api/v1/products/search?category=Hijab&minPrice=10&maxPrice=50&available=true` : filtrer
Exemple JSON : `{"name":"Hijab satin","category":"Hijab","brand":"Modest Chic","price":35.5,"description":"Hijab doux","available":true}`
