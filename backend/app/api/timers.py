from fastapi import APIRouter, HTTPException, status
from pydantic import BaseModel, Field

from backend.app.services.timers import timer_store

router = APIRouter(tags=["timers"])


class TimerCreateRequest(BaseModel):
    duration_seconds: int = Field(ge=1, le=86400)
    label: str = Field(default="Timer", min_length=1, max_length=80)


class TimerResponse(BaseModel):
    timer_id: str
    label: str
    duration_seconds: int
    status: str
    remaining_seconds: int


def _response(timer, timer_status: str, remaining: int) -> TimerResponse:
    return TimerResponse(
        timer_id=timer.timer_id,
        label=timer.label,
        duration_seconds=timer.duration_seconds,
        status=timer_status,
        remaining_seconds=remaining,
    )


@router.post("/timers", response_model=TimerResponse, status_code=status.HTTP_201_CREATED)
def create_timer(request: TimerCreateRequest) -> TimerResponse:
    try:
        timer = timer_store.create(request.duration_seconds, request.label)
    except RuntimeError as exc:
        raise HTTPException(status_code=429, detail=str(exc)) from exc
    result = timer_store.get(timer.timer_id)
    assert result is not None
    return _response(*result)


@router.get("/timers/{timer_id}", response_model=TimerResponse)
def get_timer(timer_id: str) -> TimerResponse:
    result = timer_store.get(timer_id)
    if result is None:
        raise HTTPException(status_code=404, detail="Timer not found.")
    return _response(*result)


@router.delete("/timers/{timer_id}", status_code=status.HTTP_204_NO_CONTENT)
def cancel_timer(timer_id: str) -> None:
    if not timer_store.cancel(timer_id):
        raise HTTPException(status_code=404, detail="Timer not found.")
