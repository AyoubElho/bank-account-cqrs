# Vérification du TP4

Vérification réalisée le **4 décembre 2026** sur cette machine, avec JDK 21 et Docker Engine.

## Compilation et tests automatisés

Commande : `mvn package` avec JDK 21.

**BUILD SUCCESS — 20 tests exécutés, 0 échec, 0 erreur, 0 test ignoré.**

| Suite | Tests | Vérifications |
| --- | ---: | --- |
| `AccountAggregateTest` | 16 | Création/activation, devise, montants invalides, crédit, débit, découvert, retrait du solde exact, reconstruction à partir des événements, suspension, activation et dépassement de capacité |
| `AccountApiTest` | 4 | Cycle REST complet avec projections JPA/H2, validation des entrées, comptes inconnus et conservation des centimes d'un grand montant |

Les résumés Maven sont conservés dans `test-evidence/`.

## Test de la stack finale

Exécution réelle de l'application empaquetée dans Docker, connectée à **PostgreSQL 17.6** et **Axon Server 2024.2.3**, avec sérialisation Jackson et transport gRPC.

Commande : `python3 scripts/smoke_test.py --output smoke-results.json`.

**9 vérifications réussies :**

1. Santé de l'application et document OpenAPI.
2. Création d'un compte et activation automatique.
3. SSE : historique initial, nouveau débit en direct et filtrage des opérations d'un autre compte.
4. Projection du crédit/débit et relevé ordonné.
5. Refus des découverts, montants invalides, devises et statuts non autorisés.
6. Suspension, refus des écritures et réactivation.
7. HTTP 404 pour les comptes inconnus, côté commande et côté lecture.
8. Deux débits concurrents de 100 sur un solde de 150 : un seul accepté, solde final de 50.
9. Aucun changement du solde ni de l'historique après les commandes refusées.

Exemple vérifié : **1 000,00 MAD + 250,50 MAD − 125,25 MAD = 1 125,25 MAD**.

Les identifiants, opérations SSE et réponses du relevé sont conservés dans `smoke-results.json`. Le journal concis est dans `test-evidence/http-sse-smoke-test.txt`.

## Vérification manuelle du navigateur

L'interface a été ouverte dans Brave. Les actions suivantes ont été effectuées et leur résultat observé :

- Création et activation d'un compte avec 1 000,00 MAD.
- Crédit de 250,50 MAD, puis débit de 125,25 MAD.
- Affichage des deux lignes du relevé et du solde de 1 125,25 MAD.
- Connexion SSE et mise à jour des informations après les opérations.
- Suspension du compte ; un crédit est refusé avec « Account must be active ».
- Réactivation du compte.

Une capture du compte vérifié est fournie dans `screenshot.jpg`.

## Persistance et redémarrage

PostgreSQL, Axon Server et l'application ont été arrêtés/redémarrés en conservant leurs volumes. Le relevé persisté a été comparé au relevé enregistré avant le redémarrage.

Le compte a ensuite refusé un débit supérieur au solde et accepté un crédit de 0,01 MAD suivi d'un débit de 0,01 MAD. Cela vérifie que l'agrégat retrouve son solde à partir des événements Axon et continue à traiter les commandes après le redémarrage.

Les projections étant asynchrones, leur rattrapage est attendu avant comparaison. Après un redémarrage simultané, un délai d'environ 25 secondes a été observé pour reprendre le traitement des nouveaux événements. Un contrôle de santé Axon Server a été ajouté à Docker Compose pour attendre sa disponibilité avant le démarrage de l'application.

Un second redémarrage du broker a également été vérifié avec l'application déjà en cours d'exécution : le processeur a repris après son délai de reconnexion progressif, pouvant atteindre une minute. Aucune opération n'a été perdue.

La dernière vérification de persistance et son relevé sont conservés dans `persistence-results.json`.

## Vérification après la passe de design

Le frontend a été empaqueté de nouveau avec Maven : **20 tests réussis**, sans échec ni erreur. La navigation, les couleurs, les lignes de relevé et les états accessibles ont ensuite été vérifiés dans le navigateur.

**10 contrôles du frontend réussis**, conservés dans [test-evidence/frontend-checks.json](test-evidence/frontend-checks.json) : navigation liée à la sélection du compte, création, crédit/débit avec SSE, suspension, réactivation et découvert, affichage tablette, affichage téléphone, défilement du relevé au clavier, activation d'un bouton avec Entrée et accès à Swagger.

Les contrôles responsive ont utilisé des viewports CSS de **768 × 1 024** et **390 × 640**. Les captures peuvent avoir une résolution d'image différente selon l'échelle d'affichage du navigateur. La [galerie de 14 captures](docs/SCREENSHOTS.md) montre les états réellement observés.

Les identifiants HTML, les associations label/champ, les cibles des liens de navigation et la syntaxe JavaScript ont été vérifiés. Les huit couples de couleurs de texte contrôlés ont tous un contraste d'au moins **4,5:1**. Il s'agit de vérifications ciblées ; aucun audit exhaustif d'accessibilité ou test sur tous les navigateurs n'est revendiqué.

## Périmètre

L'implémentation suit les exigences écrites de la consigne Classroom. La vidéo fournie reste une référence du devoir ; elle n'a pas été vérifiée image par image.

Les tests de la stack finale utilisent PostgreSQL et Axon Server réels. Le profil JPA intermédiaire est exercé automatiquement avec H2 ; il n'a pas été exécuté séparément contre une deuxième base PostgreSQL.

Aucun dépôt du devoir ni envoi à l'enseignant n'a été effectué. L'application reste une démonstration locale, avec des identifiants de démonstration et sans audit de sécurité ou test de charge de production.
