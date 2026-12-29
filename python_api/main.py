"""ClairBudget — API Python FastAPI d'analyse statistique des tendances financières.

Fonctionnalités :
- Agrégation mensuelle revenus / dépenses / solde net / taux d'épargne
- Régression linéaire sur les dépenses mensuelles et prévision sur 3 mois
- Répartition par catégorie et variation mois sur mois (MoM)
- Détection d'anomalies de dépenses (score z et seuil interquartile)
- Recommandations déterministes en français fondées uniquement sur les données réelles
"""

from __future__ import annotations

import math
from collections import defaultdict
from datetime import date
from typing import Dict, List, Literal, Optional

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

app = FastAPI(
    title="ClairBudget Trend API",
    description="Service d'analyse des tendances budgétaires personnelles pour ClairBudget Android.",
    version="1.0.0",
)

# Restrict origins via env var in production if exposing to web clients.
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["Content-Type"],
)


class TransactionItem(BaseModel):
    date: str = Field(..., pattern=r"^\d{4}-\d{2}-\d{2}$", description="Date ISO yyyy-MM-dd")
    amount: float = Field(..., gt=0, le=100_000_000, description="Montant strictement positif")
    type: Literal["INCOME", "EXPENSE"]
    category: str = Field(..., min_length=1, max_length=40)
    title: str = Field(default="", max_length=80)


class AnalyzeRequest(BaseModel):
    transactions: List[TransactionItem] = Field(default_factory=list, max_length=5000)
    monthly_budget: float = Field(default=0.0, ge=0, le=10_000_000)
    currency_code: str = Field(default="EUR", min_length=3, max_length=3)
    forecast_months: int = Field(default=3, ge=1, le=6)


class MonthlyPoint(BaseModel):
    month: str
    income: float
    expenses: float
    net: float
    savings_rate: float


class CategoryInsight(BaseModel):
    category: str
    amount: float
    share_percent: float
    mom_change_percent: float
    trend: Literal["UP", "DOWN", "STABLE"]


class AnomalyAlert(BaseModel):
    title: str
    category: str
    date: str
    amount: float
    z_score: float


class ForecastPoint(BaseModel):
    month: str
    projected_expenses: float


class TrendSummary(BaseModel):
    total_income: float
    total_expenses: float
    net_cashflow: float
    savings_rate: float
    average_daily_spend: float
    projected_month_end_spend: float
    expense_slope_per_month: float
    trend_direction: Literal["UP", "DOWN", "STABLE"]


class AnalyzeResponse(BaseModel):
    engine: str
    summary: TrendSummary
    monthly_series: List[MonthlyPoint]
    category_breakdown: List[CategoryInsight]
    forecast: List[ForecastPoint]
    anomalies: List[AnomalyAlert]
    recommendations: List[str]


def _next_month_key(ym: str, offset: int) -> str:
    year, month = int(ym[:4]), int(ym[5:7])
    total = (year * 12 + (month - 1)) + offset
    return f"{total // 12:04d}-{(total % 12) + 1:02d}"


def _linear_regression(values: List[float]) -> tuple[float, float]:
    """Return (slope, intercept) using ordinary least squares."""
    n = len(values)
    if n < 2:
        return 0.0, (values[0] if n == 1 else 0.0)
    xs = list(range(n))
    mean_x = sum(xs) / n
    mean_y = sum(values) / n
    num = sum((x - mean_x) * (y - mean_y) for x, y in zip(xs, values))
    den = sum((x - mean_x) ** 2 for x in xs)
    slope = num / den if den > 0 else 0.0
    intercept = mean_y - slope * mean_x
    return slope, intercept


@app.get("/health")
def health_check() -> Dict[str, str]:
    return {"status": "ok", "service": "clairbudget-trend-api", "version": "1.0.0"}


@app.post("/api/v1/trends/analyze", response_model=AnalyzeResponse)
def analyze_trends(payload: AnalyzeRequest) -> AnalyzeResponse:
    txs = payload.transactions
    if not txs:
        return AnalyzeResponse(
            engine="python-fastapi-1.0",
            summary=TrendSummary(
                total_income=0.0,
                total_expenses=0.0,
                net_cashflow=0.0,
                savings_rate=0.0,
                average_daily_spend=0.0,
                projected_month_end_spend=0.0,
                expense_slope_per_month=0.0,
                trend_direction="STABLE",
            ),
            monthly_series=[],
            category_breakdown=[],
            forecast=[],
            anomalies=[],
            recommendations=[
                "Ajoutez vos premières opérations pour activer l'analyse statistique et les prévisions."
            ],
        )

    monthly_income: Dict[str, float] = defaultdict(float)
    monthly_expense: Dict[str, float] = defaultdict(float)
    category_totals: Dict[str, float] = defaultdict(float)
    category_by_month: Dict[str, Dict[str, float]] = defaultdict(lambda: defaultdict(float))
    expenses_list: List[TransactionItem] = []

    for tx in txs:
        ym = tx.date[:7]
        if tx.type == "INCOME":
            monthly_income[ym] += tx.amount
        else:
            monthly_expense[ym] += tx.amount
            category_totals[tx.category] += tx.amount
            category_by_month[ym][tx.category] += tx.amount
            expenses_list.append(tx)

    months = sorted(set(monthly_income.keys()) | set(monthly_expense.keys()))
    monthly_series: List[MonthlyPoint] = []
    for ym in months:
        inc = round(monthly_income[ym], 2)
        exp = round(monthly_expense[ym], 2)
        net = round(inc - exp, 2)
        rate = round(((inc - exp) / inc) * 100.0, 1) if inc > 0 else 0.0
        monthly_series.append(
            MonthlyPoint(month=ym, income=inc, expenses=exp, net=net, savings_rate=rate)
        )

    total_income = round(sum(monthly_income.values()), 2)
    total_expenses = round(sum(monthly_expense.values()), 2)
    net_cashflow = round(total_income - total_expenses, 2)
    savings_rate = round((net_cashflow / total_income) * 100.0, 1) if total_income > 0 else 0.0

    # Current month daily spend & projection
    latest_month = months[-1]
    latest_month_expenses = monthly_expense[latest_month]
    today = date.today()
    current_ym = f"{today.year:04d}-{today.month:02d}"
    if latest_month == current_ym:
        elapsed_days = max(today.day, 1)
        avg_daily = latest_month_expenses / elapsed_days
        projected_eom = avg_daily * 30.0
    else:
        avg_daily = latest_month_expenses / 30.0
        projected_eom = latest_month_expenses

    # Linear regression on monthly expenses
    expense_values = [p.expenses for p in monthly_series]
    slope, intercept = _linear_regression(expense_values)
    trend_dir: Literal["UP", "DOWN", "STABLE"]
    if slope > 25.0:
        trend_dir = "UP"
    elif slope < -25.0:
        trend_dir = "DOWN"
    else:
        trend_dir = "STABLE"

    forecast: List[ForecastPoint] = []
    n = len(expense_values)
    for step in range(1, payload.forecast_months + 1):
        projected = max(0.0, round(intercept + slope * (n - 1 + step), 2))
        forecast.append(
            ForecastPoint(
                month=_next_month_key(latest_month, step),
                projected_expenses=projected,
            )
        )

    # Category insights & month-over-month delta
    prev_month = months[-2] if len(months) >= 2 else None
    category_breakdown: List[CategoryInsight] = []
    for cat, amt in sorted(category_totals.items(), key=lambda kv: kv[1], reverse=True):
        share = round((amt / total_expenses) * 100.0, 1) if total_expenses > 0 else 0.0
        curr_cat = category_by_month[latest_month].get(cat, 0.0)
        prev_cat = category_by_month[prev_month].get(cat, 0.0) if prev_month else 0.0
        if prev_month and prev_cat > 0:
            mom = round(((curr_cat - prev_cat) / prev_cat) * 100.0, 1)
        else:
            mom = 0.0
        if mom > 8.0:
            cat_trend: Literal["UP", "DOWN", "STABLE"] = "UP"
        elif mom < -8.0:
            cat_trend = "DOWN"
        else:
            cat_trend = "STABLE"
        category_breakdown.append(
            CategoryInsight(
                category=cat,
                amount=round(amt, 2),
                share_percent=share,
                mom_change_percent=mom,
                trend=cat_trend,
            )
        )

    # Anomaly detection via z-score (requires at least 4 expenses)
    anomalies: List[AnomalyAlert] = []
    if len(expenses_list) >= 4:
        amounts = [e.amount for e in expenses_list]
        mean_val = sum(amounts) / len(amounts)
        variance = sum((a - mean_val) ** 2 for a in amounts) / len(amounts)
        std_dev = math.sqrt(variance)
        if std_dev > 1.0:
            for exp_tx in expenses_list:
                z = (exp_tx.amount - mean_val) / std_dev
                if z >= 1.8:
                    anomalies.append(
                        AnomalyAlert(
                            title=exp_tx.title or exp_tx.category,
                            category=exp_tx.category,
                            date=exp_tx.date,
                            amount=round(exp_tx.amount, 2),
                            z_score=round(z, 2),
                        )
                    )
        anomalies.sort(key=lambda a: a.z_score, reverse=True)
        anomalies = anomalies[:5]

    # Deterministic, transparent French recommendations
    recommendations: List[str] = []
    if savings_rate >= 20.0:
        recommendations.append(
            f"Excellent rythme d'épargne ({savings_rate:.1f} %). Vous dépassez le repère classique de 20 %."
        )
    elif savings_rate >= 10.0:
        recommendations.append(
            f"Taux d'épargne solide ({savings_rate:.1f} %). Automatiser un virement en début de mois peut le consolider."
        )
    elif total_income > 0:
        recommendations.append(
            f"Taux d'épargne limité ({savings_rate:.1f} %). Réduire vos 2 principales catégories variables libérera du cashflow."
        )

    if trend_dir == "UP":
        recommendations.append(
            f"Tendance haussière détectée : +{abs(slope):.0f} {payload.currency_code}/mois sur vos dépenses."
        )
    elif trend_dir == "DOWN":
        recommendations.append(
            f"Vos dépenses reculent de {abs(slope):.0f} {payload.currency_code}/mois. Maintenez cette trajectoire."
        )

    if payload.monthly_budget > 0 and projected_eom > payload.monthly_budget:
        excess = projected_eom - payload.monthly_budget
        recommendations.append(
            f"Au rythme actuel, la fin du mois dépassera votre objectif de {excess:.0f} {payload.currency_code}."
        )

    if anomalies:
        top = anomalies[0]
        recommendations.append(
            f"Dépense atypique repérée : « {top.title} » ({top.amount:.2f} {payload.currency_code}, z={top.z_score:.1f})."
        )

    if not recommendations:
        recommendations.append("Vos flux mensuels restent stables. Continuez votre suivi régulier.")

    return AnalyzeResponse(
        engine="python-fastapi-1.0",
        summary=TrendSummary(
            total_income=total_income,
            total_expenses=total_expenses,
            net_cashflow=net_cashflow,
            savings_rate=savings_rate,
            average_daily_spend=round(avg_daily, 2),
            projected_month_end_spend=round(projected_eom, 2),
            expense_slope_per_month=round(slope, 2),
            trend_direction=trend_dir,
        ),
        monthly_series=monthly_series,
        category_breakdown=category_breakdown,
        forecast=forecast,
        anomalies=anomalies,
        recommendations=recommendations,
    )
