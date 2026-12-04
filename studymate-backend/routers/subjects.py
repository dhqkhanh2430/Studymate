import re
import uuid
from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field

from database import classes_col, get_current_user_id, subjects_col, tasks_col

router = APIRouter(prefix="/api/subjects", tags=["Subjects"])


#Request Schemas
class SubjectCreateRequest(BaseModel):
    name: str = Field(..., min_length=1, max_length=100)
    colorHex: str = Field(default="#4F46E5", pattern=r"^#[0-9A-Fa-f]{6}$")
    description: Optional[str] = Field(default=None, max_length=300)


class SubjectUpdateRequest(BaseModel):
    name: Optional[str] = Field(default=None, min_length=1, max_length=100)
    colorHex: Optional[str] = Field(default=None, pattern=r"^#[0-9A-Fa-f]{6}$")
    description: Optional[str] = Field(default=None, max_length=300)


#Response Formatter
def serialize_subject(doc: dict, user_id: str) -> dict:
    sub_id = doc["subjectId"]
    total_count = tasks_col.count_documents({"userId": user_id, "subjectId": sub_id})
    pending_count = tasks_col.count_documents(
        {"userId": user_id, "subjectId": sub_id, "isCompleted": False}
    )

    return {
        "subjectId": sub_id,
        "name": doc["name"],
        "colorHex": doc.get("colorHex", "#4F46E5"),
        "description": doc.get("description"),
        "pendingCount": pending_count,
        "totalCount": total_count,
    }


# Endpoints
@router.post("", status_code=status.HTTP_201_CREATED)
@router.post("/", status_code=status.HTTP_201_CREATED)
def create_subject(
    payload: SubjectCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_name = payload.name.strip()
    if not clean_name:
        raise HTTPException(status_code=400, detail="Subject name cannot be blank")

    #Block duplicate subject names (case-insensitive, regex-safe) for the same user
    existing = subjects_col.find_one(
        {"userId": user_id, "name": {"$regex": f"^{re.escape(clean_name)}$", "$options": "i"}}
    )
    if existing:
        raise HTTPException(status_code=409, detail="You already have a subject with this name")

    subject_doc = {
        "subjectId": str(uuid.uuid4()),
        "userId": user_id,
        "name": clean_name,
        "colorHex": payload.colorHex.upper(),
        "description": payload.description.strip() if payload.description else None,
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }
    subjects_col.insert_one(subject_doc.copy())

    return {
        "message": "Subject created successfully",
        "subject": serialize_subject(subject_doc, user_id),
    }


@router.get("")
@router.get("/")
def list_subjects(user_id: str = Depends(get_current_user_id)):
    cursor = subjects_col.find({"userId": user_id}).sort("createdAt", 1)
    return {"subjects": [serialize_subject(doc, user_id) for doc in cursor]}


@router.patch("/{subject_id}")
def update_subject(
    subject_id: str,
    payload: SubjectUpdateRequest,
    user_id: str = Depends(get_current_user_id),
):
    subject = subjects_col.find_one({"subjectId": subject_id, "userId": user_id})
    if not subject:
        raise HTTPException(status_code=404, detail="Subject not found")

    updates = {}
    if payload.name is not None:
        clean_name = payload.name.strip()
        if not clean_name:
            raise HTTPException(status_code=400, detail="Subject name cannot be blank")
        duplicate = subjects_col.find_one(
            {
                "userId": user_id,
                "subjectId": {"$ne": subject_id},
                "name": {"$regex": f"^{re.escape(clean_name)}$", "$options": "i"},
            }
        )
        if duplicate:
            raise HTTPException(status_code=409, detail="Another subject already uses this name")
        updates["name"] = clean_name

    if payload.colorHex is not None:
        updates["colorHex"] = payload.colorHex.upper()

    if payload.description is not None:
        updates["description"] = payload.description.strip() or None

    if updates:
        subjects_col.update_one({"subjectId": subject_id, "userId": user_id}, {"$set": updates})
        subject.update(updates)

    return {
        "message": "Subject updated",
        "subject": serialize_subject(subject, user_id),
    }


@router.delete("/{subject_id}")
def delete_subject(
    subject_id: str,
    user_id: str = Depends(get_current_user_id),
):
    deleted = subjects_col.delete_one({"subjectId": subject_id, "userId": user_id})
    if deleted.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Subject not found")

    #Cascade-delete any tasks and classes linked to this subject
    tasks_deleted = tasks_col.delete_many({"userId": user_id, "subjectId": subject_id})
    classes_deleted = classes_col.delete_many({"userId": user_id, "subjectId": subject_id})

    return {
        "message": "Subject deleted",
        "deletedTasksCount": tasks_deleted.deleted_count,
        "deletedClassesCount": classes_deleted.deleted_count,
    }
