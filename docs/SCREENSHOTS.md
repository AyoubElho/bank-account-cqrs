# Galerie de l'application

Ces **14 captures** présentent l'interface avant et après la passe de design, ses états métier et son adaptation aux petits écrans. Elles ont été prises sur l'application réelle, connectée à PostgreSQL et Axon Server, le 4 décembre 2026.

Les comptes, identifiants et montants sont des données de démonstration créées pour les tests. Les captures « avant » et « après » n'ont pas toutes les mêmes dimensions ; elles documentent l'interface et ses états, pas une comparaison pixel par pixel. Les heures correspondent au fuseau du navigateur utilisé pour les captures.

[Retour au README](../README.md) · [Choix de design](DESIGN.md) · [Résultats de test](../TEST-RESULTS.md)

## Avant la passe de design

### 1. En-tête et aperçu d'origine

![Interface avant modification : bandeau bleu marine et contrôles d'origine](screenshots/before-desktop.jpg)

### 2. Relevé d'origine

![Relevé avant modification : libellés en capitales et montants non alignés à droite](screenshots/before-ledger.jpg)

## Navigation et vues sur ordinateur

### 3. Sélection du compte

Overview et Statement restent indisponibles tant qu'aucun compte n'est sélectionné.

![Navigation et état initial avant sélection d'un compte](screenshots/01-account-selection.jpg)

### 4. Aperçu du compte

Navigation claire, action principale bleue et relevé avec montants signés.

![Aperçu d'un compte actif avec un solde de 1 125,25 MAD](screenshots/02-desktop-overview.jpg)

### 5. Historique conservé après redémarrage

Les numéros correspondent aux séquences des événements, y compris les intervalles occupés par les changements de statut.

![Relevé avec crédits, débits et historique persistant](screenshots/03-desktop-statement.jpg)

## États du compte et validation

### 6. Nouveau compte

Le solde initial de 2 500,00 MAD est affiché avec un relevé vide : aucune opération n'est inventée.

![Nouveau compte actif avec un relevé encore vide](screenshots/04-new-account.jpg)

### 7. Compte suspendu

Après un crédit de 275,50 MAD et un débit de 120,25 MAD, le solde est de 2 655,25 MAD. La suspension est visible et le contrôle permet la réactivation.

![État suspendu avec solde et historique conservés](screenshots/05-suspended.jpg)

### 8. Débit refusé

Une tentative de débit de 9 999,00 MAD est rejetée. Le solde et les deux opérations du relevé restent inchangés.

![Message Insufficient balance après une tentative de découvert](screenshots/06-validation-error.jpg)

## Vues responsive

### 9. Tablette

Contrôle effectué avec un viewport CSS de 768 × 1 024 : navigation sur une ligne dédiée, panneaux adaptés et aucune barre de défilement horizontale de page.

![Navigation et panneaux à la largeur tablette](screenshots/09-tablet.jpg)

### 10. Navigation sur téléphone

Contrôle effectué avec un viewport CSS de 390 × 640 : liens de navigation et formulaire d'ouverture de compte.

![Navigation sur téléphone et formulaire d'ouverture](screenshots/11-mobile-navigation.jpg)

### 11. Aperçu sur téléphone

![Solde, référence du compte et boutons de crédit et débit sur téléphone](screenshots/07-mobile-controls.jpg)

### 12. Relevé sur téléphone

Les colonnes restent dans une région défilable, sans élargir la page entière.

![Relevé sur téléphone avec indication de défilement horizontal](screenshots/08-mobile-statement.jpg)

### 13. Accès aux montants par défilement

Le défilement horizontal du relevé est également utilisable au clavier.

![Position du relevé mobile après défilement vers les montants](screenshots/12-mobile-statement-amounts.jpg)

## Documentation de l'API

### 14. Swagger UI

Swagger UI est fourni par SpringDoc ; cette page de documentation n'a pas été redessinée.

![API explorer avec les endpoints de commande et de lecture](screenshots/10-api-explorer.jpg)
