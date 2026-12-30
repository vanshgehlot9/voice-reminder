from __future__ import annotations

import logging
import re
from typing import Any

_REDACT_PATTERNS = [
    re.compile(r"(sb_secret_[A-Za-z0-9_\-]+)"),
    re.compile(r"(Bearer\s+[A-Za-z0-9\-_\.]+)", re.IGNORECASE),
    re.compile(r"(sk-[A-Za-z0-9_\-]{12,})"),
    re.compile(r"(gsk_[A-Za-z0-9_\-]{12,})"),
    re.compile(r"(AQ\.[A-Za-z0-9_\-]{12,})"),
]


class SecretRedactingFilter(logging.Filter):
    def filter(self, record: logging.LogRecord) -> bool:
        msg = record.getMessage()
        redacted = msg
        for pat in _REDACT_PATTERNS:
            redacted = pat.sub("[REDACTED]", redacted)
        if redacted != msg:
            record.msg = redacted
            record.args = ()
        return True


def configure_logging(debug: bool = False) -> None:
    level = logging.DEBUG if debug else logging.INFO
    root = logging.getLogger()
    root.setLevel(level)
    if not root.handlers:
        handler = logging.StreamHandler()
        handler.setFormatter(
            logging.Formatter("%(asctime)s %(levelname)s [%(name)s] %(message)s")
        )
        root.addHandler(handler)
    redactor = SecretRedactingFilter()
    for h in root.handlers:
        h.addFilter(redactor)


def redact_dict(data: dict[str, Any]) -> dict[str, Any]:
    sensitive = {"password", "token", "secret", "api_key", "authorization", "service_role_key"}
    return {
        k: ("[REDACTED]" if k.lower() in sensitive else v)
        for k, v in data.items()
    }
