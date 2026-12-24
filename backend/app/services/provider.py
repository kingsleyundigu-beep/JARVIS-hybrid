from typing import Protocol


class ModelProvider(Protocol):
    async def generate_reply(self, message: str) -> str:
        """Generate a reply using a configured model provider."""


class ProviderNotConfiguredError(RuntimeError):
    """Raised when no model provider has been configured."""


class UnconfiguredProvider:
    async def generate_reply(self, message: str) -> str:
        raise ProviderNotConfiguredError(
            "No AI model provider is configured. Add a supported provider "
            "adapter and credentials locally before enabling chat responses."
        )
