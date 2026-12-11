import os
import uuid
from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from groq import Groq
from pydantic import BaseModel, Field

from database import (
    chat_messages_col,
    get_current_user_id,
    subjects_col,
    tasks_col,
    users_col,
)

router = APIRouter(prefix="/api/chat", tags=["AI Study Assistant"])

GROQ_API_KEY = os.getenv("GROQ_API_KEY")
client = Groq(api_key=GROQ_API_KEY) if GROQ_API_KEY else None
MODEL_ID = "openai/gpt-oss-120b"


class ChatSendRequest(BaseModel):
    message: str = Field(..., min_length=1, max_length=2000)
    subjectId: Optional[str] = None


def _build_study_context(user_id: str, subject_id: Optional[str] = None) -> str:
    user = users_col.find_one({"userId": user_id}, {"fullName": 1}) or {}
    student_name = user.get("fullName", "Student")

    subjects = list(subjects_col.find({"userId": user_id}, {"subjectId": 1, "name": 1}))
    subject_names = [s["name"] for s in subjects]

    task_query: dict = {"userId": user_id, "isCompleted": False}
    if subject_id:
        task_query["subjectId"] = subject_id

    pending_tasks = list(
        tasks_col.find(task_query, {"title": 1, "dueDate": 1, "priority": 1})
        .sort("dueDate", 1)
        .limit(8)
    )
    tasks_summary = (
        "; ".join(
            f"{t['title']} (due {t['dueDate']}, {t.get('priority', 'medium')})"
            for t in pending_tasks
        )
        or "None"
    )

    return (
        f"You are StudyMate AI, a concise, encouraging study assistant helping {student_name}. "
        f"Enrolled subjects: {', '.join(subject_names) or 'None listed'}. "
        f"Upcoming pending tasks: {tasks_summary}. "
        "Help the student plan their study schedule, break down assignments, or explain concepts clearly."
    )


@router.get("/history")
def get_chat_history(
    limit: int = Query(default=30, ge=1, le=100),
    user_id: str = Depends(get_current_user_id),
):
    docs = list(
        chat_messages_col.find({"userId": user_id}, {"_id": 0})
        .sort("createdAt", -1)
        .limit(limit)
    )
    docs.reverse()
    return {"messages": docs}


@router.delete("/history")
def clear_chat_history(user_id: str = Depends(get_current_user_id)):
    chat_messages_col.delete_many({"userId": user_id})
    return {"message": "Chat history cleared"}


@router.post("/message", status_code=status.HTTP_201_CREATED)
def send_chat_message(
    payload: ChatSendRequest,
    user_id: str = Depends(get_current_user_id),
):
    if not client:
        raise HTTPException(
            status_code=503,
            detail="AI service is not configured (missing GROQ_API_KEY)",
        )

    clean_msg = payload.message.strip()
    if not clean_msg:
        raise HTTPException(status_code=400, detail="Message cannot be blank")

    recent_docs = list(
        chat_messages_col.find({"userId": user_id})
        .sort("createdAt", -1)
        .limit(10)
    )
    recent_docs.reverse()

    messages = [
        {"role": "system", "content": _build_study_context(user_id, payload.subjectId)}
    ]
    for doc in recent_docs:
        messages.append({
            "role": "assistant" if doc["role"] == "assistant" else "user",
            "content": doc["content"],
        })
    messages.append({"role": "user", "content": clean_msg})

    try:
        completion = client.chat.completions.create(
            model=MODEL_ID,
            messages=messages,
            temperature=0.7,
            max_tokens=800,
        )
        reply_text = (completion.choices[0].message.content or "").strip()
        if not reply_text:
            reply_text = "I couldn't generate a response right now. Please try rephrasing."
    except Exception as exc:
        raise HTTPException(status_code=502, detail=f"AI provider error: {str(exc)}")

    now = datetime.now(timezone.utc)
    user_msg_doc = {
        "messageId": str(uuid.uuid4()),
        "userId": user_id,
        "role": "user",
        "content": clean_msg,
        "createdAt": now.isoformat(),
    }
    bot_msg_doc = {
        "messageId": str(uuid.uuid4()),
        "userId": user_id,
        "role": "assistant",
        "content": reply_text,
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }

    chat_messages_col.insert_many([user_msg_doc.copy(), bot_msg_doc.copy()])

    return {
        "userMessage": user_msg_doc,
        "botMessage": bot_msg_doc,
    }