# syntax=docker/dockerfile:1
#
# The image of the Knowledge service (FastAPI). It builds from this directory:
#
#   docker build --tag qualitrace-knowledge services/knowledge

FROM ghcr.io/astral-sh/uv:0.13.15 AS uv

FROM python:3.15.3-slim-trixie AS build
COPY --from=uv /uv /bin/uv
# Bytecode is compiled once here, and uv uses the image's Python, never a download.
ENV UV_COMPILE_BYTECODE=1 \
    UV_LINK_MODE=copy \
    UV_PYTHON_DOWNLOADS=never \
    UV_PROJECT_ENVIRONMENT=/app/.venv
WORKDIR /src
# The dependencies first: this layer changes only when the lockfile does.
COPY pyproject.toml uv.lock .python-version ./
RUN --mount=type=cache,target=/root/.cache/uv \
    uv sync --locked --no-dev --no-install-project
COPY src src
RUN --mount=type=cache,target=/root/.cache/uv \
    uv sync --locked --no-dev --no-editable

FROM python:3.15.3-slim-trixie
LABEL org.opencontainers.image.title="qualitrace-knowledge" \
      org.opencontainers.image.source="https://github.com/YagoLagrottiBracco/qualitrace" \
      org.opencontainers.image.licenses="MIT"
# The security fixes published after the base image was built. The service runs
# from its virtual environment, so pip, which nothing uses at run time, goes.
RUN apt-get update \
    && apt-get upgrade --yes --no-install-recommends \
    && rm -rf /var/lib/apt/lists/* \
    && python -m pip uninstall --yes --quiet pip \
    && useradd --system --no-create-home --shell /usr/sbin/nologin app
COPY --from=build /app/.venv /app/.venv
USER app
ENV PATH="/app/.venv/bin:${PATH}" \
    PYTHONUNBUFFERED=1
EXPOSE 8083
HEALTHCHECK --interval=10s --timeout=5s --start-period=30s --start-interval=2s --retries=3 \
    CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8083/health/ready', timeout=4)"]
CMD ["uvicorn", "qualitrace_knowledge.main:app", "--host", "0.0.0.0", "--port", "8083"]
