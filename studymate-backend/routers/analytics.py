from datetime import date, datetime, timedelta, timezone
from typing import Literal, Optional

from fastapi import APIRouter, Depends, HTTPException, Query

from database import focus_sessions_col, get_current_user_id, subjects_col, tasks_col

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
    if localDate:
        try:
            base_date = date.fromisoformat(localDate)
        except ValueError:
            raise HTTPException(status_code=400, detail="localDate must be YYYY-MM-DD")
    else:
        base_date = datetime.now(timezone.utc).date()

    query: dict = {"userId": user_id}
    start_date_str: Optional[str] = None
    end_date_str: Optional[str] = None

    if period == "week":
        start_date = base_date - timedelta(days=base_date.weekday())
        end_date = start_date + timedelta(days=6)
        start_date_str = start_date.isoformat()
        end_date_str = end_date.isoformat()
        query["dueDate"] = {"$gte": start_date_str, "$lte": end_date_str}
    elif period == "month":
        start_date = base_date.replace(day=1)
        next_month = (start_date.replace(day=28) + timedelta(days=4)).replace(day=1)
        end_date = next_month - timedelta(days=1)
        start_date_str = start_date.isoformat()
        end_date_str = end_date.isoformat()
        query["dueDate"] = {"$gte": start_date_str, "$lte": end_date_str}
    elif period == "semester":
        start_date = base_date - timedelta(days=120)
        end_date = base_date + timedelta(days=30)
        start_date_str = start_date.isoformat()
        end_date_str = end_date.isoformat()
        query["dueDate"] = {"$gte": start_date_str, "$lte": end_date_str}

    # Initialize Subject analytics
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
            "focusSeconds": 0,
        }

    # Daily Breakdown Data
    day_labels = ["M", "T", "W", "T", "F", "S", "S"]
    daily_map: dict[str, dict] = {}
    if period == "week" and start_date_str and end_date_str:
        start_d = date.fromisoformat(start_date_str)
        for i in range(7):
            d_str = (start_d + timedelta(days=i)).isoformat()
            daily_map[d_str] = {
                "dayShort": day_labels[i],
                "date": d_str,
                "totalTasks": 0,
                "completedTasks": 0,
                "hours": 0.0,
                "focusSeconds": 0,
            }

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
                "focusSeconds": 0,
            },
        )
        sub_entry["totalTasks"] += 1

        task_due_date = doc.get("dueDate", "")
        if task_due_date in daily_map:
            daily_map[task_due_date]["totalTasks"] += 1

        if doc.get("isCompleted"):
            completed_total += 1
            sub_entry["completedTasks"] += 1
            if task_due_date in daily_map:
                daily_map[task_due_date]["completedTasks"] += 1
                daily_map[task_due_date]["hours"] += 1.5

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

    # Query focus_sessions_col for real Focus Mode sessions
    all_focus_docs = list(focus_sessions_col.find({"userId": user_id}))
    period_focus_seconds = 0
    all_focus_seconds = 0

    for f_doc in all_focus_docs:
        sec = int(f_doc.get("actualSeconds", 0))
        all_focus_seconds += sec

        f_date_str = f_doc.get("localDate")
        if not f_date_str and f_doc.get("completedAt"):
            try:
                f_date_str = _parse_utc_iso(f_doc["completedAt"]).date().isoformat()
            except Exception:
                f_date_str = None

        in_period = True
        if period == "week" and start_date_str and end_date_str:
            s_d = (date.fromisoformat(start_date_str) - timedelta(days=7)).isoformat()
            e_d = (date.fromisoformat(end_date_str) + timedelta(days=2)).isoformat()
            if not f_date_str or not (s_d <= f_date_str <= e_d):
                in_period = False
        elif period == "month" and start_date_str and end_date_str:
            if not f_date_str or not (start_date_str <= f_date_str <= end_date_str):
                in_period = False

        if in_period:
            period_focus_seconds += sec
            if f_date_str and f_date_str in daily_map:
                daily_map[f_date_str]["focusSeconds"] += sec
                daily_map[f_date_str]["hours"] += round(sec / 3600.0, 2)

        f_sub_id = f_doc.get("subjectId")
        if f_sub_id and f_sub_id in subject_stats and in_period:
            subject_stats[f_sub_id]["focusSeconds"] += sec

    final_focus_seconds = period_focus_seconds if (period != "all" and period_focus_seconds > 0) else all_focus_seconds

    per_subject_list = []
    for entry in subject_stats.values():
        if entry["totalTasks"] > 0:
            entry["completionRate"] = round(
                (entry["completedTasks"] / entry["totalTasks"]) * 100, 1
            )
        per_subject_list.append(entry)

    overall_rate = round((completed_total / total_tasks) * 100, 1) if total_tasks > 0 else 0.0
    on_time_rate = round((on_time_count / completed_total) * 100, 1) if completed_total > 0 else 0.0

    daily_bars = list(daily_map.values()) if daily_map else []

    return {
        "period": period,
        "fromDate": start_date_str,
        "toDate": end_date_str,
        "summary": {
            "totalTasks": total_tasks,
            "completedTasks": completed_total,
            "pendingTasks": pending_total,
            "onTimeTasks": on_time_count,
            "lateTasks": late_count,
            "completionRate": overall_rate,
            "onTimeRate": on_time_rate,
            "totalFocusSeconds": final_focus_seconds,
            "totalFocusMinutes": final_focus_seconds // 60,
        },
        "bySubject": per_subject_list,
        "dailyBreakdown": daily_bars,
    }
