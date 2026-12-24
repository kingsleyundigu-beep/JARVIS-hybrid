import os

import httpx


FISH_TTS_URL = "https://api.fish.audio/v1/tts"


class FishAudioNotConfiguredError(RuntimeError):
    """Raised when Fish Audio credentials or voice settings are absent."""


class FishAudioError(RuntimeError):
    """Raised when Fish Audio cannot generate speech."""


class FishAudioService:
    def __init__(self) -> None:
        self.api_key = os.getenv("FISH_API_KEY", "").strip()
        self.reference_id = os.getenv("FISH_AUDIO_REFERENCE_ID", "").strip()
        self.model = os.getenv("FISH_AUDIO_MODEL", "s3-pro").strip() or "s3-pro"

    async def synthesize(self, text: str) -> bytes:
        if not self.api_key:
            raise FishAudioNotConfiguredError(
                "Fish Audio is not configured. Set FISH_API_KEY in your local .env file."
            )
        if not self.reference_id:
            raise FishAudioNotConfiguredError(
                "Choose your Fish Audio J.A.R.V.I.S. voice and set "
                "FISH_AUDIO_REFERENCE_ID in your local .env file."
            )

        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
            "model": self.model,
        }
        payload = {
            "text": text,
            "reference_id": self.reference_id,
            "format": "mp3",
        }
        try:
            async with httpx.AsyncClient(timeout=45.0) as client:
                response = await client.post(FISH_TTS_URL, headers=headers, json=payload)
            response.raise_for_status()
            if not response.content:
                raise FishAudioError("Fish Audio returned an empty audio response.")
            return response.content
        except httpx.HTTPStatusError as exc:
            raise FishAudioError(
                f"Fish Audio request failed with HTTP {exc.response.status_code}."
            ) from exc
        except httpx.HTTPError as exc:
            raise FishAudioError("Could not connect to Fish Audio.") from exc
