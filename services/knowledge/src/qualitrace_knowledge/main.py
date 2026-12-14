"""The ASGI entry point: `uvicorn qualitrace_knowledge.main:app`."""

from qualitrace_knowledge.adapters.inbound.http.app import create_app

app = create_app()
