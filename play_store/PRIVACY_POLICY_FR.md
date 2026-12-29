# Politique de confidentialité — ClairBudget

Dernière mise à jour : 28 décembre 2026

ClairBudget est une application de gestion de finances personnelles conçue selon le principe de minimisation des données.

## 1. Données collectées
- **Identifiant Google (Firebase Authentication)** : adresse e-mail, nom d'affichage et identifiant unique (`uid`) pour sécuriser l'accès à vos données personnelles.
- **Données financières saisies par l'utilisateur** : libellés, montants, dates, catégories, notes optionnelles, plafonds budgétaires et devise choisie.

## 2. Finalité et stockage
- Les données sont stockées de manière isolée dans **Cloud Firestore** sous le chemin privé `/users/{uid}/...`. Des règles de sécurité strictes empêchent tout autre utilisateur d'y accéder.
- Si vous renseignez une URL d'API Python FastAPI dans les Réglages, vos opérations sont envoyées en **HTTPS** vers ce serveur uniquement pour calculer les statistiques de tendance. Aucune donnée n'est conservée par l'API d'analyse.

## 3. Permissions Android
- `INTERNET` et `ACCESS_NETWORK_STATE` uniquement.
- Aucun accès aux photos, contacts, SMS, localisation ou microphone.

## 4. Exportation et suppression des données
- Vous pouvez exporter vos opérations au format CSV à tout moment depuis **Réglages → Exporter mes opérations (CSV)**.
- Vous pouvez supprimer définitivement toutes vos données cloud depuis **Réglages → Supprimer toutes mes données**.

## 5. Contact
Pour toute demande relative à vos données personnelles, utilisez l'adresse de contact publiée sur la fiche Google Play de l'application.
