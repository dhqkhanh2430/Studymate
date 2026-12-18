import os
import uuid
from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from groq import Groq
from pydantic import BaseModel, Field

from database import (
    chat_conversations_col,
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


class ConversationCreateRequest(BaseModel):
    title: Optional[str] = Field(default=None, max_length=100)


class ConversationRenameRequest(BaseModel):
    title: str = Field(..., min_length=1, max_length=100)


class ChatSendRequest(BaseModel):
    message: str = Field(..., min_length=1, max_length=2000)
    subjectId: Optional[str] = None
    conversationId: Optional[str] = None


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


@router.get("/conversations")
def list_conversations(user_id: str = Depends(get_current_user_id)):
    docs = list(chat_conversations_col.find({"userId": user_id}, {"_id": 0}).sort("updatedAt", -1))
    return {"conversations": docs}


@router.post("/conversations", status_code=status.HTTP_201_CREATED)
def create_conversation(
    payload: Optional[ConversationCreateRequest] = None,
    user_id: str = Depends(get_current_user_id),
):
    now = datetime.now(timezone.utc).isoformat()
    raw_title = payload.title.strip() if payload and payload.title and payload.title.strip() else "New Conversation"
    conv_doc = {
        "conversationId": str(uuid.uuid4()),
        "userId": user_id,
        "title": raw_title,
        "createdAt": now,
        "updatedAt": now,
    }
    chat_conversations_col.insert_one(conv_doc.copy())
    conv_doc.pop("_id", None)
    return {"conversation": conv_doc}


@router.patch("/conversations/{conversation_id}")
def rename_conversation(
    conversation_id: str,
    payload: ConversationRenameRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_title = payload.title.strip()
    if not clean_title:
        raise HTTPException(status_code=400, detail="Title cannot be blank")
    now = datetime.now(timezone.utc).isoformat()
    result = chat_conversations_col.find_one_and_update(
        {"conversationId": conversation_id, "userId": user_id},
        {"$set": {"title": clean_title, "updatedAt": now}},
        return_document=True,
    )
    if not result:
        raise HTTPException(status_code=404, detail="Conversation not found")
    result.pop("_id", None)
    return {"conversation": result}


@router.delete("/conversations/{conversation_id}")
def delete_conversation(
    conversation_id: str,
    user_id: str = Depends(get_current_user_id),
):
    chat_conversations_col.delete_one({"conversationId": conversation_id, "userId": user_id})
    chat_messages_col.delete_many({"conversationId": conversation_id, "userId": user_id})
    return {"message": "Conversation deleted"}


@router.get("/conversations/{conversation_id}/messages")
def get_conversation_messages(
    conversation_id: str,
    user_id: str = Depends(get_current_user_id),
):
    docs = list(
        chat_messages_col.find(
            {"conversationId": conversation_id, "userId": user_id},
            {"_id": 0},
        ).sort("createdAt", 1)
    )
    return {"messages": docs}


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
    chat_conversations_col.delete_many({"userId": user_id})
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

    now_iso = datetime.now(timezone.utc).isoformat()
    conv_id = payload.conversationId

    if conv_id:
        conv = chat_conversations_col.find_one({"conversationId": conv_id, "userId": user_id})
        if not conv:
            conv_id = None

    if not conv_id:
        conv_id = str(uuid.uuid4())
        auto_title = clean_msg[:30] + ("..." if len(clean_msg) > 30 else "")
        chat_conversations_col.insert_one({
            "conversationId": conv_id,
            "userId": user_id,
            "title": auto_title,
            "createdAt": now_iso,
            "updatedAt": now_iso,
        })
    else:
        chat_conversations_col.update_one(
            {"conversationId": conv_id},
            {"$set": {"updatedAt": now_iso}},
        )

    recent_docs = list(
        chat_messages_col.find({"conversationId": conv_id, "userId": user_id})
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

    user_msg_doc = {
        "messageId": str(uuid.uuid4()),
        "conversationId": conv_id,
        "userId": user_id,
        "role": "user",
        "content": clean_msg,
        "createdAt": now_iso,
    }
    bot_msg_doc = {
        "messageId": str(uuid.uuid4()),
        "conversationId": conv_id,
        "userId": user_id,
        "role": "assistant",
        "content": reply_text,
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }

    chat_messages_col.insert_many([user_msg_doc.copy(), bot_msg_doc.copy()])

    return {
        "conversationId": conv_id,
        "userMessage": user_msg_doc,
        "botMessage": bot_msg_doc,
    }
