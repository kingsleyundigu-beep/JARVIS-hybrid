from fastapi import FastAPI

from backend.app.api.health import router as health_router

app = FastAPI(
    title="J.A.R.V.I.S. Hybrid API",
    description="Local-first API foundation for the J.A.R.V.I.S. hybrid assistant.",
    version="0.1.0",
)

app.include_router(health_router, prefix="/api")
