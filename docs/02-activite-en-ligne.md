# Lot C : commander, réserver, demander un devis

Branche `dev-backend-business-book`. Business Book n'était qu'un annuaire : on y trouvait une entreprise, puis on l'appelait. Il fait maintenant agir ses visiteurs, en s'appuyant sur Business Core pour exécuter chaque demande. Les deux serveurs restent séparés et se parlent par HTTP.

## Qui fait quoi

| Business Book (`/api`, port 8080) | Business Core (`/v1/platform`, port 8081) |
|---|---|
| Fiche, services, comptes, équipe, notifications | Modèles d'activité, règles, agenda, exécution |
| Cycle de la demande : en attente, acceptée, terminée | Prix calculé, règles appliquées, place réservée, trace |
| Ce que le client et l'entreprise voient | Ce qui a été réellement exécuté |

Le navigateur ne parle jamais à Business Core pour commander : seul le serveur de Business Book le fait, avec une clé partagée. Le contrat entre les deux est décrit dans `docs/architecture/plateforme-business-book.md` du dépôt Business Core.

## Parcours

1. **Le propriétaire ouvre son activité** en choisissant un modèle (boutique, pharmacie, restaurant, salon de beauté, santé, artisanat, autre). Business Core vérifie auprès du kernel que l'entreprise est bien à lui, puis crée son application avec ses opérations et ses horaires. Les services de la fiche sont envoyés aussitôt.
2. **Chaque service reçoit un bouton** : Commander, Réserver, Demander un devis, ou aucun. En automatique, une durée et un prix ferme annoncent un rendez-vous ; sinon c'est la demande habituelle du modèle. Un service sans prix ferme ne se commande pas : il passe en devis si l'activité en fait, sinon il est seulement présenté. Le commerçant peut imposer son choix.
3. **Le client fait sa demande.** Business Core calcule le prix, applique les règles, prend la place. L'entreprise est prévenue.
4. **L'entreprise répond** : accepter, refuser avec un motif, proposer un prix, terminer. Le client est prévenu et peut laisser un avis marqué « client vérifié ».

```
PROCESSING ──► PENDING ──► ACCEPTED ──► COMPLETED
    │             │  ▲          │
    ▼             ▼  │          ▼
  FAILED       QUOTED ─────► CANCELLED        REJECTED depuis PENDING ou QUOTED
```

## Quand Business Core ne répond pas

C'est le cas qui a demandé le plus de soin, parce qu'un réseau coupé ne dit pas si la demande est passée ou non.

- Un **refus** est une réponse : règle non respectée, créneau complet, prix changé. Rien n'a été fait, on le dit au client tout de suite (`EngineRefusal`).
- Un **silence** n'est pas un refus (`EngineUnavailable`). La demande est gardée dans l'état `PROCESSING`, affichée « en cours d'envoi » au client, et invisible pour l'entreprise. Elle est renvoyée toutes les minutes avec le même identifiant : si Business Core l'avait déjà exécutée, il rend le même résultat sans la refaire.
- Au bout de 24 heures, ou si l'heure du rendez-vous est passée, la demande est abandonnée, la place rendue et le client prévenu.
- L'annuaire, la recherche et le tableau de bord continuent de marcher. Un prix modifié pendant la panne est transmis dès le retour.

`EngineReconciler` fait ce travail chaque minute, et ferme aussi les réservations restées sans réponse à l'heure prévue.

## Garanties

| Risque | Réponse |
|---|---|
| Double clic, page rechargée | L'identifiant de la demande est choisi par le navigateur : l'envoyer deux fois donne la même demande |
| Prix différent de celui affiché | Le site joint le prix vu par le client. S'il a changé, la demande est refusée (`PRIX_MODIFIE`) |
| Deux clients sur la dernière place | Business Core tranche : l'un l'obtient, l'autre reçoit `CRENEAU_COMPLET` |
| Deux employés répondent en même temps | Le second reçoit `ORDER_MOVED` et relit la demande |
| Devis modifié pendant que le client accepte | Il accepte un montant précis ; s'il a changé, `QUOTE_CHANGED` |
| Lire ou traiter la demande d'un autre | Réservé à son auteur et à l'équipe de l'entreprise ; toute autre personne reçoit 404 |
| Demandes en rafale | Dix demandes sans réponse au plus par client et par entreprise |
| Fermer ou supprimer en laissant des clients en plan | Refusé tant qu'il reste des demandes ouvertes (`OPEN_ORDERS`) |

## Adresses

**Visiteur** : `GET /api/organizations/{id}/activity`, `…/slots?date=&serviceId=`, `…/applications`.

**Client connecté** : `POST /api/organizations/{id}/orders`, `GET /api/orders/mine`, `GET /api/orders/{id}`, `POST /api/orders/{id}/cancel`, `POST /api/orders/{id}/accept-quote`.

**Équipe** : `GET /api/organizations/{id}/orders` et `…/orders/summary`, `PUT /api/orders/{id}/status`, `PUT /api/orders/{id}/quote`.

**Réglages** (propriétaire et responsables) : `GET /api/activity/templates`, puis sous `/api/organizations/{id}/activity` : `manage`, `manage/traces`, `activate`, `status`, `schedule`, `settings`, `rules`, `sync`, et `DELETE` pour fermer. Ouvrir et fermer reviennent au propriétaire.

Le détail des champs est dans Swagger (`/swagger-ui.html`).

## Réglages du serveur

| Variable | Rôle | Par défaut |
|---|---|---|
| `ENGINE_BASE_URL` | Adresse de Business Core | `http://localhost:8081` |
| `ENGINE_PLATFORM_KEY` | Clé partagée, identique à `BC_PLATFORM_KEY` côté Business Core. Vide : les activités sont indisponibles, l'annuaire marche | vide |
| `ENGINE_RECONCILE_DELAY` | Rythme de la reprise | `PT1M` |
| `APP_TIME_ZONE` | Fuseau des horaires | `Africa/Douala` |

## Base de données

Une migration nouvelle, `db/changelog/v2.0/011-activity-orders.xml` : `organization_activity`, `customer_order`, la colonne `service.order_mode` et le tenant kernel de l'entreprise. Aucune migration existante n'a été modifiée.

## Vérifier

```
./gradlew test                                # 102 tests, dont panne, réponse perdue, double clic, dernière place
node outils/essais/plateforme.js              # 88 vérifications entre les deux vrais serveurs
node outils/essais/plateforme.js --panne      # en plus, Business Core est réellement arrêté puis relancé
```

Les deux dernières commandes se lancent depuis la racine de l'espace de travail, plateforme démarrée. Elles créent leurs propres comptes et suppriment l'entreprise d'essai à la fin.

## Limites connues

- Le paiement se fait sur place. Le paiement en ligne attend une décision : qui reçoit l'argent, l'entreprise ou la plateforme.
- La vente n'est pas transmise au kernel, qui refuse encore les ventes faites au nom d'une application. Chaque demande le dit (`sentToKernel: false`), rien n'est simulé.
- Les horaires valent pour toute l'entreprise, pas agence par agence.
- Renommer l'entreprise ne renomme pas son application dans Business Core.
- Un devis n'expire pas de lui-même.
- Les textes des notifications sont en français.
