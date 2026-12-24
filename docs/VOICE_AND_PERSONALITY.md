# J.A.R.V.I.S. Voice and Personality

## Personality
J.A.R.V.I.S. uses polished British English, calm confidence, dry intelligent humour and occasional gentle sarcasm. Humour is subtle rather than constant. It should be witty and observant, never rude or mocking. It becomes serious for emergencies, safety, health, money, privacy and sensitive conversations. It must never pretend an action succeeded.

The canonical guidance lives in `backend/app/personality.py`. It is ready to be supplied to the language-model adapter; it does not itself provide a language model or generate answers.

## Fish Audio
Fish Audio is the preferred text-to-speech provider. The backend calls the official `POST https://api.fish.audio/v1/tts` endpoint and returns MP3 audio.

- Voice reference ID: `29c31f6e158c4c8f84c14f9f3d8ba008`
- Initial synthesis model: `s3-pro`
- Backend endpoint: `POST /api/voice/speech`

The voice reference ID is a model identifier, not an API credential. The backend reads:
- `FISH_API_KEY` — private Fish Audio API key.
- `FISH_AUDIO_REFERENCE_ID` — voice model ID (defaults to the ID above).
- `FISH_AUDIO_MODEL` — synthesis model (defaults to `s3-pro`).

Keep the API key only in your local, untracked `.env` file or a deployment secret manager. Never commit it or send it to Android clients. A valid API key with permission to use the selected voice is required; the service has not yet been authenticated or live-tested with your Fish Audio account.

## API behavior
Send JSON `{"text":"Good evening, sir."}` to `/api/voice/speech`. When configured, it returns MP3 audio. It returns HTTP 503 with a clear setup message when the API key is missing and a safe upstream error message when Fish Audio rejects a request.

Fish Audio usage may incur charges depending on account, model and available credits. Start with short test phrases.

## References
- [Fish Audio text-to-speech guide](https://docs.fish.audio/features/text-to-speech)
- [Fish Audio developer quickstart](https://github.com/fishaudio/docs/blob/main/developer-guide/getting-started/quickstart.mdx)
