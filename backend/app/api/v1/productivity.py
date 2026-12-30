from __future__ import annotations

from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy.orm import Session

from app.api.v1.auth_users import ensure_profile
from app.core.database import get_db
from app.core.security import AuthenticatedUser, get_current_user
from app.models.entities import (
    Goal,
    Habit,
    HabitLog,
    Project,
    ProjectTask,
    Reminder,
    Task,
)

router = APIRouter(tags=["Tracker, Habits, Goals, Tasks, Projects, Reminders & Calendar"])


# ── Habits ───────────────────────────────────────────────────────────────────

class HabitCreate(BaseModel):
    title: str = Field(min_length=1, max_length=160)
    category: str = "Custom"
    frequency: str = "Daily"
    selected_weekdays: list[int] = Field(default_factory=list)
    target_value: float = 0.0
    unit: str = ""
    reminder_time: str = ""
    start_date: str = ""


class HabitLogRequest(BaseModel):
    day_key: str = Field(pattern=r"^\d{4}-\d{2}-\d{2}$")
    value: float = 0.0
    completed: bool = False


@router.get("/habits")
def list_habits(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    habits = db.query(Habit).filter_by(user_id=user.user_id, is_deleted=False).order_by(Habit.created_at.desc()).all()
    return {
        "items": [
            {
                "id": h.id,
                "title": h.title,
                "category": h.category,
                "frequency": h.frequency,
                "selected_weekdays": h.selected_weekdays,
                "target_value": h.target_value,
                "unit": h.unit,
                "reminder_time": h.reminder_time,
            }
            for h in habits
        ]
    }


@router.post("/habits", status_code=status.HTTP_201_CREATED)
def create_habit(body: HabitCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    h = Habit(user_id=user.user_id, **body.model_dump())
    db.add(h)
    db.commit()
    db.refresh(h)
    return {"id": h.id, "title": h.title, "category": h.category}


@router.post("/habits/{habit_id}/logs")
def upsert_habit_log(habit_id: str, body: HabitLogRequest, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    h = db.query(Habit).filter_by(id=habit_id, user_id=user.user_id, is_deleted=False).first()
    if not h:
        raise HTTPException(status_code=404, detail="Habit not found.")
    log = db.query(HabitLog).filter_by(habit_id=h.id, user_id=user.user_id, day_key=body.day_key).first()
    if log:
        log.value = body.value
        log.completed = body.completed
    else:
        log = HabitLog(habit_id=h.id, user_id=user.user_id, day_key=body.day_key, value=body.value, completed=body.completed)
        db.add(log)
    db.commit()
    return {"habit_id": h.id, "day_key": body.day_key, "completed": body.completed, "value": body.value}


@router.delete("/habits/{habit_id}")
def delete_habit(habit_id: str, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    h = db.query(Habit).filter_by(id=habit_id, user_id=user.user_id, is_deleted=False).first()
    if not h:
        raise HTTPException(status_code=404, detail="Habit not found.")
    h.is_deleted = True
    db.commit()
    return {"deleted": True}


# ── Goals & Real Insights ────────────────────────────────────────────────────

class GoalCreate(BaseModel):
    title: str = Field(min_length=1, max_length=200)
    description: str = ""
    target_value: float = Field(gt=0)
    current_value: float = 0.0
    unit: str = ""
    deadline: Optional[datetime] = None


@router.get("/goals")
def list_goals(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    goals = db.query(Goal).filter_by(user_id=user.user_id, is_deleted=False).all()
    return {
        "items": [
            {
                "id": g.id,
                "title": g.title,
                "current_value": g.current_value,
                "target_value": g.target_value,
                "unit": g.unit,
                "is_completed": g.is_completed,
            }
            for g in goals
        ]
    }


@router.post("/goals", status_code=status.HTTP_201_CREATED)
def create_goal(body: GoalCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    g = Goal(user_id=user.user_id, **body.model_dump())
    db.add(g)
    db.commit()
    db.refresh(g)
    return {"id": g.id, "title": g.title}


@router.get("/tracker/insights")
def tracker_insights(
    day_key: str = Query(pattern=r"^\d{4}-\d{2}-\d{2}$"),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    total_habits = db.query(Habit).filter_by(user_id=user.user_id, is_deleted=False).count()
    completed_today = (
        db.query(HabitLog)
        .filter_by(user_id=user.user_id, day_key=day_key, completed=True)
        .count()
    )
    pct = round((completed_today / total_habits) * 100) if total_habits > 0 else 0
    return {
        "day_key": day_key,
        "total_habits": total_habits,
        "completed_habits": completed_today,
        "completion_percent": pct,
    }


# ── Tasks & Projects ─────────────────────────────────────────────────────────

class TaskCreate(BaseModel):
    title: str = Field(min_length=1, max_length=240)
    description: str = ""
    category: str = "Personal"
    priority: str = Field(default="medium", pattern="^(low|medium|high)$")
    due_at: Optional[datetime] = None
    timezone: str = "UTC"
    repeat_rule: str = "none"
    notify_enabled: bool = True


class TaskUpdate(BaseModel):
    title: Optional[str] = Field(default=None, min_length=1, max_length=240)
    description: Optional[str] = None
    category: Optional[str] = None
    priority: Optional[str] = Field(default=None, pattern="^(low|medium|high)$")
    status: Optional[str] = Field(default=None, pattern="^(pending|completed)$")
    due_at: Optional[datetime] = None
    repeat_rule: Optional[str] = None
    notify_enabled: Optional[bool] = None


@router.get("/tasks")
def list_tasks(
    category: Optional[str] = None,
    status_filter: Optional[str] = Query(default=None, alias="status"),
    limit: int = Query(default=50, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(Task).filter_by(user_id=user.user_id, is_deleted=False)
    if category and category.lower() != "all":
        q = q.filter(Task.category.ilike(category))
    if status_filter:
        q = q.filter(Task.status == status_filter)
    tasks = q.order_by(Task.created_at.desc()).offset(offset).limit(limit).all()
    return {
        "items": [
            {
                "id": t.id,
                "title": t.title,
                "description": t.description,
                "category": t.category,
                "priority": t.priority,
                "status": t.status,
                "due_at": t.due_at.isoformat() if t.due_at else None,
                "repeat_rule": t.repeat_rule,
                "notify_enabled": t.notify_enabled,
            }
            for t in tasks
        ]
    }


@router.post("/tasks", status_code=status.HTTP_201_CREATED)
def create_task(body: TaskCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    t = Task(user_id=user.user_id, **body.model_dump())
    db.add(t)
    db.commit()
    db.refresh(t)
    return {"id": t.id, "title": t.title, "status": t.status}


@router.patch("/tasks/{task_id}")
def update_task(task_id: str, body: TaskUpdate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    t = db.query(Task).filter_by(id=task_id, user_id=user.user_id, is_deleted=False).first()
    if not t:
        raise HTTPException(status_code=404, detail="Task not found.")
    for field, value in body.model_dump(exclude_unset=True).items():
        setattr(t, field, value)
    if body.status == "completed":
        t.completed_at = datetime.now(timezone.utc)
    elif body.status == "pending":
        t.completed_at = None
    db.commit()
    return {"id": t.id, "title": t.title, "status": t.status}


@router.delete("/tasks/{task_id}")
def delete_task(task_id: str, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    t = db.query(Task).filter_by(id=task_id, user_id=user.user_id, is_deleted=False).first()
    if not t:
        raise HTTPException(status_code=404, detail="Task not found.")
    t.is_deleted = True
    t.deleted_at = datetime.now(timezone.utc)
    db.commit()
    return {"deleted": True}


class ProjectCreate(BaseModel):
    name: str = Field(min_length=1, max_length=200)
    description: str = ""
    deadline: Optional[datetime] = None


@router.get("/projects")
def list_projects(user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    projects = db.query(Project).filter_by(user_id=user.user_id, is_deleted=False).all()
    items = []
    for p in projects:
        links = db.query(ProjectTask).filter_by(project_id=p.id).all()
        items.append({"id": p.id, "name": p.name, "description": p.description, "status": p.status, "task_count": len(links)})
    return {"items": items}


@router.post("/projects", status_code=status.HTTP_201_CREATED)
def create_project(body: ProjectCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    p = Project(user_id=user.user_id, **body.model_dump())
    db.add(p)
    db.commit()
    db.refresh(p)
    return {"id": p.id, "name": p.name}


# ── Reminders & Shared Calendar ──────────────────────────────────────────────

class ReminderCreate(BaseModel):
    title: str = Field(min_length=1, max_length=240)
    description: str = ""
    category: str = "Personal"
    scheduled_at: datetime
    timezone: str = "UTC"
    repeat_rule: str = "none"
    is_enabled: bool = True


class ReminderUpdate(BaseModel):
    title: Optional[str] = Field(default=None, min_length=1, max_length=240)
    description: Optional[str] = None
    category: Optional[str] = None
    scheduled_at: Optional[datetime] = None
    repeat_rule: Optional[str] = None
    is_enabled: Optional[bool] = None
    is_completed: Optional[bool] = None


@router.get("/reminders")
def list_reminders(
    limit: int = Query(default=50, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    rems = (
        db.query(Reminder)
        .filter_by(user_id=user.user_id, is_deleted=False)
        .order_by(Reminder.scheduled_at.asc())
        .offset(offset)
        .limit(limit)
        .all()
    )
    return {
        "items": [
            {
                "id": r.id,
                "title": r.title,
                "description": r.description,
                "category": r.category,
                "scheduled_at": r.scheduled_at.isoformat(),
                "timezone": r.timezone,
                "repeat_rule": r.repeat_rule,
                "is_enabled": r.is_enabled,
                "is_completed": r.is_completed,
            }
            for r in rems
        ]
    }


@router.post("/reminders", status_code=status.HTTP_201_CREATED)
def create_reminder(body: ReminderCreate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    ensure_profile(db, user)
    r = Reminder(user_id=user.user_id, **body.model_dump())
    db.add(r)
    db.commit()
    db.refresh(r)
    return {"id": r.id, "title": r.title, "scheduled_at": r.scheduled_at.isoformat()}


@router.patch("/reminders/{reminder_id}")
def update_reminder(reminder_id: str, body: ReminderUpdate, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    r = db.query(Reminder).filter_by(id=reminder_id, user_id=user.user_id, is_deleted=False).first()
    if not r:
        raise HTTPException(status_code=404, detail="Reminder not found.")
    for field, value in body.model_dump(exclude_unset=True).items():
        setattr(r, field, value)
    if body.is_completed is True:
        r.completed_at = datetime.now(timezone.utc)
    elif body.is_completed is False:
        r.completed_at = None
    db.commit()
    return {"id": r.id, "is_completed": r.is_completed, "is_enabled": r.is_enabled}


@router.delete("/reminders/{reminder_id}")
def delete_reminder(reminder_id: str, user: AuthenticatedUser = Depends(get_current_user), db: Session = Depends(get_db)):
    r = db.query(Reminder).filter_by(id=reminder_id, user_id=user.user_id, is_deleted=False).first()
    if not r:
        raise HTTPException(status_code=404, detail="Reminder not found.")
    r.is_deleted = True
    r.deleted_at = datetime.now(timezone.utc)
    db.commit()
    return {"deleted": True}


@router.get("/calendar/indicators")
def calendar_indicators(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    task_dates = {
        t.due_at.date().isoformat()
        for t in db.query(Task).filter_by(user_id=user.user_id, is_deleted=False).all()
        if t.due_at is not None
    }
    reminder_dates = {
        r.scheduled_at.date().isoformat()
        for r in db.query(Reminder).filter_by(user_id=user.user_id, is_deleted=False).all()
    }
    return {
        "task_dates": sorted(task_dates),
        "reminder_dates": sorted(reminder_dates),
    }
