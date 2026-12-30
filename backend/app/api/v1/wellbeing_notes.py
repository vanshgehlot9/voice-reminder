from __future__ import annotations

from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy import or_
from sqlalchemy.orm import Session

from app.api.v1.auth_users import ensure_profile
from app.core.database import get_db
from app.core.security import AuthenticatedUser, get_current_user
from app.models.entities import (
    BreathingSession,
    DevotionalLog,
    DevotionalRoutine,
    FoodItem,
    JournalEntry,
    Meal,
    MedicineItem,
    MedicineLog,
    MedicineSchedule,
    MoodEntry,
    Note,
)

router = APIRouter(tags=["Notes, Nutrition, Medicines, Emotional Support & Devotional"])


# ── Notes ────────────────────────────────────────────────────────────────────

class NoteCreate(BaseModel):
    title: str = Field(min_length=1, max_length=240)
    content: str = ""
    transcript: str = ""
    category: str = "Personal"
    tags: list[str] = Field(default_factory=list)
    is_pinned: bool = False
    audio_duration_seconds: float = 0.0


class NoteUpdate(BaseModel):
    title: Optional[str] = None
    content: Optional[str] = None
    transcript: Optional[str] = None
    category: Optional[str] = None
    tags: Optional[list[str]] = None
    is_pinned: Optional[bool] = None
    is_archived: Optional[bool] = None
    is_favourite: Optional[bool] = None


@router.get("/notes")
def list_notes(
    category: Optional[str] = None,
    q: Optional[str] = None,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    query = db.query(Note).filter_by(user_id=user.user_id, is_deleted=False)
    if category and category.lower() != "all":
        query = query.filter(Note.category.ilike(category))
    if q:
        like = f"%{q.strip()}%"
        query = query.filter(or_(Note.title.ilike(like), Note.content.ilike(like), Note.transcript.ilike(like)))
    notes = query.order_by(Note.is_pinned.desc(), Note.updated_at.desc()).all()
    return {
        "items": [
            {
                "id": n.id,
                "title": n.title,
                "content": n.content,
                "transcript": n.transcript,
                "category": n.category,
                "tags": n.tags,
                "is_pinned": n.is_pinned,
                "is_archived": n.is_archived,
                "audio_duration_seconds": n.audio_duration_seconds,
            }
            for n in notes
        ]
    }


@router.post("/notes", status_code=status.HTTP_201_CREATED)
def create_note(body: NoteCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    n = Note(user_id=user.user_id, **body.model_dump())
    db.add(n)
    db.commit()
    db.refresh(n)
    return {"id": n.id, "title": n.title}


@router.patch("/notes/{note_id}")
def update_note(note_id: str, body: NoteUpdate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    n = db.query(Note).filter_by(id=note_id, user_id=user.user_id, is_deleted=False).first()
    if not n:
        raise HTTPException(status_code=404, detail="Note not found.")
    for field, value in body.model_dump(exclude_unset=True).items():
        setattr(n, field, value)
    db.commit()
    return {"id": n.id, "updated": True}


@router.delete("/notes/{note_id}")
def delete_note(note_id: str, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    n = db.query(Note).filter_by(id=note_id, user_id=user.user_id, is_deleted=False).first()
    if not n:
        raise HTTPException(status_code=404, detail="Note not found.")
    n.is_deleted = True
    db.commit()
    return {"deleted": True}


# ── Nutrition ────────────────────────────────────────────────────────────────

class MealCreate(BaseModel):
    day_key: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    category: str = "Breakfast"
    name: str = Field(min_length=1, max_length=200)
    meal_time: str = ""
    total_calories: float = 0.0
    total_protein_g: float = 0.0
    total_carbs_g: float = 0.0
    total_fat_g: float = 0.0
    is_estimated: bool = True


@router.get("/nutrition/foods")
def search_foods(
    q: Optional[str] = None,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    query = db.query(FoodItem).filter(
        or_(FoodItem.owner_user_id.is_(None), FoodItem.owner_user_id == user.user_id)
    )
    if q:
        query = query.filter(FoodItem.name.ilike(f"%{q.strip()}%"))
    items = query.order_by(FoodItem.name.asc()).limit(50).all()
    return {
        "items": [
            {
                "id": f.id,
                "name": f.name,
                "serving_size": f.serving_size,
                "calories": f.calories,
                "protein_g": f.protein_g,
                "carbs_g": f.carbs_g,
                "fat_g": f.fat_g,
                "is_estimated": f.is_estimated,
                "source": f.source,
            }
            for f in items
        ]
    }


@router.get("/nutrition/meals")
def list_meals(
    day_key: str = Query(pattern=r"^\d{4}-\d{2}-\d{2}$"),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    meals = db.query(Meal).filter_by(user_id=user.user_id, day_key=day_key, is_deleted=False).all()
    return {
        "day_key": day_key,
        "total_calories": sum(m.total_calories for m in meals),
        "has_estimated_values": any(m.is_estimated for m in meals),
        "items": [
            {
                "id": m.id,
                "name": m.name,
                "category": m.category,
                "meal_time": m.meal_time,
                "total_calories": m.total_calories,
                "total_protein_g": m.total_protein_g,
                "total_carbs_g": m.total_carbs_g,
                "total_fat_g": m.total_fat_g,
                "is_estimated": m.is_estimated,
            }
            for m in meals
        ],
    }


@router.post("/nutrition/meals", status_code=status.HTTP_201_CREATED)
def create_meal(body: MealCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    m = Meal(user_id=user.user_id, **body.model_dump())
    db.add(m)
    db.commit()
    db.refresh(m)
    return {"id": m.id, "name": m.name, "is_estimated": m.is_estimated}


# ── Medicines ────────────────────────────────────────────────────────────────

class MedicineCreate(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    dosage_text: str = ""
    instructions: str = ""
    frequency: str = "Daily"
    scheduled_times: list[str] = Field(default_factory=list)
    start_date: str = ""
    end_date: str = ""


class MedicineLogRequest(BaseModel):
    day_key: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    scheduled_time: str
    status: str = Field(pattern="^(taken|skipped|missed)$")


@router.get("/medicines")
def list_medicines(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    meds = db.query(MedicineItem).filter_by(user_id=user.user_id, is_deleted=False).all()
    items = []
    for med in meds:
        sched = db.query(MedicineSchedule).filter_by(medicine_id=med.id, user_id=user.user_id).first()
        items.append(
            {
                "id": med.id,
                "name": med.name,
                "dosage_text": med.dosage_text,
                "instructions": med.instructions,
                "is_paused": med.is_paused,
                "frequency": sched.frequency if sched else "Daily",
                "scheduled_times": sched.scheduled_times if sched else [],
            }
        )
    return {"items": items}


@router.post("/medicines", status_code=status.HTTP_201_CREATED)
def create_medicine(body: MedicineCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    med = MedicineItem(
        user_id=user.user_id,
        name=body.name,
        dosage_text=body.dosage_text,
        instructions=body.instructions,
    )
    db.add(med)
    db.flush()
    db.add(
        MedicineSchedule(
            medicine_id=med.id,
            user_id=user.user_id,
            frequency=body.frequency,
            scheduled_times=body.scheduled_times,
            start_date=body.start_date,
            end_date=body.end_date,
        )
    )
    db.commit()
    return {"id": med.id, "name": med.name}


@router.post("/medicines/{medicine_id}/logs")
def log_medicine_dose(
    medicine_id: str,
    body: MedicineLogRequest,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    med = db.query(MedicineItem).filter_by(id=medicine_id, user_id=user.user_id, is_deleted=False).first()
    if not med:
        raise HTTPException(status_code=404, detail="Medicine not found.")
    existing = db.query(MedicineLog).filter_by(
        medicine_id=med.id, user_id=user.user_id, day_key=body.day_key, scheduled_time=body.scheduled_time
    ).first()
    if existing:
        existing.status = body.status
    else:
        db.add(MedicineLog(medicine_id=med.id, user_id=user.user_id, **body.model_dump()))
    db.commit()
    return {"medicine_id": med.id, "status": body.status}


# ── Emotional Support ────────────────────────────────────────────────────────

_CRISIS_KEYWORDS = ("self-harm", "suicide", "end my life", "kill myself", "hurt myself")


class MoodCreate(BaseModel):
    day_key: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    mood: str = Field(min_length=1, max_length=32)
    tags: list[str] = Field(default_factory=list)
    note: str = ""


class JournalCreate(BaseModel):
    day_key: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    title: str = "Reflection"
    content: str = Field(min_length=1)
    prompt_used: str = ""
    mood: str = ""
    tags: list[str] = Field(default_factory=list)


@router.post("/emotional-support/mood", status_code=status.HTTP_201_CREATED)
def create_mood(body: MoodCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    m = MoodEntry(user_id=user.user_id, **body.model_dump())
    db.add(m)
    db.commit()
    db.refresh(m)
    crisis_flag = any(k in body.note.lower() for k in _CRISIS_KEYWORDS)
    return {
        "id": m.id,
        "mood": m.mood,
        "day_key": m.day_key,
        "crisis_support_recommended": crisis_flag,
    }


@router.get("/emotional-support/mood")
def list_moods(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    items = db.query(MoodEntry).filter_by(user_id=user.user_id, is_deleted=False).order_by(MoodEntry.created_at.desc()).all()
    return {"items": [{"id": x.id, "day_key": x.day_key, "mood": x.mood, "tags": x.tags, "note": x.note} for x in items]}


@router.post("/emotional-support/journal", status_code=status.HTTP_201_CREATED)
def create_journal(body: JournalCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    j = JournalEntry(user_id=user.user_id, **body.model_dump())
    db.add(j)
    db.commit()
    db.refresh(j)
    crisis_flag = any(k in body.content.lower() for k in _CRISIS_KEYWORDS)
    return {"id": j.id, "title": j.title, "crisis_support_recommended": crisis_flag}


@router.post("/emotional-support/breathing", status_code=status.HTTP_201_CREATED)
def log_breathing(duration_seconds: int = Query(ge=10, le=3600), user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    b = BreathingSession(user_id=user.user_id, duration_seconds=duration_seconds)
    db.add(b)
    db.commit()
    return {"id": b.id, "duration_seconds": duration_seconds}


# ── Devotional Space (optional & user-controlled) ────────────────────────────

class DevotionalRoutineCreate(BaseModel):
    title: str = Field(min_length=1, max_length=160)
    phrase: str = ""
    scheduled_time: str = "7:00 AM"
    frequency: str = "Daily"
    repetition_target: int = Field(default=108, ge=1, le=10000)


class DevotionalLogCreate(BaseModel):
    routine_id: Optional[str] = None
    title: str
    day_key: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    repetitions: int = Field(ge=0)
    minutes_spent: int = Field(ge=0)


@router.get("/devotional/routines")
def list_devotional_routines(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    items = db.query(DevotionalRoutine).filter_by(user_id=user.user_id, is_deleted=False).all()
    return {
        "items": [
            {
                "id": r.id,
                "title": r.title,
                "phrase": r.phrase,
                "scheduled_time": r.scheduled_time,
                "repetition_target": r.repetition_target,
                "is_enabled": r.is_enabled,
            }
            for r in items
        ]
    }


@router.post("/devotional/routines", status_code=status.HTTP_201_CREATED)
def create_devotional_routine(
    body: DevotionalRoutineCreate,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    r = DevotionalRoutine(user_id=user.user_id, **body.model_dump())
    db.add(r)
    db.commit()
    db.refresh(r)
    return {"id": r.id, "title": r.title}


@router.post("/devotional/logs", status_code=status.HTTP_201_CREATED)
def log_devotional_session(
    body: DevotionalLogCreate,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    log = DevotionalLog(user_id=user.user_id, **body.model_dump())
    db.add(log)
    db.commit()
    return {"id": log.id, "repetitions": log.repetitions}
