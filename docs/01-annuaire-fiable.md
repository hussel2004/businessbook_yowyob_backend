# Lot A : un annuaire fiable

Branche `dev-backend-business-book`. Avant de relier Business Book à Business Core, il fallait que l'annuaire lui-même soit sûr et que ses écrans d'administration affichent la vérité. Ce document dit ce qui a changé, comment s'en servir et comment le vérifier.

## Ce qui ne marchait pas

| Constat de départ | Conséquence |
|---|---|
| Aucune écriture ne vérifiait à qui appartenait l'objet | Un simple client connecté pouvait changer le prix d'un service, lire les messages ou supprimer la promotion d'une autre entreprise |
| `/api/admin/verifications` ouvert à tout compte connecté | Les pièces justificatives des entreprises étaient lisibles |
| Un objet neuf partait en mise à jour et non en création | Avis, documents, récompenses, abonnements et invitations semblaient enregistrés mais ne l'étaient pas |
| Chiffres d'administration écrits en dur, suspension sans effet | L'administrateur ne pilotait rien |
| Une publicité pouvait être créée active sans payer | Diffusion gratuite |
| Les membres d'équipe existaient en base, sans droits ni acceptation | Le propriétaire travaillait seul |
| Sans Redis, plus aucune limite de requêtes, et la connexion n'était jamais limitée | Essais de mots de passe en série possibles |

## Ce qui a changé

### Droits
- `OrganizationAccessFilter` est la garde unique. Sa table `REGLES` se lit de haut en bas : pour chaque adresse, elle dit à quelle entreprise appartient l'objet et quel droit il faut. Une écriture sous `/api/organizations/{id}/…` est refusée par défaut, donc une route ajoutée plus tard est protégée sans y penser.
- Quatre droits : `TRAITER` (tout membre : messages, commandes), `EDITER` (responsable), `GERER_EQUIPE` (administrateur de l'entreprise), `PROPRIETAIRE`.
- Un compte suspendu peut lire mais plus rien écrire. Il voit le motif.
- Un lien `javascript:` est refusé pour le site web, une publicité ou un justificatif (`WebLinks`).

### Enregistrement
- `UpsertR2dbcRepository` : si l'objet n'existe pas encore, il est créé ; sinon il est mis à jour.
- Un utilisateur a un seul profil (`actor`), garanti par la base même si deux requêtes arrivent ensemble. Son nom et son e-mail sont repris du kernel et du formulaire d'inscription.

### Équipe
`POST /api/organizations/{id}/members/invite {email, role}` avec le rôle `ADMIN`, `MANAGER` ou `STAFF`. La personne doit s'être connectée au moins une fois. Elle voit l'invitation dans `GET /api/invitations` et n'a aucun droit avant de l'accepter.

### Administration
Chiffres calculés en base, suspension et réactivation avec motif, vérification, mise en avant pour une durée, traitement des signalements (supprimer, avertir, classer). Une entreprise suspendue disparaît de la recherche et de la publicité.

### Audience
Une vue par événement, un visiteur compté une fois par jour et par session, clics par type (téléphone, site, WhatsApp, e-mail, itinéraire, partage), apparitions dans la recherche.

### Notifications
Toute l'équipe est prévenue d'un message, d'un avis ou d'une suggestion. Le client est prévenu d'une réponse.

### Publicité
Une campagne n'existe que par un paiement (`/ads/checkout` puis `/ads/confirm`). Une campagne non payée ne peut pas être relancée.

### Limite de requêtes
Par minute et par adresse IP : 600 requêtes, 120 recherches, 30 envois sur la connexion. Réglable par `RATE_LIMIT_API`, `RATE_LIMIT_SEARCH`, `RATE_LIMIT_LOGIN`. Sans Redis, le décompte continue en mémoire.

## Base de données

Une seule migration nouvelle, `db/changelog/v2.0/010-directory-foundations.xml` : motif de suspension, e-mail du profil, nom saisi à l'inscription, unicité du profil. Aucune migration existante n'a été modifiée.

## Vérifier

```
./gradlew test                       # 81 tests, base businessbook_test sur le port 5433
node outils/essais/annuaire.js       # depuis la racine de l'espace de travail, application lancée
```

`OrganizationAccessFilterIT` parcourt toutes les routes d'écriture de l'application : si une nouvelle route n'est ni gardée ni déclarée volontairement ouverte, le test échoue et la nomme.

## Limites connues

- Le paquet `domain.user` (sauf `AccountType`) date de l'ancienne connexion locale et ne sert plus. Il est laissé en place pour ne pas grossir ce lot.
- `KernelSyncService.relaxTenantApprovalRequirements` assouplit les réglages d'approbation du kernel à la création d'une entreprise. Ce choix existait déjà, il est à revoir avec l'équipe du kernel avant une mise en production.
- Le premier élément de `X-Forwarded-For` sert d'adresse du client : en production, le proxy placé devant doit écraser cet en-tête.
