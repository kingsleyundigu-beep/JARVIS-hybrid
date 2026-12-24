from typing import Protocol


class ModelProvider(Protocol):
    async def generate_reply(self, message: str) -> str:
        """Generate a reply using a configured model provider."""


class ProviderNotConfiguredError(RuntimeError):
    """Raised when no model provider has been configured."""


class ModelProviderError(RuntimeError):
    """Raised when a configured model provider cannot complete a request."""


class UnconfiguredProvider:
    async def generate_reply(self, message: str) -> str:
        raise ProviderNotConfiguredError(
            "No AI model provider is configured. Add OPENAI_API_KEY to your local .env file."
        )
