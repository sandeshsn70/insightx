from fastapi import FastAPI
from pydantic import BaseModel
from typing import List, Dict

from forecast import run_forecast
from anomaly import find_anomalies
from root_cause import find_root_cause

app = FastAPI(title="InsightX ML Service")


class HistoryPoint(BaseModel):
    date: str
    value: float


class ForecastRequest(BaseModel):
    history: List[HistoryPoint]
    periods: int = 3


class AnomalyRequest(BaseModel):
    history: List[HistoryPoint]


class RootCauseRequest(BaseModel):
    current: Dict[str, float]   # e.g. {"Product A": 12000, "Product B": 8000}
    previous: Dict[str, float]


@app.get("/")
def health():
    return {"status": "ok", "service": "insightx-ml"}


@app.post("/forecast")
def forecast(req: ForecastRequest):
    data = [(h.date, h.value) for h in req.history]
    result = run_forecast(data, req.periods)
    return {"forecast": result}


@app.post("/anomaly")
def anomaly(req: AnomalyRequest):
    data = [(h.date, h.value) for h in req.history]
    result = find_anomalies(data)
    return {"anomalies": result}


@app.post("/root-cause")
def root_cause(req: RootCauseRequest):
    result = find_root_cause(req.current, req.previous)
    return {"drivers": result}
