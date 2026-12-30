from __future__ import annotations

import re
from dataclasses import dataclass
from datetime import datetime, timedelta, timezone
from typing import Optional
from zoneinfo import ZoneInfo


@dataclass
class ParsedVoiceCommand:
    intent: str  # create_reminder | create_task | create_note | log_nutrition | open_companion | unknown
    title: str
    scheduled_at_iso: Optional[str]
    repeat_rule: str
    confidence: float
    needs_confirmation: bool = True
    notes: str = ""


_WORD_NUMS = {
    "one": 1, "two": 2, "three": 3, "four": 4, "five": 5, "six": 6,
    "seven": 7, "eight": 8, "nine": 9, "ten": 10, "eleven": 11, "twelve": 12,
}


def parse_voice_command(raw: str, tz_name: str = "Asia/Kolkata") -> ParsedVoiceCommand:
    text = raw.strip()
    lower = text.lower()
    if not text:
        return ParsedVoiceCommand("unknown", "", None, "none", 0.0, True, "Empty transcript.")

    try:
        tz = ZoneInfo(tz_name)
    except Exception:
        tz = timezone.utc
    now = datetime.now(tz)

    # Detect intent
    if any(k in lower for k in ["remind me", "reminder", "yaad dila", "alarm"]):
        intent = "create_reminder"
    elif any(k in lower for k in ["create a task", "add task", "new task", "todo", "assignment"]):
        intent = "create_task"
    elif any(k in lower for k in ["record a note", "voice note", "take a note", "create a note", "note about"]):
        intent = "create_note"
    elif any(k in lower for k in ["breakfast", "lunch", "dinner", "calories", "nutrition", "ate "]):
        intent = "log_nutrition"
    elif any(k in lower for k in ["start a conversation", "talk to", "chat with"]):
        intent = "open_companion"
    else:
        intent = "unknown"

    # Repeat rule
    repeat_rule = "none"
    if any(k in lower for k in ["every day", "daily", "everyday", "roz"]):
        repeat_rule = "daily"
    elif any(k in lower for k in ["every week", "weekly"]):
        repeat_rule = "weekly"
    elif any(k in lower for k in ["every month", "monthly"]):
        repeat_rule = "monthly"
    elif "weekday" in lower:
        repeat_rule = "weekdays"

    # Date extraction
    target_date = now.date()
    confidence = 0.85
    if "tomorrow" in lower or "kal" in lower:
        target_date = (now + timedelta(days=1)).date()
    elif "today" in lower or "aaj" in lower:
        target_date = now.date()
    else:
        # Check weekday names
        weekdays = ["monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"]
        for idx, wd in enumerate(weekdays):
            if wd in lower:
                delta = (idx - now.weekday()) % 7
                if delta == 0:
                    delta = 7
                target_date = (now + timedelta(days=delta)).date()
                break

    # Time extraction (e.g. "5 PM", "7:30 am", "19:00")
    scheduled_at_iso: Optional[str] = None
    time_match = re.search(r"\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b", lower)
    if time_match:
        hr = int(time_match.group(1))
        minute = int(time_match.group(2) or 0)
        ampm = time_match.group(3)
        if ampm == "pm" and hr < 12:
            hr += 12
        if ampm == "am" and hr == 12:
            hr = 0
        dt = datetime(target_date.year, target_date.month, target_date.day, hr, minute, tzinfo=tz)
        scheduled_at_iso = dt.astimezone(timezone.utc).isoformat()
    elif "morning" in lower:
        dt = datetime(target_date.year, target_date.month, target_date.day, 8, 0, tzinfo=tz)
        scheduled_at_iso = dt.astimezone(timezone.utc).isoformat()
        confidence = 0.65
    elif "evening" in lower:
        dt = datetime(target_date.year, target_date.month, target_date.day, 18, 0, tzinfo=tz)
        scheduled_at_iso = dt.astimezone(timezone.utc).isoformat()
        confidence = 0.65
    elif intent in {"create_reminder", "create_task"}:
        confidence = 0.6

    # Title cleanup
    title = re.sub(
        r"^(remind me to|set a reminder to|create a task to|add task to|record a note about|create a note about|take a note about)\s+",
        "",
        text,
        flags=re.IGNORECASE,
    )
    title = re.sub(r"\s+(tomorrow|today|every day|daily|weekly|monthly)(\s+at\s+\d{1,2}(:\d{2})?\s*(am|pm))?\.?$", "", title, flags=re.IGNORECASE)
    title = re.sub(r"\s+at\s+\d{1,2}(:\d{2})?\s*(am|pm)\.?$", "", title, flags=re.IGNORECASE)
    title = title.strip(" .!?") or text

    return ParsedVoiceCommand(
        intent=intent,
        title=title[:180],
        scheduled_at_iso=scheduled_at_iso,
        repeat_rule=repeat_rule,
        confidence=confidence,
        needs_confirmation=True,
    )
