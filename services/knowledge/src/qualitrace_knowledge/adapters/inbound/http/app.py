"""Builds the FastAPI application."""

from fastapi import FastAPI

from qualitrace_knowledge.adapters.inbound.http import health


def create_app() -> FastAPI:
    """Return the application, with every router included."""
    app = FastAPI(title="QualiTrace Knowledge")
    app.include_router(health.router)
    return app
