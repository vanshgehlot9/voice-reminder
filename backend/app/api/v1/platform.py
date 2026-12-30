from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.api.v1.auth_users import ensure_profile
from app.core.database import get_db
from app.core.security import AuthenticatedUser, get_current_user, require_admin
from app.models.entities import (
    AuditLog,
    Companion,
    Conversation,
    Habit,
    JournalEntry,
    Meal,
    MedicineItem,
    Memory,
    MoodEntry,
    Note,
    NotificationItem,
    NotificationPreference,
    Profile,
    Project,
    Reminder,
    Task,
)

router = APIRouter(tags=["Memory, Notifications, Privacy, Search & Admin"])


# ── AI Memory (consent-based & user-controlled) ──────────────────────────────

class MemoryCreate(BaseModel):
    category: str = "preference"
    content: str = Field(min_length=1, max_length=2000)
    source: str = "user_approved"
    consent_granted: bool = True


@router.get("/memory")
def list_memories(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    items = db.query(Memory).filter_by(user_id=user.user_id).order_by(Memory.updated_at.desc()).all()
    return {
        "items": [
            {"id": m.id, "category": m.category, "content": m.content, "source": m.source, "consent_granted": m.consent_granted}
            for m in items
        ]
    }


@router.post("/memory", status_code=status.HTTP_201_CREATED)
def create_memory(body: MemoryCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    if not body.consent_granted:
        raise HTTPException(status_code=400, detail="Explicit consent is required to store long-term memories.")
    m = Memory(user_id=user.user_id, **body.model_dump())
    db.add(m)
    db.commit()
    db.refresh(m)
    return {"id": m.id, "category": m.category}


@router.delete("/memory/{memory_id}")
def delete_memory(memory_id: str, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    m = db.query(Memory).filter_by(id=memory_id, user_id=user.user_id).first()
    if not m:
        raise HTTPException(status_code=404, detail="Memory not found.")
    db.delete(m)
    db.commit()
    return {"deleted": True}


@router.delete("/memory")
def clear_all_memories(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    deleted = db.query(Memory).filter_by(user_id=user.user_id).delete()
    db.commit()
    return {"deleted_count": deleted}


# ── Notifications ────────────────────────────────────────────────────────────

@router.get("/notifications")
def list_notifications(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    items = db.query(NotificationItem).filter_by(user_id=user.user_id).order_by(NotificationItem.created_at.desc()).limit(100).all()
    return {
        "unread_count": sum(1 for n in items if not n.is_read),
        "items": [
            {"id": n.id, "category": n.category, "title": n.title, "body": n.body, "is_read": n.is_read, "created_at": n.created_at.isoformat()}
            for n in items
        ],
    }


@router.get("/notifications/preferences")
def get_notification_preferences(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    pref = db.query(NotificationPreference).filter_by(user_id=user.user_id).first()
    if not pref:
        pref = NotificationPreference(user_id=user.user_id)
        db.add(pref)
        db.commit()
        db.refresh(pref)
    return {
        "allow_all": pref.allow_all,
        "reminders_enabled": pref.reminders_enabled,
        "tasks_enabled": pref.tasks_enabled,
        "medicine_enabled": pref.medicine_enabled,
        "habits_enabled": pref.habits_enabled,
        "daily_summary_enabled": pref.daily_summary_enabled,
        "hide_sensitive_previews": pref.hide_sensitive_previews,
    }


# ── Privacy Data Export ──────────────────────────────────────────────────────

@router.get("/privacy/export")
def export_my_data(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    profile = db.get(Profile, user.user_id)
    db.add(AuditLog(user_id=user.user_id, action="privacy.export", resource="all"))
    db.commit()
    return {
        "profile": {"id": profile.id, "display_name": profile.display_name, "email": profile.email},
        "tasks": [t.title for t in db.query(Task).filter_by(user_id=user.user_id, is_deleted=False).all()],
        "reminders": [r.title for r in db.query(Reminder).filter_by(user_id=user.user_id, is_deleted=False).all()],
        "notes": [n.title for n in db.query(Note).filter_by(user_id=user.user_id, is_deleted=False).all()],
        "habits": [h.title for h in db.query(Habit).filter_by(user_id=user.user_id, is_deleted=False).all()],
        "memories": [m.content for m in db.query(Memory).filter_by(user_id=user.user_id).all()],
        "meals": [m.name for m in db.query(Meal).filter_by(user_id=user.user_id, is_deleted=False).all()],
        "medicines": [m.name for m in db.query(MedicineItem).filter_by(user_id=user.user_id, is_deleted=False).all()],
        "mood_entries_count": db.query(MoodEntry).filter_by(user_id=user.user_id, is_deleted=False).count(),
        "journal_entries_count": db.query(JournalEntry).filter_by(user_id=user.user_id, is_deleted=False).count(),
    }


# ── Unified Search (strictly user-scoped) ────────────────────────────────────

@router.get("/search")
def unified_search(
    q: str = Query(min_length=1, max_length=200),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    like = f"%{q.strip()}%"
    return {
        "query": q,
        "tasks": [{"id": t.id, "title": t.title} for t in db.query(Task).filter(Task.user_id == user.user_id, Task.is_deleted.is_(False), Task.title.ilike(like)).limit(20).all()],
        "reminders": [{"id": r.id, "title": r.title} for r in db.query(Reminder).filter(Reminder.user_id == user.user_id, Reminder.is_deleted.is_(False), Reminder.title.ilike(like)).limit(20).all()],
        "notes": [{"id": n.id, "title": n.title} for n in db.query(Note).filter(Note.user_id == user.user_id, Note.is_deleted.is_(False), Note.title.ilike(like)).limit(20).all()],
        "conversations": [{"id": c.id, "title": c.title} for c in db.query(Conversation).filter(Conversation.user_id == user.user_id, Conversation.is_deleted.is_(False), Conversation.title.ilike(like)).limit(20).all()],
        "projects": [{"id": p.id, "name": p.name} for p in db.query(Project).filter(Project.user_id == user.user_id, Project.is_deleted.is_(False), Project.name.ilike(like)).limit(20).all()],
        "habits": [{"id": h.id, "title": h.title} for h in db.query(Habit).filter(Habit.user_id == user.user_id, Habit.is_deleted.is_(False), Habit.title.ilike(like)).limit(20).all()],
        "companions": [{"id": c.id, "name": c.name} for c in db.query(Companion).filter(Companion.is_system.is_(True), Companion.name.ilike(like)).limit(20).all()],
    }


# ── Admin Operations (RBAC protected) ────────────────────────────────────────

@router.get("/admin/health")
def admin_health(
    _admin: AuthenticatedUser = Depends(require_admin),
    db: Session = Depends(get_db),
):
    return {
        "status": "ok",
        "profiles_count": db.query(Profile).count(),
        "companions_count": db.query(Companion).count(),
    }
