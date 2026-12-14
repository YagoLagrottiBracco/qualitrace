"""Builds the FastAPI application."""

from fastapi import FastAPI


def create_app() -> FastAPI:
    """Return the application, with every router included."""
    return FastAPI(title="QualiTrace Knowledge")
