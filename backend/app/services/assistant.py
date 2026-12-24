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
                "My local systems remain at your service, but the cloud AI is "
                "currently offline or not configured. I can still handle "
                "basic commands, time, date and arithmetic. For the more "
                "ambitious questions, we shall need the cloud. Even I cannot "
                "interrogate the universe from a toaster."
            )
            response_status = "local_fallback"

        return ChatResponse(
            conversation_id=str(uuid4()),
            message=reply,
            status=response_status,
        )
