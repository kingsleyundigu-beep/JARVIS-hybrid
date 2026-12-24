from fastapi import APIRouter, HTTPException, status

from backend.app.schemas import ChatRequest, ChatResponse
from backend.app.services.assistant import AssistantService
from backend.app.services.provider import (
    ProviderNotConfiguredError,
    UnconfiguredProvider,
)

router = APIRouter(tags=["assistant"])
assistant_service = AssistantService(provider=UnconfiguredProvider())


@router.post("/chat", response_model=ChatResponse)
async def chat(request: ChatRequest) -> ChatResponse:
    try:
        return await assistant_service.respond(request)
    except ProviderNotConfiguredError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=str(exc),
        ) from exc
