"""The liveness and readiness probes, which the Docker health check calls."""

from collections.abc import Iterator

import pytest
from fastapi.testclient import TestClient

from qualitrace_knowledge.adapters.inbound.http.app import create_app


@pytest.fixture
def client() -> Iterator[TestClient]:
    with TestClient(create_app()) as client:
        yield client


def test_liveness_probe_reports_up(client: TestClient) -> None:
    response = client.get("/health/live")

    assert response.status_code == 200
    assert response.json() == {"status": "UP"}


def test_readiness_probe_reports_up(client: TestClient) -> None:
    response = client.get("/health/ready")

    assert response.status_code == 200
    assert response.json() == {"status": "UP"}
