from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.v1 import (
    auth_users,
    companions_chat_voice,
    platform,
    productivity,
    storage,
    wellbeing_notes,
)
from app.core.config import get_settings
from app.core.database import Base, engine
from app.core.exceptions import register_exception_handlers
from app.core.logging import configure_logging
from app.core.security import check_rate_limit

settings = get_settings()
configure_logging(debug=settings.debug)


@asynccontextmanager
async def lifespan(_app: FastAPI):
    # Ensure tables exist in local SQLite dev/test mode; production uses Alembic migrations.
    if settings.database_url.startswith("sqlite"):
        Base.metadata.create_all(bind=engine)
    yield


def create_app() -> FastAPI:
    app = FastAPI(
        title=settings.app_name,
        version="1.0.0",
        openapi_url=f"{settings.api_v1_prefix}/openapi.json",
        docs_url=f"{settings.api_v1_prefix}/docs",
        lifespan=lifespan,
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origins_list,
        allow_credentials=True,
        allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
        allow_headers=["Authorization", "Content-Type"],
    )

    register_exception_handlers(app)

    @app.get("/health", tags=["Health"])
    def health() -> dict[str, str]:
        return {"status": "ok", "service": settings.app_name, "env": settings.app_env}

    api_deps = [Depends(check_rate_limit)]
    app.include_router(auth_users.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(companions_chat_voice.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(productivity.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(wellbeing_notes.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(platform.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(storage.router, prefix=settings.api_v1_prefix, dependencies=api_deps)

    return app


app = create_app()
