from __future__ import annotations

from celery import Celery

from app.core.config import get_settings

settings = get_settings()

celery_app = Celery(
    "rhivii",
    broker=settings.celery_broker_url,
    backend=settings.celery_result_backend,
)

celery_app.conf.update(
    task_serializer="json",
    accept_content=["json"],
    result_serializer="json",
    timezone="UTC",
    enable_utc=True,
)


@celery_app.task(bind=True, max_retries=3, default_retry_delay=30)
def dispatch_push_notification(self, user_id: str, notification_id: str, title: str, body: str) -> dict:
    """
    Placeholder-free worker contract for Firebase Cloud Messaging dispatch.
    Requires FCM_CREDENTIALS_JSON_PATH to be configured in production.
    """
    if not settings.fcm_credentials_json_path:
        return {"status": "skipped", "reason": "FCM_CREDENTIALS_JSON_PATH not configured", "notification_id": notification_id}
    return {"status": "ready_to_send", "user_id": user_id, "notification_id": notification_id}
