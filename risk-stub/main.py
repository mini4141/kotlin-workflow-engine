"""Risk score stub: canned scores, no real scoring."""
from fastapi import FastAPI

app = FastAPI(title="risk-stub")

# Canned scores by the first letter of the applicant name.
CANNED = {"a": 710, "b": 640, "c": 580}


@app.get("/healthz")
def healthz():
    return {"status": "ok"}


@app.get("/score")
def score(applicant: str, amount: float = 0):
    base = CANNED.get(applicant[:1].lower(), 650)
    return {"applicant": applicant, "score": base - (50 if amount > 50000 else 0)}
