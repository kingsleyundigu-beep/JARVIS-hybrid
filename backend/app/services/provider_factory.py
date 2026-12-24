from backend.app.config import settings
from backend.app.services.openai_provider import OpenAIProvider
from backend.app.services.provider import ModelProvider, UnconfiguredProvider


def build_model_provider() -> ModelProvider:
    """Select a real provider only when its server-side credential exists."""
    if settings.openai_api_key:
        return OpenAIProvider()
    return UnconfiguredProvider()
