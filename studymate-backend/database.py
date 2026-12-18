import os
from datetime import datetime, timezone

from dotenv import load_dotenv
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from pymongo import MongoClient


load_dotenv()

MONGO_URI = os.getenv("MONGO_URI")
DB_NAME = os.getenv("DB_NAME", "StudyMate_DB")
TOKEN_EXPIRE_DAYS = int(os.getenv("TOKEN_EXPIRE_DAYS", "7"))

if not MONGO_URI:
    raise RuntimeError("MONGO_URI is missing! Create a .env file first.")

client = MongoClient(MONGO_URI)
db = client[DB_NAME]

users_col = db["users"]
tokens_col = db["session_tokens"]
streaks_col = db["streaks"]
prefs_col = db["reminder_preferences"]
badges_col = db["badges"]
subjects_col = db["subjects"]
tasks_col = db["tasks"]
classes_col = db["classes"]
groups_col = db["groups"]
group_members_col = db["group_members"]
group_tasks_col = db["group_tasks"]
fcm_tokens_col = db["fcm_tokens"]
reminders_col = db["reminders"]
notifications_col = db["notifications"]
focus_sessions_col = db["focus_sessions"]
study_posts_col = db["study_posts"]
post_reports_col = db["post_reports"]
chat_messages_col = db["chat_messages"]
chat_conversations_col = db["chat_conversations"]

#Enforce uniqueness at the database level
users_col.create_index("email", unique=True)
users_col.create_index("username", unique=True)
users_col.create_index("userId", unique=True)
tokens_col.create_index("token", unique=True)
streaks_col.create_index("userId", unique=True)
subjects_col.create_index("subjectId", unique=True)
tasks_col.create_index("taskId", unique=True)
tasks_col.create_index([("userId", 1), ("subjectId", 1)])
classes_col.create_index("classId", unique=True)
classes_col.create_index([("userId", 1), ("subjectId", 1)])
groups_col.create_index("groupId", unique=True)
groups_col.create_index("inviteCode", unique=True)
group_members_col.create_index([("groupId", 1), ("userId", 1)], unique=True)
group_members_col.create_index("userId")
group_tasks_col.create_index("groupTaskId", unique=True)
group_tasks_col.create_index([("groupId", 1), ("dueDate", 1)])
fcm_tokens_col.create_index([("userId", 1), ("token", 1)], unique=True)
reminders_col.create_index("reminderId", unique=True)
reminders_col.create_index([("status", 1), ("scheduledAt", 1)])
reminders_col.create_index([("taskId", 1), ("userId", 1)])
notifications_col.create_index([("userId", 1), ("createdAt", -1)])
focus_sessions_col.create_index("sessionId", unique=True)
focus_sessions_col.create_index([("userId", 1), ("completedAt", -1)])
study_posts_col.create_index("postId", unique=True)
study_posts_col.create_index([("status", 1), ("createdAt", -1)])
study_posts_col.create_index([("authorId", 1), ("createdAt", -1)])
post_reports_col.create_index("reportId", unique=True)
post_reports_col.create_index([("status", 1), ("createdAt", -1)])
post_reports_col.create_index([("postId", 1), ("reporterId", 1)])
chat_messages_col.create_index([("userId", 1), ("createdAt", 1)])
chat_conversations_col.create_index("conversationId", unique=True)
chat_conversations_col.create_index([("userId", 1), ("updatedAt", -1)])

security = HTTPBearer()


def get_current_user_id(
    credentials: HTTPAuthorizationCredentials = Depends(security),
) -> str:
    token_str = credentials.credentials.strip()
    if not token_str:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Empty session token",
        )

    session = tokens_col.find_one({"token": token_str})
    if not session:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid token",
        )

    if datetime.now(timezone.utc) > datetime.fromisoformat(session["expiresAt"]):
        tokens_col.delete_one({"token": token_str})
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Token expired",
        )

    return session["userId"]