from datetime import UTC, datetime, timedelta

import httpx
import jwt

from bank_api.infrastructure.security import TokenService
from tests.conftest import PASSWORD, TEST_SECRET, LoginFn, make_settings

PROBLEM = "application/problem+json"


async def _open(client: httpx.AsyncClient, headers: dict[str, str], initial: str = "0") -> int:
    r = await client.post("/accounts", json={"initial_deposit": initial}, headers=headers)
    assert r.status_code == 201, r.text
    return int(r.json()["id"])


async def test_health(client: httpx.AsyncClient) -> None:
    r = await client.get("/health")
    assert r.status_code == 200
    assert r.json() == {"status": "ok", "database": "ok"}
    assert "X-Request-ID" in r.headers


async def test_register_rejects_duplicate_with_problem_json(client: httpx.AsyncClient) -> None:
    body = {"username": "bruno", "password": PASSWORD}
    assert (await client.post("/auth/register", json=body)).status_code == 201
    r = await client.post("/auth/register", json=body)
    assert r.status_code == 409
    assert r.headers["content-type"] == PROBLEM
    assert r.json()["title"] == "User already exists"


async def test_wrong_password_returns_401(client: httpx.AsyncClient, login: LoginFn) -> None:
    await login("carla")
    r = await client.post("/auth/token", data={"username": "carla", "password": "errada-123"})
    assert r.status_code == 401
    assert r.headers["www-authenticate"] == "Bearer"


async def test_protected_endpoints_require_token(client: httpx.AsyncClient) -> None:
    r = await client.get("/accounts")
    assert r.status_code == 401
    assert r.headers["content-type"] == PROBLEM
    assert r.json()["status"] == 401


async def test_expired_token_is_rejected(client: httpx.AsyncClient, login: LoginFn, sqlite_url: str) -> None:
    await login("diego")
    old = TokenService(make_settings(sqlite_url)).issue(1, now=datetime.now(UTC) - timedelta(hours=2))
    r = await client.get("/accounts", headers={"Authorization": f"Bearer {old.token}"})
    assert r.status_code == 401
    assert "expired" in r.json()["detail"].lower()


async def test_token_signed_with_other_secret_is_rejected(client: httpx.AsyncClient) -> None:
    forged = jwt.encode({"sub": "1", "exp": datetime.now(UTC) + timedelta(minutes=5)}, "x" * 40, algorithm="HS256")
    r = await client.get("/accounts", headers={"Authorization": f"Bearer {forged}"})
    assert r.status_code == 401


async def test_token_contains_expected_claims(client: httpx.AsyncClient) -> None:
    await client.post("/auth/register", json={"username": "elisa", "password": PASSWORD})
    r = await client.post("/auth/token", data={"username": "elisa", "password": PASSWORD})
    body = r.json()
    assert body["token_type"] == "bearer"
    assert body["expires_in"] == 1800
    claims = jwt.decode(body["access_token"], TEST_SECRET, algorithms=["HS256"], audience="bank-api-clients")
    assert claims["iss"] == "bank-api"
    assert claims["exp"] - claims["iat"] == 1800


async def test_deposit_withdraw_and_balance(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("fabio")
    acc = await _open(client, h, "100.00")
    r = await client.post(f"/accounts/{acc}/deposits", json={"amount": "25.50"}, headers=h)
    assert r.status_code == 201
    assert r.json()["balance_after"] == "125.50"
    r = await client.post(f"/accounts/{acc}/withdrawals", json={"amount": "0.50"}, headers=h)
    assert r.json()["kind"] == "withdrawal"
    assert (await client.get(f"/accounts/{acc}", headers=h)).json()["balance"] == "125.00"


async def test_negative_amount_returns_validation_problem(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("gabi")
    acc = await _open(client, h)
    r = await client.post(f"/accounts/{acc}/deposits", json={"amount": "-10"}, headers=h)
    assert r.status_code == 422
    assert r.headers["content-type"] == PROBLEM
    body = r.json()
    assert body["title"] == "Validation error"
    assert body["errors"][0]["loc"] == ["body", "amount"]
    assert body["instance"] == f"/accounts/{acc}/deposits"


async def test_more_than_two_decimals_is_rejected(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("heitor")
    acc = await _open(client, h)
    r = await client.post(f"/accounts/{acc}/deposits", json={"amount": "1.001"}, headers=h)
    assert r.status_code == 422


async def test_withdraw_over_balance_returns_409(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("iris")
    acc = await _open(client, h, "10")
    r = await client.post(f"/accounts/{acc}/withdrawals", json={"amount": "10.01"}, headers=h)
    assert r.status_code == 409
    assert r.json()["type"].endswith("/insufficient-funds")
    assert (await client.get(f"/accounts/{acc}", headers=h)).json()["balance"] == "10.00"


async def test_users_cannot_see_or_move_others_accounts(client: httpx.AsyncClient, login: LoginFn) -> None:
    owner = await login("joao")
    intruder = await login("karen")
    acc = await _open(client, owner, "50")
    assert (await client.get(f"/accounts/{acc}", headers=intruder)).status_code == 404
    r = await client.post(f"/accounts/{acc}/withdrawals", json={"amount": "1"}, headers=intruder)
    assert r.status_code == 404
    assert (await client.get(f"/accounts/{acc}/statement", headers=intruder)).status_code == 404
    assert (await client.get("/accounts", headers=intruder)).json() == []


async def test_statement_pagination_and_date_filter(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("lara")
    acc = await _open(client, h)
    for value in ("1.00", "2.00", "3.00", "4.00", "5.00"):
        await client.post(f"/accounts/{acc}/deposits", json={"amount": value}, headers=h)
    r = await client.get(f"/accounts/{acc}/statement", params={"limit": 2, "offset": 1}, headers=h)
    body = r.json()
    assert body["total"] == 5
    assert body["limit"] == 2
    assert body["offset"] == 1
    assert [i["amount"] for i in body["items"]] == ["2.00", "3.00"]
    assert body["account"]["balance"] == "15.00"
    future = (datetime.now(UTC) + timedelta(days=1)).isoformat()
    r = await client.get(f"/accounts/{acc}/statement", params={"start": future}, headers=h)
    assert r.json()["total"] == 0
    r = await client.get(f"/accounts/{acc}/statement", params={"limit": 0}, headers=h)
    assert r.status_code == 422


async def test_transfer_between_own_accounts(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("mario")
    a, b = await _open(client, h, "80"), await _open(client, h)
    r = await client.post(f"/accounts/{a}/transfers", json={"to_account_id": b, "amount": "30"}, headers=h)
    assert r.status_code == 201
    assert r.json()["kind"] == "transfer_out"
    statement = (await client.get(f"/accounts/{b}/statement", headers=h)).json()
    assert statement["items"][0]["kind"] == "transfer_in"
    assert statement["account"]["balance"] == "30.00"
    r = await client.post(f"/accounts/{a}/transfers", json={"to_account_id": a, "amount": "1"}, headers=h)
    assert r.status_code == 422


async def test_idempotency_key_header_replays(client: httpx.AsyncClient, login: LoginFn) -> None:
    h = await login("nina")
    acc = await _open(client, h)
    hk = {**h, "Idempotency-Key": "pedido-42"}
    first = await client.post(f"/accounts/{acc}/deposits", json={"amount": "9.90"}, headers=hk)
    second = await client.post(f"/accounts/{acc}/deposits", json={"amount": "9.90"}, headers=hk)
    assert (first.status_code, second.status_code) == (201, 200)
    assert second.headers["Idempotent-Replayed"] == "true"
    assert first.json()["id"] == second.json()["id"]
    assert (await client.get(f"/accounts/{acc}", headers=h)).json()["balance"] == "9.90"


async def test_openapi_documents_tags_security_and_examples(client: httpx.AsyncClient) -> None:
    spec = (await client.get("/openapi.json")).json()
    assert {t["name"] for t in spec["tags"]} == {"auth", "accounts", "health"}
    assert "OAuth2PasswordBearer" in spec["components"]["securitySchemes"]
    assert spec["components"]["schemas"]["AmountIn"]["examples"][0]["amount"] == "50.00"
    withdraw = spec["paths"]["/accounts/{account_id}/withdrawals"]["post"]
    assert {"201", "401", "404", "409", "422"} <= set(withdraw["responses"])
