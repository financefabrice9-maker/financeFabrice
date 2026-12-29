# ClairBudget — API Python d'analyse des tendances

Microservice **FastAPI** léger (sans dépendances C lourdes) consommé directement par l'application Android **ClairBudget** via Retrofit.

## Lancer en local

```bash
cd python_api
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8080 --reload
```

- Documentation interactive Swagger : `http://localhost:8080/docs`
- Vérification santé : `GET http://localhost:8080/health`
- Depuis l'émulateur Android, utilisez l'URL : `http://10.0.2.2:8080`

## Déployer sur Google Cloud Run (production HTTPS)

```bash
gcloud run deploy clairbudget-trend-api \
  --source ./python_api \
  --region europe-west1 \
  --allow-unauthenticated
```

Copiez ensuite l'URL `https://...run.app` retournée dans **Réglages → API Python d'analyse** de l'application mobile, puis appuyez sur **Tester la connexion**.

## Endpoints

- `GET /health` → `{ "status": "ok", "service": "clairbudget-trend-api", "version": "1.0.0" }`
- `POST /api/v1/trends/analyze` → Agrégation mensuelle, régression linéaire, prévision sur 3 mois, variations MoM par catégorie, détection d'anomalies (z-score) et recommandations déterministes en français.
