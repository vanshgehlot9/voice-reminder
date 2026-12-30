from __future__ import annotations

from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy import or_
from sqlalchemy.orm import Session

from app.api.v1.auth_users import ensure_profile
from app.core.database import get_db
from app.core.security import AuthenticatedUser, get_current_user
from app.integrations.ai_providers import get_llm_provider
from app.models.entities import (
    Companion,
    CompanionFavourite,
    Conversation,
    Message,
    VoiceSession,
    VoiceTranscript,
)
from app.services.voice_parser import parse_voice_command

router = APIRouter(tags=["Companions, Chat & Voice"])


def _serialize_companion(c: Companion, is_fav: bool = False) -> dict:
    # Never expose system_instructions or internal provider credentials.
    return {
        "id": c.id,
        "slug": c.slug,
        "name": c.name,
        "tagline": c.tagline,
        "description": c.description,
        "personality": c.personality,
        "tone": c.tone,
        "category": c.category,
        "avatar_ref": c.avatar_ref,
        "capabilities": c.capabilities,
        "is_available": c.is_available,
        "is_favourite": is_fav,
    }


@router.get("/companions")
def list_companions(
    category: Optional[str] = None,
    q: Optional[str] = None,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    query = db.query(Companion).filter(
        or_(Companion.is_system.is_(True), Companion.owner_user_id == user.user_id)
    )
    if category and category.lower() != "all":
        query = query.filter(Companion.category.ilike(category))
    if q:
        like = f"%{q.strip()}%"
        query = query.filter(or_(Companion.name.ilike(like), Companion.description.ilike(like), Companion.tone.ilike(like)))
    companions = query.order_by(Companion.name.asc()).all()
    fav_ids = {
        f.companion_id
        for f in db.query(CompanionFavourite).filter_by(user_id=user.user_id).all()
    }
    return {"items": [_serialize_companion(c, c.id in fav_ids) for c in companions], "total": len(companions)}


@router.get("/companions/{companion_id}")
def get_companion(
    companion_id: str,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    c = db.get(Companion, companion_id)
    if not c or (not c.is_system and c.owner_user_id != user.user_id):
        raise HTTPException(status_code=404, detail="Companion not found.")
    is_fav = (
        db.query(CompanionFavourite)
        .filter_by(user_id=user.user_id, companion_id=c.id)
        .first()
        is not None
    )
    return _serialize_companion(c, is_fav)


@router.post("/companions/{companion_id}/favourite")
def toggle_favourite(
    companion_id: str,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    c = db.get(Companion, companion_id)
    if not c:
        raise HTTPException(status_code=404, detail="Companion not found.")
    existing = db.query(CompanionFavourite).filter_by(user_id=user.user_id, companion_id=c.id).first()
    if existing:
        db.delete(existing)
        db.commit()
        return {"companion_id": c.id, "is_favourite": False}
    db.add(CompanionFavourite(user_id=user.user_id, companion_id=c.id))
    db.commit()
    return {"companion_id": c.id, "is_favourite": True}


# ── Chat ─────────────────────────────────────────────────────────────────────

class CreateConversationRequest(BaseModel):
    companion_id: Optional[str] = None
    title: str = Field(default="New Conversation", max_length=200)


class SendMessageRequest(BaseModel):
    content: str = Field(min_length=1, max_length=8000)


@router.post("/chat/conversations", status_code=status.HTTP_201_CREATED)
def create_conversation(
    body: CreateConversationRequest,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    conv = Conversation(
        user_id=user.user_id,
        companion_id=body.companion_id,
        title=body.title.strip() or "New Conversation",
    )
    db.add(conv)
    db.commit()
    db.refresh(conv)
    return {"id": conv.id, "title": conv.title, "companion_id": conv.companion_id, "created_at": conv.created_at.isoformat()}


@router.get("/chat/conversations")
def list_conversations(
    limit: int = Query(default=30, ge=1, le=100),
    offset: int = Query(default=0, ge=0),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    items = (
        db.query(Conversation)
        .filter_by(user_id=user.user_id, is_deleted=False)
        .order_by(Conversation.updated_at.desc())
        .offset(offset)
        .limit(limit)
        .all()
    )
    return {
        "items": [
            {
                "id": c.id,
                "title": c.title,
                "companion_id": c.companion_id,
                "is_archived": c.is_archived,
                "is_favourite": c.is_favourite,
                "updated_at": c.updated_at.isoformat(),
            }
            for c in items
        ]
    }


@router.get("/chat/conversations/{conversation_id}/messages")
def list_messages(
    conversation_id: str,
    limit: int = Query(default=50, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    conv = db.query(Conversation).filter_by(id=conversation_id, user_id=user.user_id, is_deleted=False).first()
    if not conv:
        raise HTTPException(status_code=404, detail="Conversation not found.")
    msgs = (
        db.query(Message)
        .filter_by(conversation_id=conv.id, user_id=user.user_id)
        .order_by(Message.created_at.asc())
        .offset(offset)
        .limit(limit)
        .all()
    )
    return {
        "items": [
            {
                "id": m.id,
                "role": m.role,
                "content": m.content,
                "model_used": m.model_used,
                "token_usage": m.token_usage,
                "created_at": m.created_at.isoformat(),
            }
            for m in msgs
        ]
    }


@router.post("/chat/conversations/{conversation_id}/messages", status_code=status.HTTP_201_CREATED)
async def send_message(
    conversation_id: str,
    body: SendMessageRequest,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    conv = db.query(Conversation).filter_by(id=conversation_id, user_id=user.user_id, is_deleted=False).first()
    if not conv:
        raise HTTPException(status_code=404, detail="Conversation not found.")

    user_msg = Message(
        conversation_id=conv.id,
        user_id=user.user_id,
        role="user",
        content=body.content.strip(),
    )
    db.add(user_msg)
    db.commit()
    db.refresh(user_msg)

    system_prompt = "You are RHIVII, a helpful, concise, and respectful personal AI companion."
    if conv.companion_id:
        comp = db.get(Companion, conv.companion_id)
        if comp and comp.system_instructions:
            system_prompt = comp.system_instructions

    recent = (
        db.query(Message)
        .filter_by(conversation_id=conv.id, user_id=user.user_id)
        .order_by(Message.created_at.desc())
        .limit(12)
        .all()
    )
    history = [{"role": m.role, "content": m.content} for m in reversed(recent)]
    provider = get_llm_provider()
    llm_res = await provider.generate(system_prompt, history)

    assistant_msg = Message(
        conversation_id=conv.id,
        user_id=user.user_id,
        role="assistant",
        content=llm_res.content,
        model_used=llm_res.model,
        token_usage=llm_res.tokens_used,
    )
    db.add(assistant_msg)
    db.commit()
    db.refresh(assistant_msg)

    return {
        "user_message": {"id": user_msg.id, "content": user_msg.content, "created_at": user_msg.created_at.isoformat()},
        "assistant_message": {
            "id": assistant_msg.id,
            "content": assistant_msg.content,
            "model_used": assistant_msg.model_used,
            "token_usage": assistant_msg.token_usage,
            "created_at": assistant_msg.created_at.isoformat(),
        },
        "provider_configured": llm_res.is_configured,
    }


@router.delete("/chat/conversations/{conversation_id}")
def delete_conversation(
    conversation_id: str,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    conv = db.query(Conversation).filter_by(id=conversation_id, user_id=user.user_id, is_deleted=False).first()
    if not conv:
        raise HTTPException(status_code=404, detail="Conversation not found.")
    conv.is_deleted = True
    db.commit()
    return {"deleted": True}


# ── Voice Command Processing (confirmation-first) ────────────────────────────

class VoiceParseRequest(BaseModel):
    transcript: str = Field(min_length=1, max_length=2000)
    timezone: str = Field(default="Asia/Kolkata", max_length=64)
    language: str = Field(default="en-IN", max_length=16)


@router.post("/voice/parse")
def parse_voice(
    body: VoiceParseRequest,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    ensure_profile(db, user)
    parsed = parse_voice_command(body.transcript, tz_name=body.timezone)
    session = VoiceSession(user_id=user.user_id, language=body.language, status="parsed")
    db.add(session)
    db.flush()
    vt = VoiceTranscript(
        session_id=session.id,
        user_id=user.user_id,
        raw_transcript=body.transcript,
        parsed_intent=parsed.intent,
        extracted_entities={
            "title": parsed.title,
            "scheduled_at_iso": parsed.scheduled_at_iso,
            "repeat_rule": parsed.repeat_rule,
        },
        confidence=parsed.confidence,
        confirmed=False,
    )
    db.add(vt)
    db.commit()
    return {
        "session_id": session.id,
        "transcript_id": vt.id,
        "intent": parsed.intent,
        "title": parsed.title,
        "scheduled_at_iso": parsed.scheduled_at_iso,
        "repeat_rule": parsed.repeat_rule,
        "confidence": parsed.confidence,
        "needs_confirmation": True,
    }
