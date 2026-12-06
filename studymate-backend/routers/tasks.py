import uuid
from datetime import date, datetime, timezone
from typing import Literal, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field

from database import get_current_user_id, subjects_col, tasks_col

from routers.reminders import cancel_task_reminders, sync_task_reminders

router = APIRouter(prefix="/api/tasks", tags=["Tasks"])


#Request Schemas

class TaskCreateRequest(BaseModel):
    subjectId: str = Field(..., min_length=1)
    title: str = Field(..., min_length=1, max_length=150)
    dueDate: str  # "YYYY-MM-DD"
    dueAt: Optional[str] = None
    note: Optional[str] = Field(default=None, max_length=500)
    priority: Literal["low", "medium", "high"] = "medium"


class TaskUpdateRequest(BaseModel):
    subjectId: Optional[str] = Field(default=None, min_length=1)
    title: Optional[str] = Field(default=None, min_length=1, max_length=150)
    dueDate: Optional[str] = None
    dueAt: Optional[str] = None
    note: Optional[str] = Field(default=None, max_length=500)
    priority: Optional[Literal["low", "medium", "high"]] = None
    isCompleted: Optional[bool] = None


#Helpers

def validate_iso_date(date_str: str, field_name: str = "dueDate") -> date:
    try:
        return date.fromisoformat(date_str)
    except ValueError:
        raise HTTPException(status_code=400, detail=f"{field_name} must be YYYY-MM-DD")

def resolve_due_at(due_date_str: str, due_at_str: Optional[str]) -> str:
    #Returns a normalized UTC ISO-8601 string. Defaults to 23:59 UTC if dueAt is omitted.
    if not due_at_str:
        return f"{due_date_str}T23:59:00+00:00"
    try:
        dt = datetime.fromisoformat(due_at_str.replace("Z", "+00:00"))
    except ValueError:
        raise HTTPException(
            status_code=400,
            detail="dueAt must be a valid ISO-8601 timestamp (e.g. 2026-12-10T17:00:00+08:00)",
        )
    if dt.tzinfo is None:
        dt = dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc).isoformat()


def serialize_task(doc: dict, subject_map: Optional[dict] = None) -> dict:
    sub_id = doc["subjectId"]
    sub_info = subject_map.get(sub_id) if subject_map else None

    return {
        "taskId": doc["taskId"],
        "subjectId": sub_id,
        "subjectName": sub_info["name"] if sub_info else None,
        "colorHex": sub_info["colorHex"] if sub_info else "#4F46E5",
        "title": doc["title"],
        "dueDate": doc["dueDate"],
        "dueAt": doc.get("dueAt"),
        "note": doc.get("note"),
        "priority": doc.get("priority", "medium"),
        "isCompleted": doc.get("isCompleted", False),
        "completedAt": doc.get("completedAt"),
    }


def get_user_subject_map(user_id: str) -> dict:
    cursor = subjects_col.find(
        {"userId": user_id},
        {"_id": 0, "subjectId": 1, "name": 1, "colorHex": 1},
    )
    return {doc["subjectId"]: doc for doc in cursor}


#Endpoints

@router.post("", status_code=status.HTTP_201_CREATED)
@router.post("/", status_code=status.HTTP_201_CREATED)
def create_task(
    payload: TaskCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_title = payload.title.strip()
    if not clean_title:
        raise HTTPException(status_code=400, detail="Task title cannot be blank")

    validate_iso_date(payload.dueDate, "dueDate")
    due_at_utc = resolve_due_at(payload.dueDate, payload.dueAt)

    subject = subjects_col.find_one({"subjectId": payload.subjectId, "userId": user_id})
    if not subject:
        raise HTTPException(status_code=404, detail="Subject not found")

    task_doc = {
        "taskId": str(uuid.uuid4()),
        "userId": user_id,
        "subjectId": payload.subjectId,
        "title": clean_title,
        "dueDate": payload.dueDate,
        "dueAt": due_at_utc,
        "note": payload.note.strip() if payload.note else None,
        "priority": payload.priority,
        "isCompleted": False,
        "completedAt": None,
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }
    tasks_col.insert_one(task_doc.copy())
    sync_task_reminders(user_id, task_doc["taskId"], task_doc["title"], task_doc["dueAt"])

    subject_map = {subject["subjectId"]: subject}
    return {
        "message": "Task created successfully",
        "task": serialize_task(task_doc, subject_map),
    }


@router.get("")
@router.get("/")
def list_tasks(
    subjectId: Optional[str] = Query(default=None),
    user_id: str = Depends(get_current_user_id),
):
    query = {"userId": user_id}
    if subjectId:
        query["subjectId"] = subjectId

    #Sort incomplete tasks first, then nearest dueDate, then creation order
    cursor = tasks_col.find(query).sort([("isCompleted", 1), ("dueDate", 1), ("createdAt", 1)])
    subject_map = get_user_subject_map(user_id)

    return {"tasks": [serialize_task(doc, subject_map) for doc in cursor]}


@router.get("/upcoming")
def get_upcoming_reminders(
    localDate: str = Query(..., description="Client local date in YYYY-MM-DD"),
    user_id: str = Depends(get_current_user_id),
):
    today = validate_iso_date(localDate, "localDate")
    subject_map = get_user_subject_map(user_id)

    cursor = tasks_col.find({"userId": user_id, "isCompleted": False}).sort("dueDate", 1)

    overdue = []
    within_1_week = []
    within_2_weeks = []
    more_than_2_weeks = []

    for doc in cursor:
        due = validate_iso_date(doc["dueDate"], "dueDate")
        days_remaining = (due - today).days

        item = serialize_task(doc, subject_map)
        item["daysRemaining"] = days_remaining

        if days_remaining < 0:
            overdue.append(item)
        elif days_remaining <= 7:
            within_1_week.append(item)
        elif days_remaining <= 14:
            within_2_weeks.append(item)
        else:
            more_than_2_weeks.append(item)

    return {
        "localDate": localDate,
        "counts": {
            "overdue": len(overdue),
            "within1Week": len(within_1_week),
            "within2Weeks": len(within_2_weeks),
            "moreThan2Weeks": len(more_than_2_weeks),
        },
        "overdue": overdue,
        "within1Week": within_1_week,
        "within2Weeks": within_2_weeks,
        "moreThan2Weeks": more_than_2_weeks,
    }

@router.patch("/{task_id}")
def update_task(
    task_id: str,
    payload: TaskUpdateRequest,
    user_id: str = Depends(get_current_user_id),
):
    task = tasks_col.find_one({"taskId": task_id, "userId": user_id})
    if not task:
        raise HTTPException(status_code=404, detail="Task not found")

    updates = {}
    if payload.subjectId is not None:
        subject = subjects_col.find_one({"subjectId": payload.subjectId, "userId": user_id})
        if not subject:
            raise HTTPException(status_code=404, detail="Target subject not found")
        updates["subjectId"] = payload.subjectId

    if payload.title is not None:
        clean_title = payload.title.strip()
        if not clean_title:
            raise HTTPException(status_code=400, detail="Task title cannot be blank")
        updates["title"] = clean_title

    if payload.dueDate is not None:
        validate_iso_date(payload.dueDate, "dueDate")
        updates["dueDate"] = payload.dueDate
        if payload.dueAt is None:
            updates["dueAt"] = resolve_due_at(payload.dueDate, None)

    if payload.dueAt is not None:
        base_date = updates.get("dueDate", task["dueDate"])
        updates["dueAt"] = resolve_due_at(base_date, payload.dueAt)

    if payload.note is not None:
        updates["note"] = payload.note.strip() or None

    if payload.priority is not None:
        updates["priority"] = payload.priority

    if payload.isCompleted is not None:
        updates["isCompleted"] = payload.isCompleted
        updates["completedAt"] = datetime.now(timezone.utc).isoformat() if payload.isCompleted else None

    if updates:
        tasks_col.update_one({"taskId": task_id, "userId": user_id}, {"$set": updates})
        task.update(updates)
        if task.get("isCompleted"):
            cancel_task_reminders(task_id, user_id)
        elif any(k in updates for k in ("dueDate", "dueAt", "title", "isCompleted")):
            sync_task_reminders(user_id, task_id, task["title"], task["dueAt"])

    subject_map = get_user_subject_map(user_id)
    return {
        "message": "Task updated",
        "task": serialize_task(task, subject_map),
    }


@router.patch("/{task_id}/toggle")
def toggle_task_completion(
    task_id: str,
    user_id: str = Depends(get_current_user_id),
):
    task = tasks_col.find_one({"taskId": task_id, "userId": user_id})
    if not task:
        raise HTTPException(status_code=404, detail="Task not found")

    new_status = not task.get("isCompleted", False)
    updates = {
        "isCompleted": new_status,
        "completedAt": datetime.now(timezone.utc).isoformat() if new_status else None,
    }
    tasks_col.update_one({"taskId": task_id, "userId": user_id}, {"$set": updates})
    task.update(updates)
    if new_status:
        cancel_task_reminders(task_id, user_id)
    else:
        sync_task_reminders(user_id, task_id, task["title"], task["dueAt"])

    subject_map = get_user_subject_map(user_id)
    return {
        "message": "Task status updated",
        "task": serialize_task(task, subject_map),
    }


@router.delete("/{task_id}")
def delete_task(
    task_id: str,
    user_id: str = Depends(get_current_user_id),
):
    deleted = tasks_col.delete_one({"taskId": task_id, "userId": user_id})
    if deleted.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Task not found")
    cancel_task_reminders(task_id, user_id)

    return {"message": "Task deleted"}
