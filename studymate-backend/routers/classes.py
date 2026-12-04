import uuid
from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field

from database import classes_col, get_current_user_id, subjects_col

router = APIRouter(prefix="/api/classes", tags=["Classes"])


# Request Schemas

class ClassCreateRequest(BaseModel):
    subjectId: str = Field(..., min_length=1)
    className: str = Field(..., min_length=1, max_length=150)
    time: str = Field(..., min_length=1, max_length=20)
    daysOfWeek: list[int] = Field(default_factory=list)
    repeatWeekly: bool = True


class ClassUpdateRequest(BaseModel):
    subjectId: Optional[str] = Field(default=None, min_length=1)
    className: Optional[str] = Field(default=None, min_length=1, max_length=150)
    time: Optional[str] = Field(default=None, min_length=1, max_length=20)
    daysOfWeek: Optional[list[int]] = None
    repeatWeekly: Optional[bool] = None


# Helpers

def validate_days_of_week(days: list[int]) -> list[int]:
    if not days:
        raise HTTPException(status_code=400, detail="Please select at least one day of the week")
    for d in days:
        if d < 0 or d > 6:
            raise HTTPException(status_code=400, detail="daysOfWeek values must be between 0 (Mon) and 6 (Sun)")
    return sorted(set(days))


def serialize_class(doc: dict, subject_map: Optional[dict] = None) -> dict:
    sub_id = doc["subjectId"]
    sub_info = subject_map.get(sub_id) if subject_map else None

    return {
        "classId": doc["classId"],
        "subjectId": sub_id,
        "subjectName": sub_info["name"] if sub_info else None,
        "colorHex": sub_info["colorHex"] if sub_info else "#4F46E5",
        "className": doc["className"],
        "time": doc["time"],
        "daysOfWeek": doc.get("daysOfWeek", []),
        "repeatWeekly": doc.get("repeatWeekly", True),
        "createdAt": doc.get("createdAt"),
    }


def get_user_subject_map(user_id: str) -> dict:
    cursor = subjects_col.find(
        {"userId": user_id},
        {"_id": 0, "subjectId": 1, "name": 1, "colorHex": 1},
    )
    return {doc["subjectId"]: doc for doc in cursor}


# Endpoints

@router.post("", status_code=status.HTTP_201_CREATED)
@router.post("/", status_code=status.HTTP_201_CREATED)
def create_class(
    payload: ClassCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_name = payload.className.strip()
    if not clean_name:
        raise HTTPException(status_code=400, detail="Class name cannot be blank")

    clean_time = payload.time.strip()
    if not clean_time:
        raise HTTPException(status_code=400, detail="Class time cannot be blank")

    clean_days = validate_days_of_week(payload.daysOfWeek)

    subject = subjects_col.find_one({"subjectId": payload.subjectId, "userId": user_id})
    if not subject:
        raise HTTPException(status_code=404, detail="Subject not found")

    class_doc = {
        "classId": str(uuid.uuid4()),
        "userId": user_id,
        "subjectId": payload.subjectId,
        "className": clean_name,
        "time": clean_time,
        "daysOfWeek": clean_days,
        "repeatWeekly": payload.repeatWeekly,
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }
    classes_col.insert_one(class_doc.copy())

    subject_map = {subject["subjectId"]: subject}
    return {
        "message": "Class created successfully",
        "class": serialize_class(class_doc, subject_map),
    }


@router.get("")
@router.get("/")
def list_classes(
    subjectId: Optional[str] = Query(default=None),
    user_id: str = Depends(get_current_user_id),
):
    query = {"userId": user_id}
    if subjectId:
        query["subjectId"] = subjectId

    cursor = classes_col.find(query).sort([("time", 1), ("createdAt", 1)])
    subject_map = get_user_subject_map(user_id)

    return {"classes": [serialize_class(doc, subject_map) for doc in cursor]}


@router.patch("/{class_id}")
def update_class(
    class_id: str,
    payload: ClassUpdateRequest,
    user_id: str = Depends(get_current_user_id),
):
    class_item = classes_col.find_one({"classId": class_id, "userId": user_id})
    if not class_item:
        raise HTTPException(status_code=404, detail="Class not found")

    updates = {}
    if payload.subjectId is not None:
        subject = subjects_col.find_one({"subjectId": payload.subjectId, "userId": user_id})
        if not subject:
            raise HTTPException(status_code=404, detail="Target subject not found")
        updates["subjectId"] = payload.subjectId

    if payload.className is not None:
        clean_name = payload.className.strip()
        if not clean_name:
            raise HTTPException(status_code=400, detail="Class name cannot be blank")
        updates["className"] = clean_name

    if payload.time is not None:
        clean_time = payload.time.strip()
        if not clean_time:
            raise HTTPException(status_code=400, detail="Class time cannot be blank")
        updates["time"] = clean_time

    if payload.daysOfWeek is not None:
        updates["daysOfWeek"] = validate_days_of_week(payload.daysOfWeek)

    if payload.repeatWeekly is not None:
        updates["repeatWeekly"] = payload.repeatWeekly

    if updates:
        classes_col.update_one({"classId": class_id, "userId": user_id}, {"$set": updates})
        class_item.update(updates)

    subject_map = get_user_subject_map(user_id)
    return {
        "message": "Class updated",
        "class": serialize_class(class_item, subject_map),
    }


@router.delete("/{class_id}")
def delete_class(
    class_id: str,
    user_id: str = Depends(get_current_user_id),
):
    deleted = classes_col.delete_one({"classId": class_id, "userId": user_id})
    if deleted.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Class not found")

    return {"message": "Class deleted"}
