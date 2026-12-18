import os
import uuid
from datetime import datetime, timedelta, timezone
from typing import Optional

from fastapi import APIRouter, Depends, Header, HTTPException, status
from pydantic import BaseModel, Field

from database import (
    fcm_tokens_col,
    get_current_user_id,
    notifications_col,
    prefs_col,
    reminders_col,
)
from firebase_service import send_push_to_user

router = APIRouter(prefix="/api/reminders", tags=["Reminders"])

DEFAULT_OFFSETS = [10080, 4320, 1440, 60, 5, 1]


class FCMTokenRequest(BaseModel):
    token: str = Field(..., min_length=10)
    deviceType: str = "android"


def _format_offset_label(minutes: int) -> str:
    if minutes >= 1440:
        days = minutes // 1440
        return f"{days} day{'s' if days > 1 else ''}"
    if minutes >= 60:
        hours = minutes // 60
        return f"{hours} hour{'s' if hours > 1 else ''}"
    return f"{minutes} minute{'s' if minutes > 1 else ''}"


def cancel_task_reminders(task_id: str, user_id: str) -> None:
    reminders_col.update_many(
        {"taskId": task_id, "userId": user_id, "status": "PENDING"},
        {"$set": {"status": "CANCELLED"}},
    )


def sync_task_reminders(user_id: str, task_id: str, title: str, due_at_iso: str) -> None:
    reminders_col.delete_many({"taskId": task_id, "userId": user_id, "status": "PENDING"})

    due_dt = datetime.fromisoformat(due_at_iso.replace("Z", "+00:00")).astimezone(timezone.utc)
    now_utc = datetime.now(timezone.utc)

    prefs = prefs_col.find_one({"userId": user_id}) or {}
    offsets = prefs.get("defaultOffsetsMinutes", DEFAULT_OFFSETS)

    new_docs = []
    for offset_min in offsets:
        scheduled_dt = due_dt - timedelta(minutes=offset_min)
        if scheduled_dt <= now_utc:
            continue

        new_docs.append({
            "reminderId": str(uuid.uuid4()),
            "taskId": task_id,
            "userId": user_id,
            "taskTitle": title,
            "offsetMinutes": offset_min,
            "offsetLabel": _format_offset_label(offset_min),
            "scheduledAt": scheduled_dt.isoformat(),
            "status": "PENDING",
            "createdAt": now_utc.isoformat(),
        })

    if new_docs:
        reminders_col.insert_many(new_docs)
    elif due_dt > now_utc:
        # If task is due in the future but no offset matched (e.g. task due in 2-3 minutes), schedule a due-time reminder
        due_doc = {
            "reminderId": str(uuid.uuid4()),
            "taskId": task_id,
            "userId": user_id,
            "taskTitle": title,
            "offsetMinutes": 0,
            "offsetLabel": "due time",
            "scheduledAt": due_dt.isoformat(),
            "status": "PENDING",
            "createdAt": now_utc.isoformat(),
        }
        reminders_col.insert_one(due_doc)


@router.post("/fcm-token", status_code=status.HTTP_200_OK)
def register_fcm_token(
    payload: FCMTokenRequest,
    user_id: str = Depends(get_current_user_id),
):
    fcm_tokens_col.update_one(
        {"userId": user_id, "token": payload.token},
        {
            "$set": {
                "userId": user_id,
                "token": payload.token,
                "deviceType": payload.deviceType,
                "updatedAt": datetime.now(timezone.utc).isoformat(),
            }
        },
        upsert=True,
    )
    return {"message": "FCM token registered"}


@router.get("/test-push")
def test_push_notification(user_id: str = Depends(get_current_user_id)):
    tokens_docs = list(fcm_tokens_col.find({"userId": user_id}, {"_id": 0, "token": 1, "deviceType": 1}))
    tokens = [d["token"] for d in tokens_docs]
    if not tokens:
        return {
            "status": "error",
            "message": "No FCM token found in DB for this user. Please re-open or sign-in to the app.",
            "userId": user_id,
            "registeredTokens": 0,
        }

    sent_count = send_push_to_user(
        user_id=user_id,
        title="StudyMate Test Push",
        body="Firebase Push Notification is working 100%!",
        data={"type": "TEST_PUSH"},
    )

    return {
        "status": "success" if sent_count > 0 else "failed",
        "userId": user_id,
        "registeredTokens": len(tokens),
        "pushesSentSuccessfully": sent_count,
    }


@router.post("/cron/check")
def check_and_send_due_reminders(
    x_cron_secret: Optional[str] = Header(default=None),
    authorization: Optional[str] = Header(default=None),
):
    expected_secret = os.getenv("CRON_SECRET")
    if expected_secret and x_cron_secret != expected_secret and not authorization:
        raise HTTPException(status_code=401, detail="Unauthorized cron trigger")

    now_iso = datetime.now(timezone.utc).isoformat()
    due_reminders = list(
        reminders_col.find({
            "status": "PENDING",
            "scheduledAt": {"$lte": now_iso},
        })
    )

    processed = 0
    pushes_sent = 0

    for rem in due_reminders:
        title = f"Upcoming: {rem['taskTitle']}"
        body = f"Due in {rem['offsetLabel']}!"

        sent_count = send_push_to_user(
            user_id=rem["userId"],
            title=title,
            body=body,
            data={"taskId": rem["taskId"], "reminderId": rem["reminderId"]},
        )
        pushes_sent += sent_count

        reminders_col.update_one(
            {"reminderId": rem["reminderId"]},
            {"$set": {"status": "SENT", "sentAt": now_iso}},
        )

        notifications_col.insert_one({
            "notificationId": str(uuid.uuid4()),
            "userId": rem["userId"],
            "taskId": rem["taskId"],
            "title": title,
            "body": body,
            "isRead": False,
            "createdAt": now_iso,
        })
        processed += 1

    return {
        "checkedAt": now_iso,
        "remindersProcessed": processed,
        "pushesSent": pushes_sent,
    }