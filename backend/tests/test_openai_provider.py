import asyncio
from types import SimpleNamespace
from unittest.mock import AsyncMock

import pytest

from backend.app.personality import JARVIS_SYSTEM_PROMPT
from backend.app.services.openai_provider import OpenAIProvider
from backend.app.services.provider import ModelProviderError


def test_openai_provider_uses_jarvis_personality_and_configured_model() -> None:
    provider = OpenAIProvider(api_key="test-key", model="test-model")
    create = AsyncMock(return_value=SimpleNamespace(output_text="Certainly, sir."))
    provider._client = SimpleNamespace(responses=SimpleNamespace(create=create))

    reply = asyncio.run(provider.generate_reply("Hello, JARVIS"))

    assert reply == "Certainly, sir."
    create.assert_awaited_once_with(
        model="test-model",
        instructions=JARVIS_SYSTEM_PROMPT,
        input="Hello, JARVIS",
        max_output_tokens=700,
    )


def test_openai_provider_rejects_missing_credentials() -> None:
    provider = OpenAIProvider(api_key="")

    with pytest.raises(ModelProviderError, match="OPENAI_API_KEY"):
        asyncio.run(provider.generate_reply("Hello"))


def test_openai_provider_rejects_empty_model_output() -> None:
    provider = OpenAIProvider(api_key="test-key")
    create = AsyncMock(return_value=SimpleNamespace(output_text="  "))
    provider._client = SimpleNamespace(responses=SimpleNamespace(create=create))

    with pytest.raises(ModelProviderError, match="empty response"):
        asyncio.run(provider.generate_reply("Hello"))
