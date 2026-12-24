from fastapi import APIRouter

from backend.app.config import settings

router = APIRouter(tags=["health"])


@router.get("/health")
async def health() -> dict[str, object]:
    """Report liveness and safe provider configuration status, never credentials."""
    return {
        "status": "ok",
        "service": "jarvis-hybrid",
        "providers": {
            "openai": {
                "configured": bool(settings.openai_api_key),
                "model": settings.openai_model,
            },
            "fish_audio": {
                "configured": bool(settings.fish_audio_api_key),
                "voice_reference_configured": bool(settings.fish_audio_reference_id),
            },
        },
    }
