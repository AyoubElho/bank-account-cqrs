# Interface bancaire : audit et direction

## Direction validée

- **Produit :** un espace pour gérer les comptes bancaires et consulter leurs opérations.
- **Caractère :** calme, précis, responsable.
- **Univers :** un registre bancaire ; des surfaces blanc cassé, du texte couleur encre et un bleu de stylo pour les actions.
- **Moments :** le solde disponible et les montants du relevé portent la hiérarchie visuelle.
- **Signature :** des lignes de registre numérotées selon la séquence réelle des événements, avec des montants signés et alignés.

Le travail est une passe de finition de l'interface existante. Les fonctions et l'ordre des sections sont conservés : ouverture de compte, liste des comptes, aperçu du compte, relevé.

## Audit avant modification

| Observation | Emplacement | Correction |
| --- | --- | --- |
| Libellé en capitales avec espacement important | En-tête `.tag` | Casse normale et suivi normal |
| En-tête visuellement plus fort que les données | `header` | Navigation claire vers les sections existantes, titre de 20 px et lien API secondaire |
| Espacements isolés de 10, 14, 18, 22 et 26 px | Formulaires et panneaux | Rythme de 4 px, panneaux de 24 px, champs de 44 px |
| Identifiant et solde mélangés dans une seule chaîne | `.account-choice` | Colonnes distinctes et chiffres alignés à droite |
| Chiffres sans alignement tabulaire | Solde et relevé | `font-variant-numeric: tabular-nums` |
| En-têtes du tableau en capitales | `th` | Casse normale et graisse 400 |
| Titres et chiffres trop gras | Titres et `.balance` | Graisses 400 et 500 ; hiérarchie par taille |
| Détails techniques dans la zone d'action | Légendes et pied de page | Consignes courtes, contexte technique discret en pied de page et dans le README |
| Statuts et liste de comptes très colorés | `.badge`, lignes sélectionnées | Indicateurs sémantiques discrets et sélection par surface légère |
| Tableau sans indication de défilement sur petit écran | Relevé | Région accessible au clavier et consigne de défilement horizontal |

## Les neuf passes

| Passe | Application |
| --- | --- |
| Espacement | Grille de 4 px, espacement principal de 32 px, panneaux de 24 px, champs de 44 px et lignes de compte de 64 px minimum |
| Couleur | Surfaces neutres claires, en-tête blanc, bleu `#2c4b99` pour les actions et la sélection ; vert pour les crédits et statuts actifs, ambre pour la suspension et rouge pour les erreurs |
| Icônes | Deux icônes de ligne Lucide intégrées en SVG, 16 px et trait de 1,5 : actualisation et lien externe ; aucune dépendance ajoutée |
| Texte | Titres et libellés courts, casse normale, messages sans ponctuation finale superflue |
| Typographie | Police système existante conservée, deux graisses, chiffres tabulaires et police monospace pour les références |
| Mise en page | Navigation vers l'ouverture de compte, les comptes, l'aperçu et le relevé ; colonne de comptes de 280 px et contenu fluide jusqu'à 1 440 px ; adaptation à 800 px et 560 px sans changer l'ordre de lecture |
| Détails | Focus visible, lien d'évitement, annonces d'erreur accessibles, état occupé des formulaires et légende du tableau pour les lecteurs d'écran |
| Visuels | Les données réelles de démonstration constituent le visuel : grand solde, crédits signés et séquences d'événements ; aucune illustration générée, aucun graphique décoratif |
| Mouvement | Transitions de couleur de 160 ms, aucune animation en boucle ; respect de `prefers-reduced-motion` |

Les références `#2`, `#3`, etc. sont les numéros de séquence de l'agrégat. Les événements de création, d'activation et de statut utilisent également cette séquence : les numéros du relevé peuvent donc comporter des intervalles.

Les liens « Overview » et « Statement » deviennent disponibles après la sélection d'un compte. Tous les liens de navigation pointent vers des sections réelles de la page ; aucune route ni page fictive n'a été ajoutée.

Le format monétaire affiche toujours le code ISO de la devise et deux décimales. Les valeurs restent des chaînes décimales jusqu'au formateur monétaire du navigateur, pour conserver les centimes.

## Vérification et captures

La [galerie](SCREENSHOTS.md) présente les états réellement observés de l'application. Les résultats de la vérification figurent dans [TEST-RESULTS.md](../TEST-RESULTS.md).

Les captures ne sont pas des maquettes : elles proviennent de l'application connectée à PostgreSQL et Axon Server. Les comptes présentés sont des données de démonstration créées pour les tests.

## Crédit de la méthode

Cette passe applique **unslop**, créé par **Damir Sokolovsky ([@heydamir](https://x.com/heydamir))**, sous licence [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Site de l'auteur : [heydamir.design/unslop](https://heydamir.design/unslop).

La méthode et ses valeurs de référence ont guidé la passe ; les composants restent ceux de ce projet. Aucun prompt d'image ni vidéo de transformation n'a été produit : le livrable visuel demandé est une galerie de captures de l'interface.
