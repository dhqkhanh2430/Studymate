import random
import re
import string
import uuid
from datetime import date, datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field

from database import (
    get_current_user_id,
    group_members_col,
    group_tasks_col,
    groups_col,
    subjects_col,
    users_col,
)
from routers.tasks import resolve_due_at

router = APIRouter(prefix="/api/groups", tags=["Groups"])

VALID_PRIORITIES = {"low", "medium", "high"}


class GroupCreateRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)
    subjectId: Optional[str] = None
    memberIds: list[str] = Field(default_factory=list)


class GroupJoinRequest(BaseModel):
    inviteCode: str = Field(..., min_length=4, max_length=20)


class GroupTaskCreateRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=150)
    dueDate: Optional[str] = None
    dueAt: Optional[str] = None
    note: Optional[str] = Field(default=None, max_length=500)
    priority: str = "medium"
    assignedTo: list[str] = Field(default_factory=list)


class GroupTaskUpdateRequest(BaseModel):
    title: Optional[str] = Field(default=None, min_length=1, max_length=150)
    dueDate: Optional[str] = None
    dueAt: Optional[str] = None
    note: Optional[str] = Field(default=None, max_length=500)
    priority: Optional[str] = None
    assignedTo: Optional[list[str]] = None
    isCompleted: Optional[bool] = None


def validate_iso_date(date_str: str) -> date:
    try:
        return date.fromisoformat(date_str)
    except ValueError:
        raise HTTPException(status_code=400, detail="dueDate must be YYYY-MM-DD")


def normalize_priority(priority: str) -> str:
    clean = priority.strip().lower()
    if clean not in VALID_PRIORITIES:
        raise HTTPException(status_code=400, detail="priority must be low, medium, or high")
    return clean


def generate_invite_code(length: int = 6) -> str:
    chars = string.ascii_uppercase + string.digits
    while True:
        code = "".join(random.choices(chars, k=length))
        if not groups_col.find_one({"inviteCode": code}):
            return code


def get_group_members_info(group_id: str) -> list[dict]:
    memberships = list(group_members_col.find({"groupId": group_id}, {"_id": 0}))
    user_ids = [m["userId"] for m in memberships]
    users = {
        u["userId"]: u
        for u in users_col.find(
            {"userId": {"$in": user_ids}},
            {"_id": 0, "userId": 1, "fullName": 1, "username": 1, "email": 1},
        )
    }
    members = []
    for m in memberships:
        u = users.get(m["userId"], {})
        members.append({
            "userId": m["userId"],
            "fullName": u.get("fullName", "Unknown"),
            "username": u.get("username", ""),
            "email": u.get("email", ""),
            "role": m["role"],
            "joinedAt": m["joinedAt"],
        })
    return members


def serialize_group(group_doc: dict, current_role: str) -> dict:
    group_id = group_doc["groupId"]
    members = get_group_members_info(group_id)
    total_tasks = group_tasks_col.count_documents({"groupId": group_id})
    pending_tasks = group_tasks_col.count_documents({"groupId": group_id, "isCompleted": False})
    return {
        "groupId": group_id,
        "name": group_doc["name"],
        "subjectId": group_doc.get("subjectId"),
        "subjectName": group_doc.get("subjectName"),
        "subjectColor": group_doc.get("subjectColor"),
        "inviteCode": group_doc["inviteCode"],
        "leaderId": group_doc["leaderId"],
        "role": current_role,
        "memberCount": len(members),
        "members": members,
        "pendingTaskCount": pending_tasks,
        "totalTaskCount": total_tasks,
        "createdAt": group_doc["createdAt"],
    }


def serialize_group_task(doc: dict, user_map: Optional[dict] = None) -> dict:
    assigned_ids = doc.get("assignedTo", [])
    assignees = []
    for uid in assigned_ids:
        u = user_map.get(uid) if user_map else None
        assignees.append({
            "userId": uid,
            "fullName": u["fullName"] if u else "Unknown",
            "username": u["username"] if u else "",
        })
    return {
        "groupTaskId": doc["groupTaskId"],
        "groupId": doc["groupId"],
        "title": doc["title"],
        "dueDate": doc["dueDate"],
        "dueAt": doc.get("dueAt"),
        "note": doc.get("note"),
        "priority": doc.get("priority", "medium"),
        "createdBy": doc["createdBy"],
        "assignedTo": assigned_ids,
        "assignees": assignees,
        "isCompleted": doc.get("isCompleted", False),
        "completedAt": doc.get("completedAt"),
        "createdAt": doc.get("createdAt"),
    }


def get_group_user_map(group_id: str) -> dict:
    user_ids = [
        m["userId"]
        for m in group_members_col.find({"groupId": group_id}, {"_id": 0, "userId": 1})
    ]
    cursor = users_col.find(
        {"userId": {"$in": user_ids}},
        {"_id": 0, "userId": 1, "fullName": 1, "username": 1},
    )
    return {u["userId"]: u for u in cursor}


@router.get("/users/search")
def search_classmates(
    q: str = Query(default="", max_length=100),
    user_id: str = Depends(get_current_user_id),
):
    query_filter: dict = {"userId": {"$ne": user_id}}
    clean_q = q.strip()
    if clean_q:
        escaped = re.escape(clean_q)
        query_filter["$or"] = [
            {"fullName": {"$regex": escaped, "$options": "i"}},
            {"username": {"$regex": escaped, "$options": "i"}},
            {"email": {"$regex": escaped, "$options": "i"}},
        ]

    cursor = users_col.find(
        query_filter,
        {"_id": 0, "userId": 1, "fullName": 1, "username": 1, "email": 1},
    ).limit(30)
    return {"users": list(cursor)}


@router.post("", status_code=status.HTTP_201_CREATED)
@router.post("/", status_code=status.HTTP_201_CREATED)
def create_group(
    payload: GroupCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_name = payload.name.strip()
    if not clean_name:
        raise HTTPException(status_code=400, detail="Group name cannot be blank")

    subject_id: Optional[str] = None
    subject_name: Optional[str] = None
    subject_color: Optional[str] = None
    if payload.subjectId and payload.subjectId.strip():
        clean_subject_id = payload.subjectId.strip()
        subject_doc = subjects_col.find_one(
            {"subjectId": clean_subject_id, "userId": user_id}
        )
        if not subject_doc:
            raise HTTPException(status_code=404, detail="Subject not found")
        subject_id = subject_doc["subjectId"]
        subject_name = subject_doc.get("name") or subject_doc.get("subjectName")
        subject_color = subject_doc.get("colorHex", "#8B1DF6")

    now = datetime.now(timezone.utc).isoformat()
    group_id = str(uuid.uuid4())
    group_doc = {
        "groupId": group_id,
        "name": clean_name,
        "subjectId": subject_id,
        "subjectName": subject_name,
        "subjectColor": subject_color,
        "inviteCode": generate_invite_code(),
        "leaderId": user_id,
        "createdAt": now,
    }
    groups_col.insert_one(group_doc.copy())

    group_members_col.insert_one({
        "groupId": group_id,
        "userId": user_id,
        "role": "LEADER",
        "joinedAt": now,
    })

    unique_member_ids = {
        mid.strip() for mid in payload.memberIds if mid.strip() and mid.strip() != user_id
    }
    if unique_member_ids:
        valid_users = users_col.find({"userId": {"$in": list(unique_member_ids)}}, {"userId": 1})
        for u in valid_users:
            group_members_col.insert_one({
                "groupId": group_id,
                "userId": u["userId"],
                "role": "MEMBER",
                "joinedAt": now,
            })

    return {
        "message": "Group created successfully",
        "group": serialize_group(group_doc, "LEADER"),
    }


@router.get("")
@router.get("/")
def list_my_groups(user_id: str = Depends(get_current_user_id)):
    memberships = list(group_members_col.find({"userId": user_id}, {"_id": 0}))
    role_map = {m["groupId"]: m["role"] for m in memberships}
    group_ids = list(role_map.keys())

    cursor = groups_col.find({"groupId": {"$in": group_ids}}).sort("createdAt", -1)
    return {
        "groups": [serialize_group(doc, role_map[doc["groupId"]]) for doc in cursor]
    }


@router.post("/join")
def join_group_by_code(
    payload: GroupJoinRequest,
    user_id: str = Depends(get_current_user_id),
):
    code = payload.inviteCode.strip().upper()
    group_doc = groups_col.find_one({"inviteCode": code})
    if not group_doc:
        raise HTTPException(status_code=404, detail="Invalid invite code")

    group_id = group_doc["groupId"]
    existing = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if existing:
        raise HTTPException(status_code=409, detail="You are already a member of this group")

    group_members_col.insert_one({
        "groupId": group_id,
        "userId": user_id,
        "role": "MEMBER",
        "joinedAt": datetime.now(timezone.utc).isoformat(),
    })

    return {
        "message": "Joined group successfully",
        "group": serialize_group(group_doc, "MEMBER"),
    }


@router.get("/{group_id}")
def get_group_detail(
    group_id: str,
    user_id: str = Depends(get_current_user_id),
):
    membership = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if not membership:
        raise HTTPException(status_code=404, detail="Group not found")

    group_doc = groups_col.find_one({"groupId": group_id})
    if not group_doc:
        raise HTTPException(status_code=404, detail="Group not found")

    return {"group": serialize_group(group_doc, membership["role"])}


@router.post("/{group_id}/tasks", status_code=status.HTTP_201_CREATED)
def create_group_task(
    group_id: str,
    payload: GroupTaskCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    membership = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if not membership:
        raise HTTPException(status_code=404, detail="Group not found")

    clean_title = payload.title.strip()
    if not clean_title:
        raise HTTPException(status_code=400, detail="Task title cannot be blank")

    due_date_str = payload.dueDate or datetime.now(timezone.utc).date().isoformat()
    validate_iso_date(due_date_str)
    due_at_utc = resolve_due_at(due_date_str, payload.dueAt)
    clean_priority = normalize_priority(payload.priority)

    user_map = get_group_user_map(group_id)
    valid_assignees = list(dict.fromkeys(uid for uid in payload.assignedTo if uid in user_map))

    now = datetime.now(timezone.utc).isoformat()
    task_doc = {
        "groupTaskId": str(uuid.uuid4()),
        "groupId": group_id,
        "title": clean_title,
        "dueDate": due_date_str,
        "dueAt": due_at_utc,
        "note": payload.note.strip() if payload.note else None,
        "priority": clean_priority,
        "createdBy": user_id,
        "assignedTo": valid_assignees,
        "isCompleted": False,
        "completedAt": None,
        "createdAt": now,
    }
    group_tasks_col.insert_one(task_doc.copy())

    return {
        "message": "Group task created successfully",
        "task": serialize_group_task(task_doc, user_map),
    }


@router.get("/{group_id}/tasks")
def list_group_tasks(
    group_id: str,
    user_id: str = Depends(get_current_user_id),
):
    membership = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if not membership:
        raise HTTPException(status_code=404, detail="Group not found")

    user_map = get_group_user_map(group_id)
    cursor = group_tasks_col.find({"groupId": group_id}).sort(
        [("isCompleted", 1), ("dueDate", 1), ("createdAt", 1)]
    )
    return {"tasks": [serialize_group_task(doc, user_map) for doc in cursor]}


@router.patch("/{group_id}/tasks/{group_task_id}/toggle")
def toggle_group_task(
    group_id: str,
    group_task_id: str,
    user_id: str = Depends(get_current_user_id),
):
    membership = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if not membership:
        raise HTTPException(status_code=404, detail="Group not found")

    task = group_tasks_col.find_one({"groupId": group_id, "groupTaskId": group_task_id})
    if not task:
        raise HTTPException(status_code=404, detail="Group task not found")

    new_status = not task.get("isCompleted", False)
    updates = {
        "isCompleted": new_status,
        "completedAt": datetime.now(timezone.utc).isoformat() if new_status else None,
    }
    group_tasks_col.update_one(
        {"groupId": group_id, "groupTaskId": group_task_id},
        {"$set": updates},
    )
    task.update(updates)

    user_map = get_group_user_map(group_id)
    return {
        "message": "Group task status updated",
        "task": serialize_group_task(task, user_map),
    }


@router.delete("/{group_id}/tasks/{group_task_id}")
def delete_group_task(
    group_id: str,
    group_task_id: str,
    user_id: str = Depends(get_current_user_id),
):
    membership = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if not membership:
        raise HTTPException(status_code=404, detail="Group not found")

    deleted = group_tasks_col.delete_one({"groupId": group_id, "groupTaskId": group_task_id})
    if deleted.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Group task not found")

    return {"message": "Group task deleted"}