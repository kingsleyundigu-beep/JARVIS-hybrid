from fastapi import APIRouter

router = APIRouter(tags=["health"])


@router.get("/health")
async def health() -> dict[str, str]:
    """Return a minimal liveness response without exposing system details."""
    return {"status": "ok", "service": "jarvis-hybrid"}
