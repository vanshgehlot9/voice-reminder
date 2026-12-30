from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass
from typing import Optional

from app.core.config import get_settings


@dataclass
class LLMResult:
    content: str
    model: str
    tokens_used: int = 0
    is_configured: bool = True


class LLMProvider(ABC):
    @abstractmethod
    async def generate(self, system_prompt: str, messages: list[dict[str, str]]) -> LLMResult:
        raise NotImplementedError


class UnconfiguredLLMProvider(LLMProvider):
    async def generate(self, system_prompt: str, messages: list[dict[str, str]]) -> LLMResult:
        return LLMResult(
            content=(
                "AI provider is not configured on this server yet. "
                "Set LLM_PROVIDER and LLM_API_KEY in backend/.env to enable live responses."
            ),
            model="unconfigured",
            tokens_used=0,
            is_configured=False,
        )


def get_llm_provider() -> LLMProvider:
    settings = get_settings()
    provider = settings.llm_provider.lower().strip()
    if provider == "none":
        return UnconfiguredLLMProvider()
    if provider == "gemini":
        api_key = settings.gemini_api_key or settings.llm_api_key
        model = settings.gemini_model or settings.llm_model or "gemini-3.1-flash-lite"
        if not api_key:
            return UnconfiguredLLMProvider()
        return GeminiLLMProvider(api_key=api_key, model=model)
    if provider in {"groq", "openai"} and settings.llm_api_key:
        return OpenAICompatibleLLMProvider(
            provider=provider,
            api_key=settings.llm_api_key,
            model=settings.llm_model,
        )
    return UnconfiguredLLMProvider()


class GeminiLLMProvider(LLMProvider):
    """Google Gemini REST provider (env-only API key, zero extra SDK dependencies)."""

    def __init__(self, api_key: str, model: str = "gemini-3.1-flash-lite") -> None:
        self.api_key = api_key
        self.model = model
        self.endpoint = (
            f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"
        )

    async def generate(self, system_prompt: str, messages: list[dict[str, str]]) -> LLMResult:
        import httpx

        contents = [
            {
                "role": "model" if m.get("role") == "assistant" else "user",
                "parts": [{"text": m.get("content", "")}],
            }
            for m in messages
            if m.get("content")
        ]
        payload: dict = {
            "contents": contents,
            "generationConfig": {"temperature": 0.6},
        }
        if system_prompt:
            payload["systemInstruction"] = {"parts": [{"text": system_prompt}]}

        headers = {
            "Content-Type": "application/json",
            "x-goog-api-key": self.api_key,
        }
        async with httpx.AsyncClient(timeout=30.0) as client:
            resp = await client.post(self.endpoint, json=payload, headers=headers)
            resp.raise_for_status()
            data = resp.json()

        candidates = data.get("candidates") or []
        parts = candidates[0].get("content", {}).get("parts", []) if candidates else []
        text = "".join(p.get("text", "") for p in parts)
        tokens = int(data.get("usageMetadata", {}).get("totalTokenCount", 0))
        return LLMResult(content=text, model=self.model, tokens_used=tokens, is_configured=True)


class OpenAICompatibleLLMProvider(LLMProvider):
    def __init__(self, provider: str, api_key: str, model: str) -> None:
        self.provider = provider
        self.api_key = api_key
        self.model = model
        self.endpoint = (
            "https://api.groq.com/openai/v1/chat/completions"
            if provider == "groq"
            else "https://api.openai.com/v1/chat/completions"
        )

    async def generate(self, system_prompt: str, messages: list[dict[str, str]]) -> LLMResult:
        import httpx

        payload = {
            "model": self.model,
            "messages": [{"role": "system", "content": system_prompt}, *messages],
            "temperature": 0.6,
        }
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
        }
        async with httpx.AsyncClient(timeout=30.0) as client:
            resp = await client.post(self.endpoint, json=payload, headers=headers)
            resp.raise_for_status()
            data = resp.json()
        choice = data["choices"][0]["message"]["content"]
        tokens = int(data.get("usage", {}).get("total_tokens", 0))
        return LLMResult(content=choice, model=self.model, tokens_used=tokens, is_configured=True)


class StorageService:
    """Supabase Storage signed URL & upload validation helper (never exposes service key to clients)."""

    ALLOWED_AUDIO_TYPES = {"audio/mp4", "audio/m4a", "audio/mpeg", "audio/wav", "audio/ogg", "audio/webm"}
    ALLOWED_IMAGE_TYPES = {"image/jpeg", "image/png", "image/webp"}

    @staticmethod
    def validate_upload(mime_type: str, size_bytes: int, kind: str = "audio") -> Optional[str]:
        max_bytes = get_settings().max_upload_mb * 1024 * 1024
        if size_bytes <= 0:
            return "File is empty."
        if size_bytes > max_bytes:
            return f"File exceeds maximum allowed size of {get_settings().max_upload_mb} MB."
        allowed = (
            StorageService.ALLOWED_AUDIO_TYPES
            if kind == "audio"
            else StorageService.ALLOWED_IMAGE_TYPES
        )
        if mime_type.lower() not in allowed:
            return f"Unsupported file type: {mime_type}."
        return None
