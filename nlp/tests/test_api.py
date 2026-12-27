import pytest
from fastapi.testclient import TestClient

from app.main import MAX_CHARACTERS, app


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as client:
        yield client


def test_health(client):
    body = client.get("/health").json()
    assert body["status"] == "ok"
    assert body["skills"] > 13_000


def test_skills(client):
    response = client.post("/skills", json={"text": "I use Postgres daily"})
    assert response.status_code == 200
    [skill] = response.json()["skills"]
    assert skill["name"] == "PostgreSQL"
    assert skill["mentions"] == [{"text": "Postgres", "start": 6, "end": 14, "line": "I use Postgres daily"}]


def test_known_skills(client):
    names = client.get("/skills").json()["names"]
    assert "Kubernetes" in names
    assert len(names) == len(set(names))


def test_text_without_skills(client):
    assert client.post("/skills", json={"text": "Hello there"}).json() == {"skills": []}


@pytest.mark.parametrize("body", [{}, {"text": ""}, {"text": "x" * (MAX_CHARACTERS + 1)}])
def test_bad_requests(client, body):
    assert client.post("/skills", json=body).status_code == 422


def test_errors_do_not_repeat_the_text(client):
    secret = "private CV text " * 10_000
    assert "private" not in client.post("/skills", json={"text": secret}).text
