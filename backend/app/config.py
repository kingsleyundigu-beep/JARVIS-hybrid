import os
from dataclasses import dataclass

from dotenv import load_dotenv


load_dotenv()


@dataclass(frozen=True)
class Settings:
    """Local settings; secret values are read only from process environment."""

    app_name: str = "J.A.R.V.I.S. Hybrid API"
    environment: str = "development"
    host: str = "127.0.0.1"
    port: int = 8000
    openai_api_key: str = ""
    openai_model: str = "gpt-6.3-astra"
    fish_audio_api_key: str = ""
    fish_audio_reference_id: str = "29c31f6e158c4c8f84c14f9f3d8ba008"
    fish_audio_model: str = "s3-pro"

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
            openai_api_key=os.getenv("OPENAI_API_KEY", "").strip(),
            openai_model=os.getenv("OPENAI_MODEL", "gpt-6.3-astra").strip() or "gpt-6.3-astra",
            fish_audio_api_key=os.getenv("FISH_API_KEY", ""),
            fish_audio_reference_id=os.getenv(
                "FISH_AUDIO_REFERENCE_ID",
                "29c31f6e158c4c8f84c14f9f3d8ba008",
            ),
            fish_audio_model=os.getenv("FISH_AUDIO_MODEL", "s3-pro"),
        )


settings = Settings.from_environment()
