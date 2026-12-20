import os
import sys
from datetime import datetime, timezone
from types import SimpleNamespace
from unittest.mock import MagicMock, patch

import pytest
from fastapi.testclient import TestClient

BACKEND_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
if BACKEND_DIR not in sys.path:
    sys.path.insert(0, BACKEND_DIR)

os.environ.setdefault("MONGO_URI", "mongodb://localhost:27017/system_test_mock")
os.environ.setdefault("DB_NAME", "StudyMate_SystemTest_DB")
os.environ.setdefault("TOKEN_EXPIRE_DAYS", "7")
os.environ.setdefault("CRON_SECRET", "test-cron-secret")

from tests.system.fake_mongo import FakeMongoClient  # noqa: E402

_fake_client = FakeMongoClient()
_fake_db = _fake_client[os.environ["DB_NAME"]]

if "database" not in sys.modules:
    _mongo_patcher = patch("pymongo.MongoClient", return_value=_fake_client)
    _mongo_patcher.start()

import authentication_service  # noqa: E402
import database  # noqa: E402
import firebase_service  # noqa: E402
from routers import (  # noqa: E402
    analytics,
    chatbot,
    classes,
    focus,
    groups,
    posts,
    reminders,
    subjects,
    tasks,
)

COLLECTION_ATTR_MAP = {
    "users_col": "users",
    "tokens_col": "session_tokens",
    "streaks_col": "streaks",
    "prefs_col": "reminder_preferences",
    "badges_col": "badges",
    "subjects_col": "subjects",
    "tasks_col": "tasks",
    "classes_col": "classes",
    "groups_col": "groups",
    "group_members_col": "group_members",
    "group_tasks_col": "group_tasks",
    "fcm_tokens_col": "fcm_tokens",
    "reminders_col": "reminders",
    "notifications_col": "notifications",
    "focus_sessions_col": "focus_sessions",
    "study_posts_col": "study_posts",
    "post_reports_col": "post_reports",
    "chat_messages_col": "chat_messages",
    "chat_conversations_col": "chat_conversations",
}

ALL_MODULES = [
    database,
    authentication_service,
    firebase_service,
    analytics,
    chatbot,
    classes,
    focus,
    groups,
    posts,
    reminders,
    subjects,
    tasks,
]


@pytest.fixture(autouse=True)
def reset_in_memory_db(monkeypatch):
    """Replace all module-level Mongo collections with a fresh in-memory FakeDatabase per test."""
    db = _fake_client[os.environ["DB_NAME"]]
    db.reset()

    monkeypatch.setattr(database, "client", _fake_client)
    monkeypatch.setattr(database, "db", db)
    monkeypatch.setattr(authentication_service, "client", _fake_client)

    for module in ALL_MODULES:
        for attr, col_name in COLLECTION_ATTR_MAP.items():
            if hasattr(module, attr):
                monkeypatch.setattr(module, attr, db[col_name])

    # Clear any dependency overrides left by unit tests so real Bearer auth executes end-to-end
    authentication_service.app.dependency_overrides.clear()

    # Stub only external network boundary (Firebase Cloud Messaging) while running internal code
    monkeypatch.setattr(firebase_service.firebase_admin, "_apps", {"default": object()})
    monkeypatch.setattr(firebase_service, "init_firebase", lambda: None)
    fake_send_resp = SimpleNamespace(
        success_count=1,
        failure_count=0,
        responses=[SimpleNamespace(success=True)],
    )
    monkeypatch.setattr(
        firebase_service.messaging,
        "send_each_for_multicast",
        lambda msg: fake_send_resp,
    )

    # Ensure CRON_SECRET is set predictably for cron authorization tests
    monkeypatch.setenv("CRON_SECRET", "test-cron-secret")

    yield db

    authentication_service.app.dependency_overrides.clear()


@pytest.fixture
def sys_client():
    """End-to-end FastAPI TestClient with NO auth dependency override."""
    authentication_service.app.dependency_overrides.clear()
    with TestClient(authentication_service.app) as c:
        yield c


@pytest.fixture
def today_str() -> str:
    return datetime.now(timezone.utc).date().isoformat()


def auth_headers(token: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {token}"}


def register_user(
    sys_client: TestClient,
    email: str = "duong@studymate.edu",
    username: str = "duong_vu",
    password: str = "StrongPass123",
    full_name: str = "Vu Duc Duong",
    local_date: str | None = None,
) -> dict:
    ld = local_date or datetime.now(timezone.utc).date().isoformat()
    resp = sys_client.post(
        "/api/auth/register",
        json={
            "email": email,
            "username": username,
            "password": password,
            "fullName": full_name,
            "localDate": ld,
        },
    )
    assert resp.status_code == 201, f"Register failed: {resp.status_code} {resp.text}"
    return resp.json()


def make_groq_mock(reply_text: str = "Here is your study plan!"):
    mock_groq = MagicMock()
    mock_groq.chat.completions.create.return_value = SimpleNamespace(
        choices=[SimpleNamespace(message=SimpleNamespace(content=reply_text))]
    )
    return mock_groq
