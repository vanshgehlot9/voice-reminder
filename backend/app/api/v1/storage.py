from __future__ import annotations

from typing import Optional

from fastapi import APIRouter, Depends, File, Form, HTTPException, Query, UploadFile, status
from pydantic import BaseModel, Field
from sqlalchemy import func
from sqlalchemy.orm import Session

from app.api.v1.auth_users import ensure_profile
from app.core.database import get_db
from app.core.security import AuthenticatedUser, get_current_user
from app.integrations.cloudinary_storage import (
    CloudinaryStorageService,
    get_storage_service,
)
from app.models.entities import AuditLog, StorageAsset

router = APIRouter(prefix="/storage", tags=["Cloudinary Storage"])


def _serialize_asset(a: StorageAsset, access_url: Optional[str] = None, expires_at: Optional[int] = None) -> dict:
    return {
        "id": a.id,
        "asset_id": a.asset_id,
        "public_id": a.public_id,
        "resource_type": a.resource_type,
        "asset_category": a.asset_category,
        "original_filename": a.original_filename,
        "format": a.format,
        "mime_type": a.mime_type,
        "file_size": a.file_size,
        "width": a.width,
        "height": a.height,
        "duration": a.duration,
        "access_type": a.access_type,
        "url": access_url or (a.secure_url if a.access_type == "public" else None),
        "expires_at": expires_at,
        "created_at": a.created_at.isoformat(),
        "updated_at": a.updated_at.isoformat(),
    }


class UploadSignatureRequest(BaseModel):
    category: str = Field(min_length=1, max_length=64)
    mime_type: str = Field(min_length=3, max_length=128)


@router.post("/upload/signature")
def create_upload_signature(
    body: UploadSignatureRequest,
    user: AuthenticatedUser = Depends(get_current_user),
    storage: CloudinaryStorageService = Depends(get_storage_service),
):
    try:
        return storage.generate_upload_signature(
            category=body.category,
            user_id=user.user_id,
            mime_type=body.mime_type,
            is_admin=user.is_admin,
        )
    except PermissionError as exc:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=str(exc)) from exc
    except RuntimeError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc


@router.post("/upload", status_code=status.HTTP_201_CREATED)
async def upload_single_asset(
    category: str = Form(...),
    file: UploadFile = File(...),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
    storage: CloudinaryStorageService = Depends(get_storage_service),
):
    ensure_profile(db, user)
    data = await file.read()
    mime = file.content_type or "application/octet-stream"
    try:
        uploaded = storage.upload_stream(
            file_obj=data,  # type: ignore[arg-type]
            category=category,
            user_id=user.user_id,
            mime_type=mime,
            size_bytes=len(data),
            is_admin=user.is_admin,
        )
    except PermissionError as exc:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail=str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=str(exc)) from exc
    except RuntimeError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc

    asset = StorageAsset(
        user_id=user.user_id,
        asset_id=uploaded.asset_id,
        public_id=uploaded.public_id,
        resource_type=uploaded.resource_type,
        asset_category=category,
        original_filename=(file.filename or "")[:255],
        format=uploaded.format,
        mime_type=mime,
        file_size=uploaded.file_size,
        width=uploaded.width,
        height=uploaded.height,
        duration=uploaded.duration,
        access_type=uploaded.access_type,
        secure_url=uploaded.secure_url,
    )
    try:
        db.add(asset)
        db.add(AuditLog(user_id=user.user_id, action="storage.upload", resource=category, details={"asset_id": uploaded.asset_id}))
        db.commit()
        db.refresh(asset)
    except Exception:
        db.rollback()
        # Clean up orphaned Cloudinary upload if DB write fails
        storage.delete_asset(uploaded.public_id, uploaded.resource_type, uploaded.access_type)
        raise

    url, expires = storage.generate_access_url(asset.public_id, asset.resource_type, asset.access_type, asset.format)
    return _serialize_asset(asset, url, expires)


@router.post("/upload/multiple", status_code=status.HTTP_201_CREATED)
async def upload_multiple_assets(
    category: str = Form(...),
    files: list[UploadFile] = File(...),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
    storage: CloudinaryStorageService = Depends(get_storage_service),
):
    if len(files) > 10:
        raise HTTPException(status_code=400, detail="Maximum 10 files per batch upload.")
    results = []
    for f in files:
        results.append(await upload_single_asset(category=category, file=f, user=user, db=db, storage=storage))
    return {"items": results, "total": len(results)}


@router.get("/assets")
def list_assets(
    category: Optional[str] = None,
    limit: int = Query(default=50, ge=1, le=200),
    offset: int = Query(default=0, ge=0),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(StorageAsset).filter_by(user_id=user.user_id)
    if category:
        q = q.filter_by(asset_category=category)
    items = q.order_by(StorageAsset.created_at.desc()).offset(offset).limit(limit).all()
    return {"items": [_serialize_asset(a) for a in items], "total": len(items)}


@router.get("/assets/{asset_id}")
def get_asset(
    asset_id: str,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    asset = db.query(StorageAsset).filter_by(asset_id=asset_id, user_id=user.user_id).first()
    if not asset:
        raise HTTPException(status_code=404, detail="Asset not found.")
    return _serialize_asset(asset)


@router.get("/assets/{asset_id}/url")
def get_asset_signed_url(
    asset_id: str,
    ttl_seconds: int = Query(default=900, ge=60, le=3600),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
    storage: CloudinaryStorageService = Depends(get_storage_service),
):
    asset = db.query(StorageAsset).filter_by(asset_id=asset_id, user_id=user.user_id).first()
    if not asset:
        raise HTTPException(status_code=404, detail="Asset not found.")
    url, expires = storage.generate_access_url(
        asset.public_id, asset.resource_type, asset.access_type, asset.format, expires_in_seconds=ttl_seconds
    )
    return {"asset_id": asset.asset_id, "url": url, "access_type": asset.access_type, "expires_at": expires}


@router.patch("/assets/{asset_id}")
async def replace_asset(
    asset_id: str,
    file: UploadFile = File(...),
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
    storage: CloudinaryStorageService = Depends(get_storage_service),
):
    asset = db.query(StorageAsset).filter_by(asset_id=asset_id, user_id=user.user_id).first()
    if not asset:
        raise HTTPException(status_code=404, detail="Asset not found.")
    data = await file.read()
    mime = file.content_type or asset.mime_type
    try:
        uploaded = storage.upload_stream(
            file_obj=data,  # type: ignore[arg-type]
            category=asset.asset_category,
            user_id=user.user_id,
            mime_type=mime,
            size_bytes=len(data),
            is_admin=user.is_admin,
            existing_public_id=asset.public_id,
        )
    except (PermissionError, ValueError, RuntimeError) as exc:
        code = 403 if isinstance(exc, PermissionError) else 400 if isinstance(exc, ValueError) else 503
        raise HTTPException(status_code=code, detail=str(exc)) from exc

    asset.original_filename = (file.filename or asset.original_filename)[:255]
    asset.format = uploaded.format
    asset.mime_type = mime
    asset.file_size = uploaded.file_size
    asset.width = uploaded.width
    asset.height = uploaded.height
    asset.duration = uploaded.duration
    asset.secure_url = uploaded.secure_url
    db.add(AuditLog(user_id=user.user_id, action="storage.replace", resource=asset.asset_category, details={"asset_id": asset.asset_id}))
    db.commit()
    db.refresh(asset)
    url, expires = storage.generate_access_url(asset.public_id, asset.resource_type, asset.access_type, asset.format)
    return _serialize_asset(asset, url, expires)


@router.delete("/assets/{asset_id}")
def delete_asset(
    asset_id: str,
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
    storage: CloudinaryStorageService = Depends(get_storage_service),
):
    asset = db.query(StorageAsset).filter_by(asset_id=asset_id, user_id=user.user_id).first()
    if not asset:
        raise HTTPException(status_code=404, detail="Asset not found.")
    try:
        storage.delete_asset(asset.public_id, asset.resource_type, asset.access_type)
    except RuntimeError as exc:
        raise HTTPException(status_code=status.HTTP_503_SERVICE_UNAVAILABLE, detail=str(exc)) from exc

    db.add(AuditLog(user_id=user.user_id, action="storage.delete", resource=asset.asset_category, details={"asset_id": asset.asset_id}))
    db.delete(asset)
    db.commit()
    return {"deleted": True, "asset_id": asset_id}


@router.get("/usage")
def get_storage_usage(
    user: AuthenticatedUser = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    total_bytes = db.query(func.coalesce(func.sum(StorageAsset.file_size), 0)).filter_by(user_id=user.user_id).scalar()
    count = db.query(func.count(StorageAsset.id)).filter_by(user_id=user.user_id).scalar()
    return {
        "total_assets": int(count or 0),
        "total_bytes": int(total_bytes or 0),
        "total_mb": round((total_bytes or 0) / (1024 * 1024), 2),
    }
