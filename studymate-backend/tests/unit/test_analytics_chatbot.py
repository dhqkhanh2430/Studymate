from types import SimpleNamespace
from unittest.mock import MagicMock, patch

from routers import analytics as analytics_router
from routers import chatbot as chatbot_router


def _make_sorted_cursor(docs):
    cursor = MagicMock()
    cursor.sort.return_value = cursor
    cursor.limit.return_value = docs
    cursor.__iter__.return_value = iter(docs)
    return cursor


class TestAnalyticsRouter:
    def test_parse_utc_iso_variants(self):
        dt_z = analytics_router._parse_utc_iso("2026-12-10T10:00:00Z")
        dt_naive = analytics_router._parse_utc_iso("2026-12-10T10:00:00")
        assert dt_z.isoformat() == "2026-12-10T10:00:00+00:00"
        assert dt_naive.isoformat() == "2026-12-10T10:00:00+00:00"

    def test_get_task_statistics_invalid_date_400(self, client):
        resp = client.get("/api/analytics/tasks?localDate=bad-date")
        assert resp.status_code == 400

    def test_get_task_statistics_empty_default_date(self, client):
        with (
            patch.object(analytics_router, "subjects_col") as s_col,
            patch.object(analytics_router, "tasks_col") as t_col,
        ):
            s_col.find.return_value = [{"subjectId": "s-empty", "name": "Art"}]
            t_col.find.return_value = []
            resp = client.get("/api/analytics/tasks")
        assert resp.status_code == 200
        body = resp.json()
        assert body["period"] == "all"
        assert body["fromDate"] is None
        assert body["summary"]["totalTasks"] == 0
        assert body["summary"]["completionRate"] == 0.0
        assert body["summary"]["onTimeRate"] == 0.0
        assert body["bySubject"][0]["completionRate"] == 0.0

    def test_get_task_statistics_period_and_all_outcomes(self, client):
        subjects = [{"subjectId": "s1", "name": "SE", "colorHex": "#112233"}]
        tasks = [
            {
                "subjectId": "s1",
                "dueDate": "2026-12-10",
                "dueAt": "2026-12-10T23:59:00+00:00",
                "isCompleted": True,
                "completedAt": "2026-12-10T12:00:00+00:00",
            },
            {
                "subjectId": "s1",
                "dueDate": "2026-12-10",
                "dueAt": "2026-12-10T10:00:00+00:00",
                "isCompleted": True,
                "completedAt": "2026-12-10T12:00:00+00:00",
            },
            {
                "subjectId": "s-unknown",
                "dueDate": "2026-12-11",
                "isCompleted": True,
                "completedAt": None,
            },
            {
                "subjectId": "s1",
                "dueDate": "2026-12-12",
                "isCompleted": False,
            },
        ]
        with (
            patch.object(analytics_router, "subjects_col") as s_col,
            patch.object(analytics_router, "tasks_col") as t_col,
        ):
            s_col.find.return_value = subjects
            t_col.find.return_value = tasks
            resp = client.get("/api/analytics/tasks?period=week&localDate=2026-12-12")
        assert resp.status_code == 200
        body = resp.json()
        assert body["fromDate"] == "2026-12-05"
        summary = body["summary"]
        assert summary["totalTasks"] == 4
        assert summary["completedTasks"] == 3
        assert summary["pendingTasks"] == 1
        assert summary["onTimeTasks"] == 2
        assert summary["lateTasks"] == 1
        assert summary["completionRate"] == 75.0
        assert summary["onTimeRate"] == 66.7
        assert len(body["bySubject"]) == 2


class TestChatbotHelpersAndConversations:
    def test_build_study_context_with_and_without_data(self):
        with (
            patch.object(chatbot_router, "users_col") as u_col,
            patch.object(chatbot_router, "subjects_col") as s_col,
            patch.object(chatbot_router, "tasks_col") as t_col,
        ):
            u_col.find_one.return_value = {"fullName": "Duong"}
            s_col.find.return_value = [{"subjectId": "s1", "name": "SE"}]
            t_col.find.return_value = _make_sorted_cursor(
                [{"title": "PA5", "dueDate": "2026-12-20", "priority": "high"}]
            )
            ctx = chatbot_router._build_study_context("user-123", subject_id="s1")
            assert "Duong" in ctx
            assert "SE" in ctx
            assert "PA5" in ctx

            u_col.find_one.return_value = None
            s_col.find.return_value = []
            t_col.find.return_value = _make_sorted_cursor([])
            ctx_empty = chatbot_router._build_study_context("user-123")
            assert "Student" in ctx_empty
            assert "None listed" in ctx_empty

    def test_conversations_crud(self, client):
        with (
            patch.object(chatbot_router, "chat_conversations_col") as c_col,
            patch.object(chatbot_router, "chat_messages_col") as m_col,
        ):
            c_col.find.return_value = _make_sorted_cursor([{"conversationId": "cv1", "title": "Math"}])
            assert len(client.get("/api/chat/conversations").json()["conversations"]) == 1

            resp_default = client.post("/api/chat/conversations")
            assert resp_default.status_code == 201
            assert resp_default.json()["conversation"]["title"] == "New Conversation"

            resp_blank = client.post("/api/chat/conversations", json={"title": "   "})
            assert resp_blank.status_code == 201
            assert resp_blank.json()["conversation"]["title"] == "New Conversation"

            resp_named = client.post("/api/chat/conversations", json={"title": "  Exam Prep  "})
            assert resp_named.status_code == 201
            assert resp_named.json()["conversation"]["title"] == "Exam Prep"

            assert client.patch("/api/chat/conversations/cv1", json={"title": "   "}).status_code == 400

            c_col.find_one_and_update.return_value = None
            assert client.patch("/api/chat/conversations/missing", json={"title": "New"}).status_code == 404

            c_col.find_one_and_update.return_value = {"conversationId": "cv1", "title": "Renamed"}
            resp_rename = client.patch("/api/chat/conversations/cv1", json={"title": "  Renamed  "})
            assert resp_rename.status_code == 200
            assert resp_rename.json()["conversation"]["title"] == "Renamed"

            resp_del = client.delete("/api/chat/conversations/cv1")
            assert resp_del.status_code == 200
            c_col.delete_one.assert_called_once()
            m_col.delete_many.assert_called_once()

    def test_messages_and_history_endpoints(self, client):
        with (
            patch.object(chatbot_router, "chat_messages_col") as m_col,
            patch.object(chatbot_router, "chat_conversations_col") as c_col,
        ):
            m_col.find.return_value = _make_sorted_cursor(
                [{"messageId": "m1", "content": "hi"}, {"messageId": "m2", "content": "hello"}]
            )
            assert len(client.get("/api/chat/conversations/cv1/messages").json()["messages"]) == 2
            hist_resp = client.get("/api/chat/history?limit=10")
            assert hist_resp.status_code == 200
            assert [m["messageId"] for m in hist_resp.json()["messages"]] == ["m2", "m1"]

            clear_resp = client.delete("/api/chat/history")
            assert clear_resp.status_code == 200
            m_col.delete_many.assert_called_once()
            c_col.delete_many.assert_called_once()


class TestChatbotSendMessage:
    def test_send_message_service_not_configured_503(self, client):
        with patch.object(chatbot_router, "client", None):
            resp = client.post("/api/chat/message", json={"message": "Hello"})
        assert resp.status_code == 503

    def test_send_message_blank_400(self, client):
        mock_groq = MagicMock()
        with patch.object(chatbot_router, "client", mock_groq):
            resp = client.post("/api/chat/message", json={"message": "   "})
        assert resp.status_code == 400

    def test_send_message_creates_conversation_when_id_missing_or_invalid(self, client):
        mock_groq = MagicMock()
        mock_groq.chat.completions.create.return_value = SimpleNamespace(
            choices=[SimpleNamespace(message=SimpleNamespace(content="Plan 2 hours today."))]
        )
        with (
            patch.object(chatbot_router, "client", mock_groq),
            patch.object(chatbot_router, "chat_conversations_col") as c_col,
            patch.object(chatbot_router, "chat_messages_col") as m_col,
            patch.object(chatbot_router, "_build_study_context", return_value="sys prompt"),
        ):
            c_col.find_one.return_value = None
            m_col.find.return_value = _make_sorted_cursor([])
            resp = client.post(
                "/api/chat/message",
                json={
                    "conversationId": "non-existent",
                    "message": "This is a very long question about preparing for my final exam",
                },
            )
        assert resp.status_code == 201
        assert resp.json()["botMessage"]["content"] == "Plan 2 hours today."
        inserted_conv = c_col.insert_one.call_args[0][0]
        assert inserted_conv["title"].endswith("...")
        m_col.insert_many.assert_called_once()

    def test_send_message_existing_conversation_and_empty_ai_reply_fallback(self, client):
        mock_groq = MagicMock()
        mock_groq.chat.completions.create.return_value = SimpleNamespace(
            choices=[SimpleNamespace(message=SimpleNamespace(content="   "))]
        )
        with (
            patch.object(chatbot_router, "client", mock_groq),
            patch.object(chatbot_router, "chat_conversations_col") as c_col,
            patch.object(chatbot_router, "chat_messages_col") as m_col,
            patch.object(chatbot_router, "_build_study_context", return_value="sys prompt"),
        ):
            c_col.find_one.return_value = {"conversationId": "cv1"}
            m_col.find.return_value = _make_sorted_cursor(
                [
                    {"role": "assistant", "content": "Hi!"},
                    {"role": "user", "content": "Help me"},
                ]
            )
            resp = client.post(
                "/api/chat/message",
                json={"conversationId": "cv1", "message": "Next step?", "subjectId": "s1"},
            )
        assert resp.status_code == 201
        assert "couldn't generate" in resp.json()["botMessage"]["content"]
        c_col.update_one.assert_called_once()

    def test_send_message_groq_exception_502(self, client):
        mock_groq = MagicMock()
        mock_groq.chat.completions.create.side_effect = RuntimeError("API down")
        with (
            patch.object(chatbot_router, "client", mock_groq),
            patch.object(chatbot_router, "chat_conversations_col") as c_col,
            patch.object(chatbot_router, "chat_messages_col") as m_col,
            patch.object(chatbot_router, "_build_study_context", return_value="sys prompt"),
        ):
            c_col.find_one.return_value = {"conversationId": "cv1"}
            m_col.find.return_value = _make_sorted_cursor([])
            resp = client.post(
                "/api/chat/message",
                json={"conversationId": "cv1", "message": "Hello"},
            )
        assert resp.status_code == 502
        assert "API down" in resp.json()["detail"]
