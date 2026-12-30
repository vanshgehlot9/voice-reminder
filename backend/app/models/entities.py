from __future__ import annotations

import uuid
from datetime import datetime, timezone

from sqlalchemy import (
    Boolean,
    DateTime,
    Float,
    ForeignKey,
    Index,
    Integer,
    JSON,
    String,
    Text,
    UniqueConstraint,
)
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.core.database import Base


def _uuid() -> str:
    return str(uuid.uuid4())


def _utcnow() -> datetime:
    return datetime.now(timezone.utc)


class TimestampMixin:
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_utcnow, nullable=False)
    updated_at: Mapped[datetime] = mapped_column(
        DateTime(timezone=True), default=_utcnow, onupdate=_utcnow, nullable=False
    )


class SoftDeleteMixin:
    is_deleted: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False, index=True)
    deleted_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)


# ── 1. Users, Preferences, Devices ───────────────────────────────────────────

class Profile(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "profiles"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)  # Supabase auth.users.id
    display_name: Mapped[str] = mapped_column(String(120), default="", nullable=False)
    email: Mapped[str] = mapped_column(String(255), default="", nullable=False, index=True)
    phone: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    bio: Mapped[str] = mapped_column(String(500), default="", nullable=False)
    avatar_url: Mapped[str | None] = mapped_column(String(512), nullable=True)
    preferred_language: Mapped[str] = mapped_column(String(16), default="en-IN", nullable=False)
    timezone: Mapped[str] = mapped_column(String(64), default="Asia/Kolkata", nullable=False)
    is_guest: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    default_companion_id: Mapped[str | None] = mapped_column(
        String(64),
        ForeignKey("companions.id", use_alter=True, name="fk_profile_default_companion"),
        nullable=True,
    )


class UserPreference(Base, TimestampMixin):
    __tablename__ = "user_preferences"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), unique=True, index=True)
    theme: Mapped[str] = mapped_column(String(16), default="light", nullable=False)  # light|dark|system
    font_size: Mapped[str] = mapped_column(String(16), default="medium", nullable=False)
    layout_density: Mapped[str] = mapped_column(String(16), default="comfortable", nullable=False)
    wake_word_enabled: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    wake_word_phrase: Mapped[str] = mapped_column(String(64), default="RHIVII", nullable=False)
    voice_id: Mapped[str] = mapped_column(String(64), default="mira", nullable=False)
    voice_speed: Mapped[float] = mapped_column(Float, default=1.0, nullable=False)
    voice_volume: Mapped[float] = mapped_column(Float, default=1.0, nullable=False)
    ai_response_style: Mapped[str] = mapped_column(String(32), default="balanced", nullable=False)
    ai_personality_traits: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    memory_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    use_chat_history_context: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


class CalendarPreference(Base, TimestampMixin):
    __tablename__ = "calendar_preferences"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), unique=True, index=True)
    preview_mode: Mapped[str] = mapped_column(String(16), default="WEEK", nullable=False)  # WEEK|MONTH|COMPACT


class UserDevice(Base, TimestampMixin):
    __tablename__ = "user_devices"
    __table_args__ = (UniqueConstraint("user_id", "fcm_token", name="uq_user_fcm_token"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    fcm_token: Mapped[str] = mapped_column(String(512), nullable=False)
    platform: Mapped[str] = mapped_column(String(16), default="android", nullable=False)
    device_name: Mapped[str] = mapped_column(String(120), default="", nullable=False)
    is_active: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


# ── 2. AI Companions & Chat ──────────────────────────────────────────────────

class Companion(Base, TimestampMixin):
    __tablename__ = "companions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    slug: Mapped[str] = mapped_column(String(64), unique=True, index=True, nullable=False)
    name: Mapped[str] = mapped_column(String(100), nullable=False)
    tagline: Mapped[str] = mapped_column(String(200), default="", nullable=False)
    description: Mapped[str] = mapped_column(Text, default="", nullable=False)
    personality: Mapped[str] = mapped_column(String(100), default="Warm", nullable=False)
    tone: Mapped[str] = mapped_column(String(100), default="Warm & Natural", nullable=False)
    category: Mapped[str] = mapped_column(String(64), default="Friendly", nullable=False, index=True)
    system_instructions: Mapped[str] = mapped_column(Text, default="", nullable=False)  # NEVER exposed via public API
    avatar_ref: Mapped[str] = mapped_column(String(128), default="", nullable=False)
    voice_config: Mapped[dict] = mapped_column(JSON, default=dict, nullable=False)
    model_config_json: Mapped[dict] = mapped_column(JSON, default=dict, nullable=False)
    capabilities: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    is_available: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    is_system: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    owner_user_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), nullable=True)


class CompanionFavourite(Base, TimestampMixin):
    __tablename__ = "companion_favourites"
    __table_args__ = (UniqueConstraint("user_id", "companion_id", name="uq_user_companion_fav"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    companion_id: Mapped[str] = mapped_column(String(64), ForeignKey("companions.id", ondelete="CASCADE"), index=True)


class Conversation(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "conversations"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    companion_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("companions.id"), nullable=True, index=True)
    title: Mapped[str] = mapped_column(String(200), default="New Conversation", nullable=False)
    is_archived: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    is_favourite: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    messages: Mapped[list["Message"]] = relationship(back_populates="conversation", cascade="all, delete-orphan")


class Message(Base, TimestampMixin):
    __tablename__ = "messages"
    __table_args__ = (Index("ix_messages_conv_created", "conversation_id", "created_at"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    conversation_id: Mapped[str] = mapped_column(String(64), ForeignKey("conversations.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    role: Mapped[str] = mapped_column(String(16), nullable=False)  # user|assistant|system
    content: Mapped[str] = mapped_column(Text, nullable=False)
    attachments: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    model_used: Mapped[str] = mapped_column(String(64), default="", nullable=False)
    token_usage: Mapped[int] = mapped_column(Integer, default=0, nullable=False)
    conversation: Mapped[Conversation] = relationship(back_populates="messages")


# ── 3. Voice Sessions & Transcripts ──────────────────────────────────────────

class VoiceSession(Base, TimestampMixin):
    __tablename__ = "voice_sessions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    audio_storage_path: Mapped[str | None] = mapped_column(String(512), nullable=True)
    language: Mapped[str] = mapped_column(String(16), default="en-IN", nullable=False)
    duration_seconds: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    status: Mapped[str] = mapped_column(String(32), default="pending", nullable=False)


class VoiceTranscript(Base, TimestampMixin):
    __tablename__ = "voice_transcripts"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    session_id: Mapped[str] = mapped_column(String(64), ForeignKey("voice_sessions.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    raw_transcript: Mapped[str] = mapped_column(Text, default="", nullable=False)
    edited_transcript: Mapped[str | None] = mapped_column(Text, nullable=True)
    parsed_intent: Mapped[str] = mapped_column(String(64), default="unknown", nullable=False)
    extracted_entities: Mapped[dict] = mapped_column(JSON, default=dict, nullable=False)
    confidence: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    confirmed: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)


# ── 4. Personal Tracker: Habits & Goals ──────────────────────────────────────

class Habit(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "habits"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(160), nullable=False)
    category: Mapped[str] = mapped_column(String(64), default="Custom", nullable=False)
    frequency: Mapped[str] = mapped_column(String(32), default="Daily", nullable=False)
    selected_weekdays: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    target_value: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    unit: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    reminder_time: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    start_date: Mapped[str] = mapped_column(String(16), default="", nullable=False)


class HabitLog(Base, TimestampMixin):
    __tablename__ = "habit_logs"
    __table_args__ = (UniqueConstraint("habit_id", "day_key", name="uq_habit_day_log"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    habit_id: Mapped[str] = mapped_column(String(64), ForeignKey("habits.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    day_key: Mapped[str] = mapped_column(String(16), nullable=False, index=True)
    value: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    completed: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)


class Goal(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "goals"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(200), nullable=False)
    description: Mapped[str] = mapped_column(Text, default="", nullable=False)
    target_value: Mapped[float] = mapped_column(Float, default=1.0, nullable=False)
    current_value: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    unit: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    deadline: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    is_completed: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)


# ── 5. Tasks, Projects & Reminders ───────────────────────────────────────────

class Task(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "tasks"
    __table_args__ = (Index("ix_tasks_user_due", "user_id", "due_at"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(240), nullable=False)
    description: Mapped[str] = mapped_column(Text, default="", nullable=False)
    category: Mapped[str] = mapped_column(String(64), default="Personal", nullable=False)
    priority: Mapped[str] = mapped_column(String(16), default="medium", nullable=False)  # low|medium|high
    status: Mapped[str] = mapped_column(String(24), default="pending", nullable=False)  # pending|completed
    due_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    timezone: Mapped[str] = mapped_column(String(64), default="UTC", nullable=False)
    repeat_rule: Mapped[str] = mapped_column(String(64), default="none", nullable=False)
    notify_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    completed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)


class Project(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "projects"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    name: Mapped[str] = mapped_column(String(200), nullable=False)
    description: Mapped[str] = mapped_column(Text, default="", nullable=False)
    status: Mapped[str] = mapped_column(String(24), default="active", nullable=False)
    deadline: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)


class ProjectTask(Base, TimestampMixin):
    __tablename__ = "project_tasks"
    __table_args__ = (UniqueConstraint("project_id", "task_id", name="uq_project_task"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    project_id: Mapped[str] = mapped_column(String(64), ForeignKey("projects.id", ondelete="CASCADE"), index=True)
    task_id: Mapped[str] = mapped_column(String(64), ForeignKey("tasks.id", ondelete="CASCADE"), index=True)


class Reminder(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "reminders"
    __table_args__ = (Index("ix_reminders_user_sched", "user_id", "scheduled_at"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(240), nullable=False)
    description: Mapped[str] = mapped_column(Text, default="", nullable=False)
    category: Mapped[str] = mapped_column(String(64), default="Personal", nullable=False)
    scheduled_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), nullable=False)
    timezone: Mapped[str] = mapped_column(String(64), default="UTC", nullable=False)
    repeat_rule: Mapped[str] = mapped_column(String(64), default="none", nullable=False)
    is_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    is_completed: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    completed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    snoozed_until: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)


# ── 6. Notes & Attachments ───────────────────────────────────────────────────

class Note(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "notes"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(240), nullable=False)
    content: Mapped[str] = mapped_column(Text, default="", nullable=False)
    transcript: Mapped[str] = mapped_column(Text, default="", nullable=False)
    category: Mapped[str] = mapped_column(String(64), default="Personal", nullable=False)
    tags: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    is_pinned: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    is_archived: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    is_favourite: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    audio_storage_path: Mapped[str | None] = mapped_column(String(512), nullable=True)
    audio_duration_seconds: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)


class NoteAttachment(Base, TimestampMixin):
    __tablename__ = "note_attachments"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    note_id: Mapped[str] = mapped_column(String(64), ForeignKey("notes.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    storage_path: Mapped[str] = mapped_column(String(512), nullable=False)
    mime_type: Mapped[str] = mapped_column(String(128), default="application/octet-stream", nullable=False)
    size_bytes: Mapped[int] = mapped_column(Integer, default=0, nullable=False)


# ── 7. Nutrition & Calories ──────────────────────────────────────────────────

class FoodItem(Base, TimestampMixin):
    __tablename__ = "food_items"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    name: Mapped[str] = mapped_column(String(160), nullable=False, index=True)
    serving_size: Mapped[str] = mapped_column(String(64), default="1 serving", nullable=False)
    calories: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    protein_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    carbs_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    fat_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    source: Mapped[str] = mapped_column(String(64), default="estimated", nullable=False)
    is_estimated: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    owner_user_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), nullable=True)


class Meal(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "meals"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    day_key: Mapped[str] = mapped_column(String(16), nullable=False, index=True)
    category: Mapped[str] = mapped_column(String(32), default="Breakfast", nullable=False)
    name: Mapped[str] = mapped_column(String(200), nullable=False)
    meal_time: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    total_calories: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    total_protein_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    total_carbs_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    total_fat_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    is_estimated: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


class MealEntryItem(Base, TimestampMixin):
    __tablename__ = "meal_entries"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    meal_id: Mapped[str] = mapped_column(String(64), ForeignKey("meals.id", ondelete="CASCADE"), index=True)
    food_item_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("food_items.id"), nullable=True)
    name: Mapped[str] = mapped_column(String(160), nullable=False)
    quantity: Mapped[float] = mapped_column(Float, default=1.0, nullable=False)
    calories: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    protein_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    carbs_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    fat_g: Mapped[float] = mapped_column(Float, default=0.0, nullable=False)
    is_estimated: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


# ── 8. Medicine Reminders ────────────────────────────────────────────────────

class MedicineItem(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "medicine_items"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    name: Mapped[str] = mapped_column(String(200), nullable=False)
    dosage_text: Mapped[str] = mapped_column(String(100), default="", nullable=False)
    instructions: Mapped[str] = mapped_column(Text, default="", nullable=False)
    is_paused: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)


class MedicineSchedule(Base, TimestampMixin):
    __tablename__ = "medicine_schedules"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    medicine_id: Mapped[str] = mapped_column(String(64), ForeignKey("medicine_items.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    frequency: Mapped[str] = mapped_column(String(32), default="Daily", nullable=False)
    scheduled_times: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    selected_weekdays: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    start_date: Mapped[str] = mapped_column(String(16), default="", nullable=False)
    end_date: Mapped[str] = mapped_column(String(16), default="", nullable=False)


class MedicineLog(Base, TimestampMixin):
    __tablename__ = "medicine_logs"
    __table_args__ = (UniqueConstraint("medicine_id", "day_key", "scheduled_time", name="uq_med_dose_log"),)

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    medicine_id: Mapped[str] = mapped_column(String(64), ForeignKey("medicine_items.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    day_key: Mapped[str] = mapped_column(String(16), nullable=False, index=True)
    scheduled_time: Mapped[str] = mapped_column(String(32), nullable=False)
    status: Mapped[str] = mapped_column(String(16), nullable=False)  # taken|skipped|missed


# ── 9. Emotional Support ─────────────────────────────────────────────────────

class MoodEntry(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "mood_entries"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    day_key: Mapped[str] = mapped_column(String(16), nullable=False, index=True)
    mood: Mapped[str] = mapped_column(String(32), nullable=False)
    tags: Mapped[list] = mapped_column(JSON, default=list, nullable=False)
    note: Mapped[str] = mapped_column(Text, default="", nullable=False)


class JournalEntry(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "journal_entries"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    day_key: Mapped[str] = mapped_column(String(16), nullable=False, index=True)
    title: Mapped[str] = mapped_column(String(200), default="Reflection", nullable=False)
    content: Mapped[str] = mapped_column(Text, default="", nullable=False)
    prompt_used: Mapped[str] = mapped_column(String(300), default="", nullable=False)
    mood: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    tags: Mapped[list] = mapped_column(JSON, default=list, nullable=False)


class BreathingSession(Base, TimestampMixin):
    __tablename__ = "breathing_sessions"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    exercise_type: Mapped[str] = mapped_column(String(64), default="box_breathing", nullable=False)
    duration_seconds: Mapped[int] = mapped_column(Integer, default=60, nullable=False)


# ── 10. Devotional Space ─────────────────────────────────────────────────────

class DevotionalRoutine(Base, TimestampMixin, SoftDeleteMixin):
    __tablename__ = "devotional_routines"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(160), nullable=False)
    phrase: Mapped[str] = mapped_column(String(300), default="", nullable=False)
    scheduled_time: Mapped[str] = mapped_column(String(32), default="7:00 AM", nullable=False)
    frequency: Mapped[str] = mapped_column(String(32), default="Daily", nullable=False)
    repetition_target: Mapped[int] = mapped_column(Integer, default=108, nullable=False)
    audio_storage_path: Mapped[str | None] = mapped_column(String(512), nullable=True)
    is_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


class DevotionalLog(Base, TimestampMixin):
    __tablename__ = "devotional_logs"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    routine_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("devotional_routines.id", ondelete="SET NULL"), nullable=True)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(160), nullable=False)
    day_key: Mapped[str] = mapped_column(String(16), nullable=False, index=True)
    repetitions: Mapped[int] = mapped_column(Integer, default=0, nullable=False)
    minutes_spent: Mapped[int] = mapped_column(Integer, default=0, nullable=False)


# ── 11. AI Memory ────────────────────────────────────────────────────────────

class Memory(Base, TimestampMixin):
    __tablename__ = "memories"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    category: Mapped[str] = mapped_column(String(64), default="preference", nullable=False)
    content: Mapped[str] = mapped_column(Text, nullable=False)
    source: Mapped[str] = mapped_column(String(120), default="user_approved", nullable=False)
    consent_granted: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


# ── 12. Notifications & Audit Logs ───────────────────────────────────────────

class NotificationPreference(Base, TimestampMixin):
    __tablename__ = "notification_preferences"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), unique=True, index=True)
    allow_all: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    reminders_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    tasks_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    medicine_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    habits_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    daily_summary_enabled: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)
    hide_sensitive_previews: Mapped[bool] = mapped_column(Boolean, default=True, nullable=False)


class NotificationItem(Base, TimestampMixin):
    __tablename__ = "notifications"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    category: Mapped[str] = mapped_column(String(32), default="system", nullable=False)
    title: Mapped[str] = mapped_column(String(200), nullable=False)
    body: Mapped[str] = mapped_column(Text, default="", nullable=False)
    is_read: Mapped[bool] = mapped_column(Boolean, default=False, nullable=False)
    dedup_key: Mapped[str | None] = mapped_column(String(128), unique=True, nullable=True)


class NotificationDeliveryLog(Base, TimestampMixin):
    __tablename__ = "notification_delivery_logs"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    notification_id: Mapped[str] = mapped_column(String(64), ForeignKey("notifications.id", ondelete="CASCADE"), index=True)
    device_id: Mapped[str | None] = mapped_column(String(64), ForeignKey("user_devices.id", ondelete="SET NULL"), nullable=True)
    status: Mapped[str] = mapped_column(String(24), default="queued", nullable=False)  # queued|sent|failed
    error_message: Mapped[str] = mapped_column(Text, default="", nullable=False)


class AuditLog(Base, TimestampMixin):
    __tablename__ = "audit_logs"

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str | None] = mapped_column(String(64), nullable=True, index=True)
    action: Mapped[str] = mapped_column(String(120), nullable=False)
    resource: Mapped[str] = mapped_column(String(120), default="", nullable=False)
    details: Mapped[dict] = mapped_column(JSON, default=dict, nullable=False)


# ── 13. Cloudinary Storage Assets Metadata ───────────────────────────────────

class StorageAsset(Base, TimestampMixin):
    __tablename__ = "storage_assets"
    __table_args__ = (
        Index("ix_storage_assets_user_cat", "user_id", "asset_category"),
        Index("ix_storage_assets_public_id", "public_id"),
    )

    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=_uuid)
    user_id: Mapped[str] = mapped_column(String(64), ForeignKey("profiles.id", ondelete="CASCADE"), index=True)
    asset_id: Mapped[str] = mapped_column(String(128), unique=True, index=True, nullable=False)
    public_id: Mapped[str] = mapped_column(String(512), unique=True, nullable=False)
    resource_type: Mapped[str] = mapped_column(String(24), nullable=False)  # image|video|raw
    asset_category: Mapped[str] = mapped_column(String(64), nullable=False)
    original_filename: Mapped[str] = mapped_column(String(255), default="", nullable=False)
    format: Mapped[str] = mapped_column(String(32), default="", nullable=False)
    mime_type: Mapped[str] = mapped_column(String(128), default="application/octet-stream", nullable=False)
    file_size: Mapped[int] = mapped_column(Integer, default=0, nullable=False)
    width: Mapped[int | None] = mapped_column(Integer, nullable=True)
    height: Mapped[int | None] = mapped_column(Integer, nullable=True)
    duration: Mapped[float | None] = mapped_column(Float, nullable=True)
    access_type: Mapped[str] = mapped_column(String(24), default="authenticated", nullable=False)  # public|authenticated
    secure_url: Mapped[str] = mapped_column(String(1024), default="", nullable=False)
