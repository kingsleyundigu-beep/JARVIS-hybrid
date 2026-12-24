import os
from dataclasses import dataclass


@dataclass(frozen=True)
class Settings:
    """Small, dependency-free settings object for the local API."""

    app_name: str = "J.A.R.V.I.S. Hybrid API"
    environment: str = "development"
    host: str = "127.0.0.1"
    port: int = 8000

    @classmethod
    def from_environment(cls) -> "Settings":
        raw_port = os.getenv("JARVIS_PORT", "8000")
        try:
            port = int(raw_port)
        except ValueError as exc:
            raise ValueError("JARVIS_PORT must be an integer.") from exc

        if not 1 <= port <= 65535:
            raise ValueError("JARVIS_PORT must be between 1 and 65535.")

        host = os.getenv("JARVIS_HOST", "127.0.0.1").strip()
        if not host:
            raise ValueError("JARVIS_HOST cannot be empty.")

        return cls(
            app_name=os.getenv("JARVIS_APP_NAME", "J.A.R.V.I.S. Hybrid API"),
            environment=os.getenv("JARVIS_ENV", "development"),
            host=host,
            port=port,
        )


settings = Settings.from_environment()
