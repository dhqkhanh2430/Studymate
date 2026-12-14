from datetime import date, datetime, timedelta, timezone
from typing import Literal, Optional

from fastapi import APIRouter, Depends, HTTPException, Query

from database import get_current_user_id, subjects_col, tasks_col

router = APIRouter(prefix="/api/analytics", tags=["Analytics"])

PERIOD_DAYS = {
    "week": 7,
    "month": 30,
    "semester": 120,
}


def _parse_utc_iso(iso_str: str) -> datetime:
    dt = datetime.fromisoformat(iso_str.replace("Z", "+00:00"))
    if dt.tzinfo is None:
        dt = dt.replace(tzinfo=timezone.utc)
    return dt.astimezone(timezone.utc)


@router.get("/tasks")
def get_task_statistics(
    period: Literal["week", "month", "semester", "all"] = Query(default="all"),
    localDate: Optional[str] = Query(default=None, description="Client date YYYY-MM-DD"),
    user_id: str = Depends(get_current_user_id),
):
    #Get local date and parse date
    if localDate:
        try:
            base_date = date.fromisoformat(localDate)
        except ValueError:
            raise HTTPException(status_code=400, detail="localDate must be YYYY-MM-DD")
    else:
        base_date = datetime.now(timezone.utc).date()

    query: dict = {"userId": user_id}
    start_date_str: Optional[str] = None
    if period != "all":
        start_date_str = (base_date - timedelta(days=PERIOD_DAYS[period])).isoformat()
        query["dueDate"] = {"$gte": start_date_str}

    #Initialize Subject analytics
    subject_cursor = subjects_col.find(
        {"userId": user_id},
        {"_id": 0, "subjectId": 1, "name": 1, "colorHex": 1},
    )
    subject_stats: dict[str, dict] = {}
    for sub in subject_cursor:
        subject_stats[sub["subjectId"]] = {
            "subjectId": sub["subjectId"],
            "subjectName": sub["name"],
            "colorHex": sub.get("colorHex", "#4F46E5"),
            "totalTasks": 0,
            "completedTasks": 0,
            "pendingTasks": 0,
            "completionRate": 0.0,
        }

    #Browse tasks
    total_tasks = 0
    completed_total = 0
    pending_total = 0
    on_time_count = 0
    late_count = 0

    for doc in tasks_col.find(query):
        total_tasks += 1
        sub_id = doc["subjectId"]
        sub_entry = subject_stats.setdefault(
            sub_id,
            {
                "subjectId": sub_id,
                "subjectName": "Unknown Subject",
                "colorHex": "#4F46E5",
                "totalTasks": 0,
                "completedTasks": 0,
                "pendingTasks": 0,
                "completionRate": 0.0,
            },
        )
        sub_entry["totalTasks"] += 1

        if doc.get("isCompleted"):
            completed_total += 1
            sub_entry["completedTasks"] += 1

            #Compare completeAt and dueAt (dueAt default time is 23:59:00 UTC)
            due_iso = doc.get("dueAt") or f"{doc['dueDate']}T23:59:00+00:00"
            completed_iso = doc.get("completedAt")
            if completed_iso:
                if _parse_utc_iso(completed_iso) <= _parse_utc_iso(due_iso):
                    on_time_count += 1
                else:
                    late_count += 1
            else:
                on_time_count += 1
        else:
            pending_total += 1
            sub_entry["pendingTasks"] += 1

    #Calculate completion rate for each subject and overall
    per_subject_list = []
    for entry in subject_stats.values():
        if entry["totalTasks"] > 0:
            entry["completionRate"] = round(
                (entry["completedTasks"] / entry["totalTasks"]) * 100, 1
            )
        per_subject_list.append(entry)
    #Prevent dividing by 0 (some subject may have zero tasks)
    overall_rate = round((completed_total / total_tasks) * 100, 1) if total_tasks > 0 else 0.0
    on_time_rate = round((on_time_count / completed_total) * 100, 1) if completed_total > 0 else 0.0

    return {
        "period": period,
        "fromDate": start_date_str,
        "summary": {
            "totalTasks": total_tasks,
            "completedTasks": completed_total,#FR9.1.1
            "pendingTasks": pending_total,#FR9.1.3
            "onTimeTasks": on_time_count,#FR9.1.2
            "lateTasks": late_count,#FR9.1.2
            "completionRate": overall_rate,
            "onTimeRate": on_time_rate,
        },
        "bySubject": per_subject_list, #FR9.1.4
    }