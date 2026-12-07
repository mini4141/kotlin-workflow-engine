from fastapi.testclient import TestClient
from main import app

client = TestClient(app)


def test_canned_score():
    assert client.get("/score", params={"applicant": "Alice", "amount": 1000}).json()["score"] == 710
