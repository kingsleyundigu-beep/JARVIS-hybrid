from fastapi import APIRouter, HTTPException, status
from fastapi.responses import Response
from pydantic import BaseModel, Field

from backend.app.services.fish_audio import (
    FishAudioError,
    FishAudioNotConfiguredError,
    FishAudioService,
)

router = APIRouter(tags=["voice"])
fish_audio = FishAudioService()


class SpeechRequest(BaseModel):
    text: str = Field(min_length=1, max_length=2000)


@router.post("/voice/speech")
async def generate_speech(request: SpeechRequest) -> Response:
    try:
        audio = await fish_audio.synthesize(request.text.strip())
    except FishAudioNotConfiguredError as exc:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail=str(exc),
        ) from exc
    except FishAudioError as exc:
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail=str(exc),
        ) from exc

    return Response(content=audio, media_type="audio/mpeg")
