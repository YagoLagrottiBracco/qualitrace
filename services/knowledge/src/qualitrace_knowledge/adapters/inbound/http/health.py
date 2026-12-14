"""Liveness and readiness probes, in the format of Spring Boot's health endpoint."""

from typing import Literal

from fastapi import APIRouter
from pydantic import BaseModel

router = APIRouter(prefix="/health", tags=["health"])


class HealthResponse(BaseModel):
    """The state that a probe reports."""

    status: Literal["UP"]


@router.get("/live")
async def liveness() -> HealthResponse:
    """Report that the process is running."""
    return HealthResponse(status="UP")


@router.get("/ready")
async def readiness() -> HealthResponse:
    """Report that the service can take traffic."""
    return HealthResponse(status="UP")
