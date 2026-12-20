"""End-to-end API system tests for AI Study Assistant (chatbot router — external Groq API stubbed)."""
from unittest.mock import MagicMock

from routers import chatbot
from tests.system.conftest import auth_headers, make_groq_mock, register_user


class TestChatbotSystem:
    def test_chat_01_conversation_crud(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]

        created = sys_client.post("/api/chat/conversations", json={"title": "  Exam Prep  "}, headers=auth_headers(tok))
        assert created.status_code == 201
        cid = created.json()["conversation"]["conversationId"]
        assert created.json()["conversation"]["title"] == "Exam Prep"

        renamed = sys_client.patch(f"/api/chat/conversations/{cid}", json={"title": "Finals Prep"}, headers=auth_headers(tok))
        assert renamed.status_code == 200
        assert renamed.json()["conversation"]["title"] == "Finals Prep"

        assert len(sys_client.get("/api/chat/conversations", headers=auth_headers(tok)).json()["conversations"]) == 1
        assert sys_client.delete(f"/api/chat/conversations/{cid}", headers=auth_headers(tok)).status_code == 200
        assert sys_client.get("/api/chat/conversations", headers=auth_headers(tok)).json()["conversations"] == []

    def test_chat_02_send_message_creates_auto_titled_conversation_and_persists_history(self, sys_client, monkeypatch, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub_id = sys_client.post("/api/subjects", json={"name": "Calculus"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]
        sys_client.post("/api/tasks", json={"subjectId": sub_id, "title": "Integrals HW", "dueDate": today_str}, headers=auth_headers(tok))

        monkeypatch.setattr(chatbot, "client", make_groq_mock("Focus on substitution first."))

        resp = sys_client.post(
            "/api/chat/message",
            json={"message": "How should I study for Calculus Integrals HW tonight?", "subjectId": sub_id},
            headers=auth_headers(tok),
        )
        assert resp.status_code == 201
        data = resp.json()
        cid = data["conversationId"]
        assert data["botMessage"]["content"] == "Focus on substitution first."

        msgs = sys_client.get(f"/api/chat/conversations/{cid}/messages", headers=auth_headers(tok)).json()["messages"]
        assert [m["role"] for m in msgs] == ["user", "assistant"]

        hist = sys_client.get("/api/chat/history", headers=auth_headers(tok)).json()["messages"]
        assert len(hist) == 2

    def test_chat_03_unconfigured_client_returns_503(self, sys_client, monkeypatch, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        monkeypatch.setattr(chatbot, "client", None)
        resp = sys_client.post("/api/chat/message", json={"message": "Hello"}, headers=auth_headers(tok))
        assert resp.status_code == 503

    def test_chat_04_provider_error_returns_502(self, sys_client, monkeypatch, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        bad_mock = MagicMock()
        bad_mock.chat.completions.create.side_effect = RuntimeError("timeout")
        monkeypatch.setattr(chatbot, "client", bad_mock)
        resp = sys_client.post("/api/chat/message", json={"message": "Hello"}, headers=auth_headers(tok))
        assert resp.status_code == 502

    def test_chat_05_clear_history_wipes_conversations_and_messages(self, sys_client, monkeypatch, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        monkeypatch.setattr(chatbot, "client", make_groq_mock("Sure!"))
        sys_client.post("/api/chat/message", json={"message": "Plan my day"}, headers=auth_headers(tok))

        assert sys_client.delete("/api/chat/history", headers=auth_headers(tok)).status_code == 200
        assert sys_client.get("/api/chat/conversations", headers=auth_headers(tok)).json()["conversations"] == []
        assert sys_client.get("/api/chat/history", headers=auth_headers(tok)).json()["messages"] == []
