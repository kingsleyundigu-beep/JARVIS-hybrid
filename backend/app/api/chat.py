from fastapi import APIRouter, HTTPException, status

from backend.app.schemas import ChatRequest, ChatResponse
from backend.app.services.assistant import AssistantService
from backend.app.services.provider import ModelProviderError, ProviderNotConfiguredError
from backend.app.services.provider_factory import build_model_provider

router = APIRouter(tags=["assistant"])
assistant_service = AssistantService(provider=build_model_provider())


@router.post("/chat", response_model=ChatResponse)
async def chat(request: ChatRequest) -> ChatResponse:
    try:
        return await assistant_service.respond(request)
    except ProviderNotConfiguredError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=str(exc),
        ) from exc
    except ModelProviderError as exc:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail=str(exc),
        ) from exc
