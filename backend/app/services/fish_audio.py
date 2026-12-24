import httpx

from backend.app.config import settings


FISH_TTS_URL = "https://api.fish.audio/v1/tts"


class FishAudioNotConfiguredError(RuntimeError):
    """Raised when Fish Audio credentials or voice settings are absent."""


class FishAudioError(RuntimeError):
    """Raised when Fish Audio cannot generate speech."""


class FishAudioService:
    def __init__(self) -> None:
        self.api_key = settings.fish_audio_api_key.strip()
        self.reference_id = settings.fish_audio_reference_id.strip()
        self.model = settings.fish_audio_model.strip() or "s3-pro"

    async def synthesize(self, text: str) -> bytes:
        if not self.api_key:
            raise FishAudioNotConfiguredError(
                "Fish Audio is not configured. Set FISH_API_KEY in your local .env file."
            )
        if not self.reference_id:
            raise FishAudioNotConfiguredError(
                "Set FISH_AUDIO_REFERENCE_ID to the Fish Audio voice you are authorized to use."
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
            async with httpx.AsyncClient(timeout=httpx.Timeout(45.0, connect=10.0)) as client:
                response = await client.post(FISH_TTS_URL, headers=headers, json=payload)
            response.raise_for_status()
            if not response.content:
                raise FishAudioError("Fish Audio returned an empty audio response.")
            return response.content
        except httpx.HTTPStatusError as exc:
            code = exc.response.status_code
            if code == 401:
                message = "Fish Audio rejected the API key. Check your local FISH_API_KEY."
            elif code == 402:
                message = "Fish Audio reports insufficient API credit."
            elif code == 403:
                message = "The Fish Audio API key lacks permission to synthesize speech."
            elif code == 429:
                message = "Fish Audio rate limit reached. Please wait and retry."
            else:
                message = f"Fish Audio request failed with HTTP {code}."
            raise FishAudioError(message) from exc
        except httpx.HTTPError as exc:
            raise FishAudioError("Could not connect to Fish Audio.") from exc
