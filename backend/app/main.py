from fastapi import FastAPI

from backend.app.api.chat import router as chat_router
from backend.app.api.health import router as health_router
from backend.app.api.timers import router as timers_router
from backend.app.api.voice import router as voice_router
from backend.app.config import settings

app = FastAPI(
    title=settings.app_name,
    description="Local-first API foundation for the J.A.R.V.I.S. hybrid assistant.",
    version="0.4.0",
)

app.include_router(health_router, prefix="/api")
app.include_router(chat_router, prefix="/api")
app.include_router(voice_router, prefix="/api")
app.include_router(timers_router, prefix="/api")
