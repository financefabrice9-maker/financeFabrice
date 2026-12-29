# ClairBudget Web (PWA installable)

Version web autonome de **ClairBudget** (aucune compilation npm requise) :
- **Franc CFA Bénin (`XOF`, `FCFA`)** par défaut + conversion automatique multi-devises (`EUR`, `USD`, `XAF`, `GBP`, `CHF`, `CAD`, `MAD`, `NGN`, `GHS`) avec mémorisation de la devise d'origine.
- **Mode clair par défaut** avec option **mode sombre** dans *Réglages*.
- **Catégories personnalisées** (couleurs et icônes), ajout/édition d'opérations, **export CSV**.
- **Planification financière** (Jour / Semaine / Mois / Année) avec plafonds stricts et actions exigées.
- **Graphiques SVG** et analyse statistique locale + connexion optionnelle à l'API Python `python_api/`.
- **Installable sur téléphone (PWA)** : stockage local (`localStorage`) et fonctionnement hors-ligne.

## Tester en local
Ouvrez simplement `web/index.html` dans votre navigateur (ou servez le dossier via `python3 -m http.server 8080 -d web`).

## Obtenir un lien HTTPS installable sur téléphone
Déployez uniquement le dossier `web/` sur l'un de ces hébergeurs gratuits :
1. **Netlify Drop** : glissez-déposez le dossier `web/` sur https://app.netlify.com/drop
2. **Vercel** : `npx vercel web`
3. **Firebase Hosting** : pointez `"public": "web"` dans `firebase.json`, puis `firebase deploy --only hosting`
4. **GitHub Pages** : activez Pages sur la branche principale et servez `/web`

Une fois le lien HTTPS ouvert dans Chrome (Android) ou Safari (iPhone), choisissez **« Installer l'application »** ou **« Ajouter à l'écran d'accueil »**.
