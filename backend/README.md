# RHIVII Backend (`/api/v1/`)

Modular, production-ready **FastAPI + SQLAlchemy 2.x + Pydantic v2 + Supabase PostgreSQL + Redis/Celery** backend for RHIVII.

> **Security notice**: Never commit `backend/.env`, never hardcode API keys, and never place the Supabase `service_role` key inside the Android APK. If a secret key was ever pasted into chat or git, rotate it immediately in the Supabase Dashboard.

## Quick Start (Local)

```bash
cd backend
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
# Fill DATABASE_URL, SUPABASE_URL, SUPABASE_JWT_SECRET, LLM_API_KEY in .env
python scripts/seed_data.py
uvicorn app.main:app --reload --port 8000
```

OpenAPI docs: `http://localhost:8000/api/v1/docs`

## Supabase Setup

1. Run your SQL schema / Alembic migrations against `DATABASE_URL`.
2. Open Supabase SQL Editor and run [`scripts/supabase_rls.sql`](scripts/supabase_rls.sql) to enable Row Level Security on every user-owned table.
3. Create Storage buckets: `voice-notes` (private) and `avatars` (private or signed URLs).
4. Set `SUPABASE_JWT_SECRET` in `backend/.env` so FastAPI verifies every user Bearer JWT.

## Docker Compose (API + Redis + Celery Worker)

```bash
cd backend
docker compose up --build
```

## Running Tests

```bash
cd backend
pytest -v
```

## Backup & Restore (PostgreSQL / Supabase)

```bash
# Backup
pg_dump "$DATABASE_URL" --format=custom --file=rhivii_backup.dump

# Restore
pg_restore --clean --no-owner --dbname="$DATABASE_URL" rhivii_backup.dump
```
