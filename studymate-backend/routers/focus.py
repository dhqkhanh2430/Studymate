import uuid
from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field

from database import focus_sessions_col, get_current_user_id, groups_col, group_tasks_col, subjects_col, tasks_col

router = APIRouter(prefix="/api/focus", tags=["Focus Mode"])

VALID_TARGET_TYPES = {"subject", "task", "general"}


class FocusSessionCreateRequest(BaseModel):
    targetType: str = Field(default="subject")
    targetId: Optional[str] = None
    targetTitle: str = Field(..., min_length=1, max_length=150)
    subjectId: Optional[str] = None
    subjectName: Optional[str] = None
    plannedMinutes: int = Field(..., ge=1, le=180)
    actualSeconds: int = Field(..., ge=1, le=10800)
    backgroundSound: str = Field(default="None")
    status: str = Field(default="COMPLETED")  # COMPLETED | STOPPED_EARLY
    localDate: Optional[str] = None


def resolve_subject_info(
    user_id: str,
    target_type: str,
    target_id: Optional[str],
    target_title: str,
    subject_id: Optional[str] = None,
    subject_name: Optional[str] = None,
) -> tuple[Optional[str], Optional[str]]:
    res_id = subject_id.strip() if subject_id else None
    res_name = subject_name.strip() if subject_name else None

    if target_type == "subject":
        res_id = res_id or target_id
        res_name = res_name or target_title
    elif target_type == "task" and target_id:
        task_doc = tasks_col.find_one({"taskId": target_id, "userId": user_id})
        if task_doc:
            res_id = res_id or task_doc.get("subjectId")
            res_name = res_name or task_doc.get("subjectName")
        else:
            gtask_doc = group_tasks_col.find_one({"groupTaskId": target_id})
            if gtask_doc and gtask_doc.get("groupId"):
                grp = groups_col.find_one({"groupId": gtask_doc["groupId"]})
                if grp:
                    res_id = res_id or grp.get("subjectId")
                    res_name = res_name or grp.get("subjectName")

    # Tra cứu tên môn từ subjects_col nếu đã có subjectId nhưng thiếu subjectName
    if res_id and not res_name:
        subj = subjects_col.find_one({"subjectId": res_id})
        if subj:
            res_name = subj.get("name")

    return res_id, res_name


def serialize_session(doc: dict) -> dict:
    return {
        "sessionId": doc["sessionId"],
        "targetType": doc.get("targetType", "subject"),
        "targetId": doc.get("targetId"),
        "targetTitle": doc.get("targetTitle", ""),
        "subjectId": doc.get("subjectId"),
        "subjectName": doc.get("subjectName"),
        "plannedMinutes": doc.get("plannedMinutes", 25),
        "actualSeconds": doc.get("actualSeconds", 0),
        "backgroundSound": doc.get("backgroundSound", "None"),
        "status": doc.get("status", "COMPLETED"),
        "localDate": doc.get("localDate"),
        "completedAt": doc.get("completedAt"),
    }


@router.post("/sessions", status_code=status.HTTP_201_CREATED)
def save_focus_session(
    payload: FocusSessionCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_type = payload.targetType.strip().lower()
    if clean_type not in VALID_TARGET_TYPES:
        raise HTTPException(status_code=400, detail="targetType must be subject, task, or general")

    clean_title = payload.targetTitle.strip()
    if not clean_title:
        raise HTTPException(status_code=400, detail="targetTitle cannot be blank")

    clean_status = payload.status.strip().upper()
    if clean_status not in {"COMPLETED", "STOPPED_EARLY"}:
        clean_status = "COMPLETED"

    clean_target_id = payload.targetId.strip() if payload.targetId else None
    resolved_subject_id, resolved_subject_name = resolve_subject_info(
        user_id=user_id,
        target_type=clean_type,
        target_id=clean_target_id,
        target_title=clean_title,
        subject_id=payload.subjectId,
        subject_name=payload.subjectName,
    )

    now = datetime.now(timezone.utc)
    doc = {
        "sessionId": str(uuid.uuid4()),
        "userId": user_id,
        "targetType": clean_type,
        "targetId": clean_target_id,
        "targetTitle": clean_title,
        "subjectId": resolved_subject_id,
        "subjectName": resolved_subject_name,
        "plannedMinutes": payload.plannedMinutes,
        "actualSeconds": payload.actualSeconds,
        "backgroundSound": payload.backgroundSound.strip() or "None",
        "status": clean_status,
        "localDate": payload.localDate or now.date().isoformat(),
        "completedAt": now.isoformat(),
    }
    focus_sessions_col.insert_one(doc.copy())

    return {
        "message": "Focus session saved",
        "session": serialize_session(doc),
    }


@router.get("/sessions")
def list_focus_sessions(
    limit: int = Query(default=20, ge=1, le=100),
    user_id: str = Depends(get_current_user_id),
):
    all_docs = list(focus_sessions_col.find({"userId": user_id}).sort("completedAt", -1))
    total_seconds_all = sum(int(d.get("actualSeconds", 0)) for d in all_docs)

    # Tạo bảng tra nhanh tên môn học từ subjectId
    subject_name_map = {
        s["subjectId"]: s["name"]
        for s in subjects_col.find({"userId": user_id}, {"subjectId": 1, "name": 1})
        if s.get("subjectId") and s.get("name")
    }

    subject_totals: dict[str, dict] = {}
    for d in all_docs:
        sec = int(d.get("actualSeconds", 0))
        subj_id = d.get("subjectId")
        subj_name = d.get("subjectName")

        # Truy ngược môn học cho các phiên Task cũ bị thiếu subjectName
        if not subj_id and d.get("targetType") == "task" and d.get("targetId"):
            t_doc = tasks_col.find_one({"taskId": d["targetId"]}, {"subjectId": 1})
            if t_doc:
                subj_id = t_doc.get("subjectId")

        if subj_id and not subj_name:
            subj_name = subject_name_map.get(subj_id)

        if not subj_name and d.get("targetType") == "subject":
            subj_id = d.get("targetId")
            subj_name = d.get("targetTitle")

        # Cập nhật ngược vào document để lần sau đọc thẳng
        if subj_name and not d.get("subjectName"):
            d["subjectId"] = subj_id
            d["subjectName"] = subj_name

        if not subj_name:
            continue

        key = subj_id if subj_id else f"name:{subj_name.strip().lower()}"
        if key not in subject_totals:
            subject_totals[key] = {
                "subjectId": subj_id,
                "subjectName": subj_name,
                "totalSeconds": 0,
                "sessionCount": 0,
            }
        subject_totals[key]["totalSeconds"] += sec
        subject_totals[key]["sessionCount"] += 1

    by_subject = sorted(
        [
            {
                "subjectId": item["subjectId"],
                "subjectName": item["subjectName"],
                "totalSeconds": item["totalSeconds"],
                "totalMinutes": item["totalSeconds"] // 60,
                "sessionCount": item["sessionCount"],
            }
            for item in subject_totals.values()
        ],
        key=lambda x: x["totalSeconds"],
        reverse=True,
    )

    recent_sessions = [serialize_session(doc) for doc in all_docs[:limit]]
    return {
        "totalSessions": len(all_docs),
        "totalSeconds": total_seconds_all,
        "totalMinutes": total_seconds_all // 60,
        "bySubject": by_subject,
        "sessions": recent_sessions,
    }