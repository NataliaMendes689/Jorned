import os
import tempfile

_db = os.path.join(tempfile.mkdtemp(), "smoke.db")
os.environ["DATABASE_URL"] = f"sqlite:///{_db}"

import pytest
from fastapi.testclient import TestClient

from src.database import engine, metadata
from src.main import app
from src.models import account, transaction  # noqa: F401


@pytest.fixture(scope="module")
def client():
    metadata.create_all(engine)
    with TestClient(app) as c:
        token = c.post("/auth/login", json={"user_id": 1}).json()["access_token"]
        c.headers["Authorization"] = f"Bearer {token}"
        yield c


def test_requires_token():
    with TestClient(app) as c:
        assert c.get("/accounts/").status_code in (401, 403)


def test_full_flow(client):
    acc = client.post("/accounts/", json={"user_id": 1, "balance": 100}).json()
    assert acc["balance"] == 100

    r = client.post("/transactions/", json={"account_id": acc["id"], "type": "deposit", "amount": 50})
    assert r.status_code == 201
    r = client.post("/transactions/", json={"account_id": acc["id"], "type": "withdrawal", "amount": 30})
    assert r.status_code == 201

    statement = client.get(f"/accounts/{acc['id']}/transactions").json()
    assert [t["type"] for t in statement] == ["deposit", "withdrawal"]
    balance = next(a for a in client.get("/accounts/?limit=100").json() if a["id"] == acc["id"])["balance"]
    assert balance == 120


def test_rejects_negative_amount(client):
    r = client.post("/transactions/", json={"account_id": 1, "type": "deposit", "amount": -10})
    assert r.status_code == 422


def test_rejects_withdrawal_above_balance(client):
    acc = client.post("/accounts/", json={"user_id": 1, "balance": 10}).json()
    r = client.post("/transactions/", json={"account_id": acc["id"], "type": "withdrawal", "amount": 11})
    assert r.status_code == 409


def test_unknown_account(client):
    r = client.post("/transactions/", json={"account_id": 9999, "type": "deposit", "amount": 1})
    assert r.status_code == 404
