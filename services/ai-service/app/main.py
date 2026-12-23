from fastapi import FastAPI

from app.schemas.health import HealthResponse

app = FastAPI(
    title="云上东石 AI Service",
    version="0.1.0",
    docs_url=None,
    redoc_url=None,
)


@app.get("/internal/v1/health", response_model=HealthResponse)
def health() -> HealthResponse:
    return HealthResponse(status="UP", service="cloud-dongshi-ai")
