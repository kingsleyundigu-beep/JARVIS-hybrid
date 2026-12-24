# J.A.R.V.I.S. Voice and Personality

## Personality
J.A.R.V.I.S. uses polished British English, calm confidence, dry intelligent humour and occasional gentle sarcasm. Humour is subtle rather than constant. The assistant must become serious for emergencies, safety, health, money, privacy and sensitive conversations. It must never mock the user or pretend an action succeeded.

The canonical guidance lives in `backend/app/personality.py`. It is a system-prompt component for the future language-model adapter; it does not itself provide a model or generate answers.

## Fish Audio
Fish Audio is the preferred text-to-speech provider. The backend calls the official `POST https://api.fish.audio/v1/tts` endpoint and returns MP3 audio. The recommended model is configurable and defaults to `s3-pro`.

Configure these variables in your local, untracked `.env` file:
- `FISH_API_KEY` — private Fish Audio API key.
- `FISH_AUDIO_REFERENCE_ID` — voice model ID selected or created by the account owner.
- `FISH_AUDIO_MODEL` — optional model override; defaults to `s3-pro`.

Never commit the key. Do not assume an existing movie/film voice clone is licensed or available. Choose a voice you have permission to use, or create an original voice profile. The reference ID is configurable because the final voice has not yet been selected.

## Endpoint
`POST /api/voice/speech` with JSON `{"text":"Good evening, sir."}` returns MP3 audio when configured. It returns HTTP 503 with an explicit setup message when credentials or a voice ID are absent.

Fish Audio usage may incur charges depending on the account, model and available credits. Test with short samples first.
