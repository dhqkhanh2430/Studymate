import uuid
from datetime import date, datetime, timedelta, timezone
from typing import Optional

from fastapi import FastAPI, Header, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from passlib.context import CryptContext
from pydantic import BaseModel, EmailStr, Field
from database import (
    DB_NAME,
    TOKEN_EXPIRE_DAYS,
    badges_col,
    client,
    prefs_col,
    streaks_col,
    tokens_col,
    users_col,
    fcm_tokens_col,
)
from routers.subjects import router as subjects_router
from routers.tasks import router as tasks_router
from routers.classes import router as classes_router
from routers.groups import router as groups_router
from routers.reminders import router as reminders_router
from routers.focus import router as focus_router
from routers.posts import router as posts_router
from routers.chatbot import router as chatbot_router
from routers.analytics import router as analytics_router

app = FastAPI(title="StudyMate Auth API", version="1.0.0")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(subjects_router)
app.include_router(tasks_router)
app.include_router(classes_router)
app.include_router(groups_router)
app.include_router(reminders_router)
app.include_router(focus_router)
app.include_router(posts_router)
app.include_router(chatbot_router)
app.include_router(analytics_router)

import asyncio
import os
from routers.reminders import check_and_send_due_reminders

@app.on_event("startup")
async def start_reminder_background_loop():
    async def reminder_loop():
        while True:
            await asyncio.sleep(30)
            try:
                secret = os.getenv("CRON_SECRET")
                check_and_send_due_reminders(x_cron_secret=secret)
            except Exception:
                pass
    asyncio.create_task(reminder_loop())

pwd_context = CryptContext(schemes=["bcrypt"], deprecated="auto")

#Request schemas
class RegisterRequest(BaseModel):
    email: EmailStr
    username: str = Field(..., min_length=3, max_length=30)
    password: str = Field(..., min_length=6)
    fullName: str = Field(..., min_length=1)
    localDate: date  #"YYYY-MM-DD"


class LoginRequest(BaseModel):
    identifier: str  #email OR username
    password: str
    localDate: date   #"YYYY-MM-DD"


#Core helpers
def sanitize_user(user_doc: dict) -> dict:
    clean = dict(user_doc)
    clean.pop("_id", None)
    clean.pop("passwordHash", None)
    return clean

def validate_logical_date(local_date: date):
    today_utc = datetime.now(timezone.utc).date()
    if abs((local_date - today_utc).days) > 1:
        raise HTTPException(
            status_code=400,
            detail="localDate is out of range (must match current date)",
        )


def update_streak_and_badges(user_id: str, local_date_str: str) -> tuple[dict, list[dict]]:
    try:
        today = date.fromisoformat(local_date_str)
    except ValueError:
        raise HTTPException(status_code=400, detail="localDate must be YYYY-MM-DD")

    yesterday_str = (today - timedelta(days=1)).isoformat()
    streak = streaks_col.find_one({"userId": user_id})

    if not streak:
        streak = {
            "userId": user_id,
            "currentStreak": 1,
            "longestStreak": 1,
            "lastLoginDate": local_date_str,
        }
        streaks_col.insert_one(streak.copy())
    elif streak["lastLoginDate"] != local_date_str:
        new_current = streak["currentStreak"] + 1 if streak["lastLoginDate"] == yesterday_str else 1
        new_longest = max(streak["longestStreak"], new_current)

        streaks_col.update_one(
            {"userId": user_id},
            {"$set": {
                "currentStreak": new_current,
                "longestStreak": new_longest,
                "lastLoginDate": local_date_str,
            }},
        )
        streak["currentStreak"] = new_current
        streak["longestStreak"] = new_longest
        streak["lastLoginDate"] = local_date_str

        if new_current in (7, 30, 100):
            badges_col.update_one(
                {"userId": user_id, "milestoneDays": new_current},
                {"$setOnInsert": {
                    "badgeId": str(uuid.uuid4()),
                    "userId": user_id,
                    "name": f"{new_current}-Day Study Streak",
                    "milestoneDays": new_current,
                    "awardedAt": local_date_str,
                }},
                upsert=True,
            )

    streak.pop("_id", None)
    badges = list(badges_col.find({"userId": user_id}, {"_id": 0}))
    return streak, badges


#Endpoints
@app.get("/health")
def health():
    client.admin.command("ping")
    return {"status": "connected", "db": DB_NAME}


@app.post("/api/auth/register", status_code=201)
def register(req: RegisterRequest):
    email_clean = req.email.lower().strip()
    username_clean = req.username.strip()

    if users_col.find_one({"$or": [{"email": email_clean}, {"username": username_clean}]}):
        raise HTTPException(status_code=409, detail="Email or username already exists")

    user_id = str(uuid.uuid4())
    now = datetime.now(timezone.utc)
    expires = now + timedelta(days=TOKEN_EXPIRE_DAYS)

    user_doc = {
        "userId": user_id,
        "email": email_clean,
        "username": username_clean,
        "passwordHash": pwd_context.hash(req.password),
        "fullName": req.fullName.strip(),
        "avatarUrl": None,
        "emailVerified": False,
        "role": "STUDENT",
        "createdAt": now.isoformat(),
    }
    users_col.insert_one(user_doc)

    #Create default ReminderPreference
    prefs_col.insert_one({
        "userId": user_id,
        "pushEnabled": True,
        "emailEnabled": True,
        "inAppEnabled": True,
        "defaultOffsetsMinutes": [10080, 4320, 1440, 60],
    })

    #Issue initial SessionToken so user is logged in immediately after registration 
    session_doc = {
        "token": str(uuid.uuid4()),
        "userId": user_id,
        "issuedAt": now.isoformat(),
        "expiresAt": expires.isoformat(),
    }
    tokens_col.insert_one(session_doc.copy())

    streak, badges = update_streak_and_badges(user_id, req.localDate.isoformat())

    return {
        "user": sanitize_user(user_doc),
        "session": session_doc,
        "streak": streak,
        "badges": badges,
    }


@app.post("/api/auth/login")
def login(req: LoginRequest):
    validate_logical_date(req.localDate)
    ident = req.identifier.strip()
    user = users_col.find_one({
        "$or": [{"email": ident.lower()}, {"username": ident}]
    })

    if not user or not pwd_context.verify(req.password, user["passwordHash"]):
        raise HTTPException(status_code=401, detail="Invalid email/username or password")

    user_id = user["userId"]
    now = datetime.now(timezone.utc)
    expires = now + timedelta(days=TOKEN_EXPIRE_DAYS)

    session_doc = {
        "token": str(uuid.uuid4()),
        "userId": user_id,
        "issuedAt": now.isoformat(),
        "expiresAt": expires.isoformat(),
    }
    tokens_col.insert_one(session_doc.copy())

    streak, badges = update_streak_and_badges(user_id, req.localDate.isoformat())

    return {
        "user": sanitize_user(user),
        "session": session_doc,
        "streak": streak,
        "badges": badges,
    }


@app.get("/api/auth/session")
def check_session(authorization: Optional[str] = Header(None), localDate: Optional[date] = None):
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Missing token")
    token_str = authorization.split(" ", 1)[1].strip()
    session = tokens_col.find_one({"token": token_str})
    if not session:
        raise HTTPException(status_code=401, detail="Invalid token")
    if datetime.now(timezone.utc) > datetime.fromisoformat(session["expiresAt"]):
        tokens_col.delete_one({"token": token_str})
        raise HTTPException(status_code=401, detail="Token expired")

    user_id = session["userId"]
    user = users_col.find_one({"userId": session["userId"]})
    if not user:
        raise HTTPException(status_code=401, detail="User not found")
    session.pop("_id", None)
    if localDate:
        validate_logical_date(localDate)
        streak, badges = update_streak_and_badges(user_id, localDate.isoformat())
    else:
        streak = streaks_col.find_one({"userId": user_id}, {"_id": 0})
        badges = list(badges_col.find({"userId": user_id}, {"_id": 0}))

    return {
        "valid": True,
        "user": sanitize_user(user),
        "session": session,
        "streak": streak,
        "badges": badges,
    }

class LogoutRequest(BaseModel):
    fcmToken: Optional[str] = None


@app.post("/api/auth/logout")
def logout(
    req: Optional[LogoutRequest] = None,
    authorization: Optional[str] = Header(None),
):
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Missing token")

    token_str = authorization.split(" ", 1)[1].strip()
    session = tokens_col.find_one_and_delete({"token": token_str})
    if not session:
        raise HTTPException(status_code=401, detail="Invalid or already logged out token")

    if req and req.fcmToken:
        fcm_tokens_col.delete_one({
            "userId": session["userId"],
            "token": req.fcmToken.strip(),
        })

    return {"message": "Logged out successfully"}