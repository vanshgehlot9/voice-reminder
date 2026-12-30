from __future__ import annotations

from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.core.database import get_db
from app.core.security import AuthenticatedUser, get_current_user
from app.models.entities import (
    AuditLog,
    CalendarPreference,
    Profile,
    UserDevice,
    UserPreference,
)

router = APIRouter(tags=["Auth, Users & Preferences"])


def ensure_profile(db: Session, user: AuthenticatedUser) -> Profile:
    profile = db.get(Profile, user.user_id)
    if not profile:
        profile = Profile(
            id=user.user_id,
            email=user.email,
            display_name=user.email.split("@")[0] if user.email else "",
        )
        db.add(profile)
        db.flush()
    if not db.query(UserPreference).filter_by(user_id=user.user_id).first():
        db.add(UserPreference(user_id=user.user_id))
    if not db.query(CalendarPreference).filter_by(user_id=user.user_id).first():
        db.add(CalendarPreference(user_id=user.user_id, preview_mode="WEEK"))
    db.commit()
    db.refresh(profile)
    return profile


class ProfileUpdate(BaseModel):
    display_name: Optional[str] = Field(default=None, max_length=120)
    phone: Optional[str] = Field(default=None, max_length=32)
    bio: Optional[str] = Field(default=None, max_length=500)
    avatar_url: Optional[str] = Field(default=None, max_length=512)
    preferred_language: Optional[str] = Field(default=None, max_length=16)
    timezone: Optional[str] = Field(default=None, max_length=64)
    default_companion_id: Optional[str] = None


class PreferencesUpdate(BaseModel):
    theme: Optional[str] = Field(default=None, pattern="^(light|dark|system)$")
    font_size: Optional[str] = Field(default=None, pattern="^(small|medium|large)$")
    layout_density: Optional[str] = Field(default=None, pattern="^(compact|comfortable|spacious)$")
    wake_word_enabled: Optional[bool] = None
    wake_word_phrase: Optional[str] = Field(default=None, max_length=64)
    voice_id: Optional[str] = Field(default=None, max_length=64)
    voice_speed: Optional[float] = Field(default=None, ge=0.5, le=2.0)
    voice_volume: Optional[float] = Field(default=None, ge=0.0, le=1.0)
    ai_response_style: Optional[str] = None
    ai_personality_traits: Optional[list[str]] = None
    memory_enabled: Optional[bool] = None
    use_chat_history_context: Optional[bool] = None


class CalendarPrefUpdate(BaseModel):
    preview_mode: str = Field(pattern="^(WEEK|MONTH|COMPACT)$")


class DeviceRegisterRequest(BaseModel):
    fcm_token: str = Field(min_length=8, max_length=512)
    platform: str = Field(default="android", max_length=16)
    device_name: str = Field(default="", max_length=120)


@router.post("/auth/profile", status_code=status.HTTP_200_OK)
def bootstrap_profile(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    profile = ensure_profile(db, user)
    return {
        "id": profile.id,
        "display_name": profile.display_name,
        "email": profile.email,
        "preferred_language": profile.preferred_language,
        "timezone": profile.timezone,
        "default_companion_id": profile.default_companion_id,
    }


@router.get("/users/me")
def get_me(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    profile = ensure_profile(db, user)
    if profile.is_deleted:
        raise HTTPException(status_code=404, detail="Account has been deleted.")
    return {
        "id": profile.id,
        "display_name": profile.display_name,
        "email": profile.email,
        "phone": profile.phone,
        "bio": profile.bio,
        "avatar_url": profile.avatar_url,
        "preferred_language": profile.preferred_language,
        "timezone": profile.timezone,
        "default_companion_id": profile.default_companion_id,
        "created_at": profile.created_at.isoformat(),
    }


@router.patch("/users/me")
def update_me(
    body: ProfileUpdate,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    profile = ensure_profile(db, user)
    for field, value in body.model_dump(exclude_unset=True).items():
        setattr(profile, field, value)
    db.add(AuditLog(user_id=user.user_id, action="profile.updated", resource="profiles"))
    db.commit()
    db.refresh(profile)
    return {"id": profile.id, "display_name": profile.display_name, "email": profile.email, "updated_at": profile.updated_at.isoformat()}


@router.delete("/users/me", status_code=status.HTTP_200_OK)
def delete_me(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    profile = db.get(Profile, user.user_id)
    if not profile:
        return {"deleted": True}
    # Cascade deletes all owned user records via SQLAlchemy FK ON DELETE CASCADE
    db.add(AuditLog(user_id=user.user_id, action="account.deleted", resource="profiles", details={"at": datetime.now(timezone.utc).isoformat()}))
    db.delete(profile)
    db.commit()
    return {"deleted": True}


@router.get("/preferences")
def get_preferences(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    pref = db.query(UserPreference).filter_by(user_id=user.user_id).first()
    cal_pref = db.query(CalendarPreference).filter_by(user_id=user.user_id).first()
    return {
        "theme": pref.theme,
        "font_size": pref.font_size,
        "layout_density": pref.layout_density,
        "wake_word_enabled": pref.wake_word_enabled,
        "wake_word_phrase": pref.wake_word_phrase,
        "voice_id": pref.voice_id,
        "voice_speed": pref.voice_speed,
        "voice_volume": pref.voice_volume,
        "ai_response_style": pref.ai_response_style,
        "ai_personality_traits": pref.ai_personality_traits,
        "memory_enabled": pref.memory_enabled,
        "use_chat_history_context": pref.use_chat_history_context,
        "calendar_preview_mode": cal_pref.preview_mode if cal_pref else "WEEK",
    }


@router.patch("/preferences")
def update_preferences(
    body: PreferencesUpdate,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    pref = db.query(UserPreference).filter_by(user_id=user.user_id).first()
    for field, value in body.model_dump(exclude_unset=True).items():
        setattr(pref, field, value)
    db.commit()
    return {"updated": True}


@router.get("/preferences/calendar")
def get_calendar_preference(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    cal_pref = db.query(CalendarPreference).filter_by(user_id=user.user_id).first()
    return {"preview_mode": cal_pref.preview_mode if cal_pref else "WEEK"}


@router.put("/preferences/calendar")
def set_calendar_preference(
    body: CalendarPrefUpdate,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    cal_pref = db.query(CalendarPreference).filter_by(user_id=user.user_id).first()
    cal_pref.preview_mode = body.preview_mode
    db.commit()
    return {"preview_mode": cal_pref.preview_mode}


@router.post("/devices", status_code=status.HTTP_201_CREATED)
def register_device(
    body: DeviceRegisterRequest,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    existing = db.query(UserDevice).filter_by(user_id=user.user_id, fcm_token=body.fcm_token).first()
    if existing:
        existing.device_name = body.device_name
        existing.is_active = True
        db.commit()
        return {"id": existing.id, "registered": True}
    dev = UserDevice(
        user_id=user.user_id,
        fcm_token=body.fcm_token,
        platform=body.platform,
        device_name=body.device_name,
    )
    db.add(dev)
    db.commit()
    return {"id": dev.id, "registered": True}
