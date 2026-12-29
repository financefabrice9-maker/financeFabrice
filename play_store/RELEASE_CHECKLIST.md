# Checklist de déploiement Google Play Store — ClairBudget

## 1. Déclarations Data Safety (Play Console)
- **Informations personnelles** : Nom & e-mail (Gestion du compte — Firebase Auth Google Sign-In).
- **Informations financières** : Opérations et budgets saisis par l'utilisateur (Fonctionnalité de l'app uniquement, non partagés à des tiers, chiffrés en transit via HTTPS).
- **Suppression de compte** : Disponible directement dans l'application (**Réglages → Supprimer toutes mes données**). Publiez également l'URL de `PRIVACY_POLICY_FR.md`.

## 2. Signature de production & empreintes SHA
1. Activez **Google Play App Signing** dans Play Console.
2. Récupérez le **SHA-1** et le **SHA-256** du certificat de signature d'application dans Play Console.
3. Ajoutez ces empreintes à votre projet Firebase (`gen-lang-client-0805034428`) afin que la connexion Google Sign-In fonctionne sur l'APK/AAB installé depuis le Store.

## 3. API Python de production
1. Déployez `python_api/` sur Google Cloud Run (`https://...run.app`).
2. Vérifiez `GET https://<votre-url>/health` → `{"status":"ok",...}`.
3. Le trafic HTTP en clair est bloqué par `network_security_config.xml` (sauf `localhost` / `10.0.2.2` en dev).

## 4. Compilation release (`.aab`)
- `applicationId` : `com.aistudio.clairbudget.qtvkmn`
- `versionCode` : `1`, `versionName` : `1.0.0`
- Les règles R8/ProGuard pour Firestore, Moshi et Retrofit sont configurées dans `app/proguard-rules.pro`.
- Commande locale : `./gradlew :app:bundleRelease` (avec les variables `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` configurées).
