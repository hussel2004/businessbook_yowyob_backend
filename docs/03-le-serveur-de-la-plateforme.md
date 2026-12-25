# Lot D, côté serveur : ce qu'il fallait au nouveau site

Branche `dev-backend-business-book`. Le site Business Book devient la plateforme maîtresse. En réécrivant ses écrans, chaque appel au serveur a été relu et essayé : ce document dit ce qui a été ajouté, ce qui était faux et ce qui a disparu.

**À déployer avec le site de la même branche.** Des routes et des champs ont changé des deux côtés, et les photos des catégories ont changé d'extension.

## Failles fermées

| Constat | Correction |
|---|---|
| Les pièces officielles déposées pour la vérification étaient lisibles par toute personne ayant leur adresse, et pouvaient partir chez Cloudinary | Lecture réservée à l'entreprise et à l'administration, jamais mises en cache, toujours confiées au kernel |
| N'importe quel compte connecté pouvait supprimer un fichier par son nom | La route `DELETE /api/uploads/…` n'existe plus |
| Une page HTML ou une image SVG envoyée au site pouvait y exécuter un script | Seuls JPG, PNG, GIF, WebP, AVIF et PDF sont acceptés, et le PDF est refusé là où il faut une image |
| Un même paiement pouvait activer deux abonnements ou deux publicités | Un ordre de paiement ne sert qu'une fois, garanti même si deux confirmations arrivent ensemble |
| « Mot de passe oublié » disait si une adresse avait un compte | La réponse est la même dans tous les cas. Seule une panne se voit |
| Le texte technique d'une erreur de base de données arrivait à l'écran | Message lisible au client, détail dans le journal du serveur |
| Les brouillons d'articles et de promotions étaient lisibles par leur adresse | Réservés à l'équipe de l'entreprise |
| Toute personne connectée pouvait épuiser une promotion limitée | Seule l'entreprise note une utilisation (`redeem`) |
| L'ordre des photos d'une entreprise se changeait depuis une autre | La propriété de chaque photo est vérifiée |

## Ce qui a été ajouté

### Trouver une entreprise qui vend en ligne
- `GET /api/organizations/search?online=true` et le même filtre sur la carte (`/api/agencies/search`, avec `verified`). Une entreprise en pause n'y est pas.
- Chaque fiche rendue porte `acceptsOrders`.
- `featured=true` ne montre que les mises en avant en cours : un Boost payé ou une décision de l'administration, tant qu'ils n'ont pas expiré.
- La ville et les mots cherchés ignorent accents et majuscules.
- Une catégorie comprend ses sous-catégories, dans la recherche, la carte, les promotions et les nombres affichés.

### Payer
- `GET /api/organizations/{id}/boost` rend `paymentOrderId` tant que le paiement attend, pour que le site le confirme au retour du client, et `activeUntil`, la fin de ce qui est déjà payé.
- Renouveler un Boost en cours ajoute les jours, il ne les efface plus.
- `GET /api/ads/slot/{emplacement}` donne la publicité d'un emplacement et compte son affichage. S'il n'y en a pas : 204, et le site n'affiche rien.

### Articles et promotions
- Une lecture par ouverture d'article, `hasLiked` exact pour la personne connectée.
- Une promotion sans titre, finie avant d'avoir commencé ou à 150 % est refusée, avec la raison.

### Catégories
Deux niveaux au plus. Une sous-catégorie peut remonter au premier niveau. Une catégorie qui en contient d'autres ne se supprime pas (409).

## Comptes

- `KernelAuthService` est le seul endroit qui parle au kernel pour la connexion. Il ne laisse sortir que deux codes à lui : `KERNEL_UNAVAILABLE` (panne, 503) et `KERNEL_REFUSED` ; les codes du kernel comme `EMAIL_NOT_VERIFIED` passent tels quels.
- Le choix « trouver et commander » ou « faire connaître mon entreprise » fait à l'inscription est gardé (migration 012).
- Il n'y a plus d'étape pour « devenir commerçant » : inscrire sa première entreprise suffit.

## Routes et champs retirés

`POST /auth/identify`, `/auth/password-reset/issue`, `/auth/logout`, `/actors/me/avatar`, `/actors/me/become-business-owner`, `GET /public/ads/random`, `DELETE /uploads/{categorie}/{fichier}`. Les réponses de `/auth/*` ne sont plus enveloppées dans `{success, data}`. `emailVerified` disparaît de `/auth/me` : le kernel refuse déjà d'ouvrir la session d'une adresse non confirmée.

## Base de données

- `012-signup-account-type.xml` : type de compte choisi à l'inscription.
- `013-category-images-to-webp.xml` : photos des catégories livrées avec le site, de 11 Mo à 750 Ko.

Aucune migration existante n'a été modifiée. La prochaine porte le numéro 014.

## Limites

- Fichiers de 10 Mo au plus ; au-delà, 413 `FILE_TOO_LARGE`.
- Une session du kernel dure 15 minutes et ne se renouvelle pas : le site prévient et ramène la personne où elle était après une nouvelle connexion.
- Un paiement est confirmé quand la personne revient sur la page Boost ou Publicités, même des jours plus tard. L'avertissement automatique que le kernel sait envoyer n'est pas encore branché : sans ce retour, un paiement accepté n'active rien.

## Vérifier

```
./gradlew test                          # 119 tests, base businessbook_test sur le port 5433
node outils/essais/annuaire.js          # 60 vérifications en vrai, application lancée
node outils/essais/plateforme.js        # 86 vérifications, avec Business Core
```
