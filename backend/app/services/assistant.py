from uuid import uuid4

from backend.app.schemas import ChatRequest, ChatResponse
from backend.app.services.provider import ModelProvider


class AssistantService:
    def __init__(self, provider: ModelProvider):
        self._provider = provider

    async def respond(self, request: ChatRequest) -> ChatResponse:
        reply = await self._provider.generate_reply(request.message.strip())
        return ChatResponse(
            conversation_id=str(uuid4()),
            message=reply,
            status="completed",
        )
