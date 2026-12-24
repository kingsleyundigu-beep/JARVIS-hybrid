from openai import APIConnectionError, APIError, APIStatusError, AsyncOpenAI

from backend.app.config import settings
from backend.app.personality import JARVIS_SYSTEM_PROMPT
from backend.app.services.provider import ModelProvider, ModelProviderError


class OpenAIProvider:
    """OpenAI Responses API adapter. Credentials remain server-side."""

    def __init__(self, api_key: str | None = None, model: str | None = None) -> None:
        self._api_key = (api_key if api_key is not None else settings.openai_api_key).strip()
        self._model = (model or settings.openai_model).strip()
        self._client = AsyncOpenAI(api_key=self._api_key) if self._api_key else None

    async def generate_reply(self, message: str) -> str:
        if self._client is None:
            raise ModelProviderError("OpenAI is not configured. Set OPENAI_API_KEY in your local .env file.")

        try:
            response = await self._client.responses.create(
                model=self._model,
                instructions=JARVIS_SYSTEM_PROMPT,
                input=message,
                max_output_tokens=700,
            )
        except (APIConnectionError, APIStatusError, APIError) as exc:
            raise ModelProviderError("The AI service could not complete the request. Please try again.") from exc

        reply = (response.output_text or "").strip()
        if not reply:
            raise ModelProviderError("The AI service returned an empty response. Please try again.")
        return reply
