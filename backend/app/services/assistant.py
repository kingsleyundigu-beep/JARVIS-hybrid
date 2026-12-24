from uuid import uuid4

from backend.app.schemas import ChatRequest, ChatResponse
from backend.app.services.local_commands import handle_local_command
from backend.app.services.provider import (
    ModelProvider,
    ModelProviderError,
    ProviderNotConfiguredError,
)


class AssistantService:
    def __init__(self, provider: ModelProvider):
        self._provider = provider

    async def respond(self, request: ChatRequest) -> ChatResponse:
        message = request.message.strip()
        local_reply = handle_local_command(message)
        if local_reply is not None:
            return ChatResponse(
                conversation_id=str(uuid4()),
                message=local_reply,
                status="local",
            )

        try:
            reply = await self._provider.generate_reply(message)
            response_status = "completed"
        except (ProviderNotConfiguredError, ModelProviderError):
            reply = (
                "My local systems are still available, but the AI service is "
                "currently offline or not configured. I can handle basic "
                "commands such as time, date and arithmetic. Please try the "
                "complex request again when a provider is available."
            )
            response_status = "local_fallback"

        return ChatResponse(
            conversation_id=str(uuid4()),
            message=reply,
            status=response_status,
        )
