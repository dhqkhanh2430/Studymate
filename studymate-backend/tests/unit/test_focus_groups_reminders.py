from datetime import datetime, timedelta, timezone
from unittest.mock import patch

from routers import focus as focus_router
from routers import groups as groups_router
from routers import reminders as reminders_router


class TestFocusRouter:
    def test_save_focus_session_normal(self, client):
        with (
            patch.object(focus_router, "focus_sessions_col") as f_col,
            patch.object(focus_router, "subjects_col") as s_col,
        ):
            s_col.find_one.return_value = {"name": "Linear Algebra"}
            resp = client.post(
                "/api/focus/sessions",
                json={
                    "targetType": "subject",
                    "targetId": "s1",
                    "targetTitle": "Linear Algebra",
                    "plannedMinutes": 25,
                    "actualSeconds": 1500,
                    "backgroundSound": "Rain",
                },
            )
        assert resp.status_code == 201
        assert resp.json()["session"]["actualSeconds"] == 1500
        f_col.insert_one.assert_called_once()

    def test_save_focus_session_bva_invalid_minutes_422(self, client):
        resp = client.post(
            "/api/focus/sessions",
            json={"targetTitle": "Study", "plannedMinutes": 181, "actualSeconds": 60},
        )
        assert resp.status_code == 422

    def test_save_focus_session_invalid_target_type_400(self, client):
        resp = client.post(
            "/api/focus/sessions",
            json={"targetType": "invalid", "targetTitle": "Study", "plannedMinutes": 25, "actualSeconds": 60},
        )
        assert resp.status_code == 400


class TestGroupsRouter:
    def test_join_group_invalid_code_404(self, client):
        with patch.object(groups_router, "groups_col") as g_col:
            g_col.find_one.return_value = None
            resp = client.post("/api/groups/join", json={"inviteCode": "BAD123"})
        assert resp.status_code == 404

    def test_join_group_already_member_409(self, client):
        with (
            patch.object(groups_router, "groups_col") as g_col,
            patch.object(groups_router, "group_members_col") as m_col,
        ):
            g_col.find_one.return_value = {"groupId": "g1", "inviteCode": "ABC123"}
            m_col.find_one.return_value = {"groupId": "g1", "userId": "user-123"}
            resp = client.post("/api/groups/join", json={"inviteCode": "abc123"})
        assert resp.status_code == 409

    def test_create_group_task_invalid_priority_400(self, client):
        with patch.object(groups_router, "group_members_col") as m_col:
            m_col.find_one.return_value = {"groupId": "g1", "userId": "user-123", "role": "LEADER"}
            resp = client.post(
                "/api/groups/g1/tasks",
                json={"title": "Slide", "priority": "urgent"},
            )
        assert resp.status_code == 400


class TestRemindersRouter:
    def test_format_offset_label_bva(self):
        assert reminders_router._format_offset_label(1) == "1 minute"
        assert reminders_router._format_offset_label(60) == "1 hour"
        assert reminders_router._format_offset_label(1440) == "1 day"
        assert reminders_router._format_offset_label(2880) == "2 days"

    def test_cron_check_unauthorized_when_secret_mismatch(self, client):
        with patch.dict("os.environ", {"CRON_SECRET": "top-secret"}):
            resp = client.post("/api/reminders/cron/check", headers={"x-cron-secret": "wrong"})
        assert resp.status_code == 401

    def test_cron_check_processes_due_reminder(self, client):
        with (
            patch.dict("os.environ", {"CRON_SECRET": "top-secret"}),
            patch.object(reminders_router, "reminders_col") as r_col,
            patch.object(reminders_router, "notifications_col") as n_col,
            patch.object(reminders_router, "send_push_to_user", return_value=1),
        ):
            r_col.find.return_value = [
                {
                    "reminderId": "r1",
                    "userId": "user-123",
                    "taskId": "t1",
                    "taskTitle": "Essay",
                    "offsetLabel": "1 hour",
                }
            ]
            resp = client.post("/api/reminders/cron/check", headers={"x-cron-secret": "top-secret"})
        assert resp.status_code == 200
        assert resp.json()["remindersProcessed"] == 1
        assert resp.json()["pushesSent"] == 1
        n_col.insert_one.assert_called_once()

    def test_sync_task_reminders_short_deadline_fallback(self):
        due_iso = (datetime.now(timezone.utc) + timedelta(minutes=2)).isoformat()
        with (
            patch.object(reminders_router, "reminders_col") as r_col,
            patch.object(reminders_router, "prefs_col") as p_col,
        ):
            p_col.find_one.return_value = {"defaultOffsetsMinutes": [60, 1440]}
            reminders_router.sync_task_reminders("u1", "t1", "Quick Task", due_iso)
        r_col.insert_one.assert_called_once()


class TestFocusRouterExtended:
    def test_save_focus_session_blank_title_400(self, client):
        resp = client.post(
            "/api/focus/sessions",
            json={"targetType": "general", "targetTitle": "   ", "plannedMinutes": 25, "actualSeconds": 60},
        )
        assert resp.status_code == 400

    def test_save_focus_session_task_and_group_task_resolution(self, client):
        with (
            patch.object(focus_router, "focus_sessions_col"),
            patch.object(focus_router, "tasks_col") as t_col,
            patch.object(focus_router, "group_tasks_col") as gt_col,
            patch.object(focus_router, "groups_col") as g_col,
            patch.object(focus_router, "subjects_col") as s_col,
        ):
            # Task found in personal tasks_col, unknown status normalizes to COMPLETED
            t_col.find_one.return_value = {"subjectId": "s1", "subjectName": "Algorithms"}
            resp1 = client.post(
                "/api/focus/sessions",
                json={
                    "targetType": "task",
                    "targetId": "t1",
                    "targetTitle": "Solve DP",
                    "plannedMinutes": 25,
                    "actualSeconds": 1200,
                    "status": "weird_status",
                },
            )
            assert resp1.status_code == 201
            assert resp1.json()["session"]["subjectName"] == "Algorithms"
            assert resp1.json()["session"]["status"] == "COMPLETED"

            # Task not in tasks_col -> falls back to group_tasks_col -> groups_col -> subjects_col
            t_col.find_one.return_value = None
            gt_col.find_one.return_value = {"groupTaskId": "gt1", "groupId": "g1"}
            g_col.find_one.return_value = {"groupId": "g1", "subjectId": "s2", "subjectName": None}
            s_col.find_one.return_value = {"name": "Databases"}
            resp2 = client.post(
                "/api/focus/sessions",
                json={
                    "targetType": "task",
                    "targetId": "gt1",
                    "targetTitle": "ER Diagram",
                    "plannedMinutes": 30,
                    "actualSeconds": 1800,
                    "status": "STOPPED_EARLY",
                },
            )
            assert resp2.status_code == 201
            assert resp2.json()["session"]["subjectId"] == "s2"
            assert resp2.json()["session"]["subjectName"] == "Databases"
            assert resp2.json()["session"]["status"] == "STOPPED_EARLY"

    def test_list_focus_sessions_aggregation_and_backfill(self, client):
        from unittest.mock import MagicMock

        docs = [
            {
                "sessionId": "f1",
                "targetType": "task",
                "targetId": "t1",
                "targetTitle": "HW 1",
                "subjectId": None,
                "subjectName": None,
                "actualSeconds": 600,
            },
            {
                "sessionId": "f2",
                "targetType": "subject",
                "targetId": "s1",
                "targetTitle": "Math",
                "subjectId": None,
                "subjectName": None,
                "actualSeconds": 1200,
            },
            {
                "sessionId": "f3",
                "targetType": "general",
                "targetId": None,
                "targetTitle": "Reading",
                "subjectId": None,
                "subjectName": None,
                "actualSeconds": 300,
            },
            {
                "sessionId": "f4",
                "targetType": "general",
                "targetId": None,
                "targetTitle": "Notes",
                "subjectId": None,
                "subjectName": "History",
                "actualSeconds": 900,
            },
        ]
        cursor = MagicMock()
        cursor.sort.return_value = docs
        with (
            patch.object(focus_router, "focus_sessions_col") as f_col,
            patch.object(focus_router, "subjects_col") as s_col,
            patch.object(focus_router, "tasks_col") as t_col,
        ):
            f_col.find.return_value = cursor
            s_col.find.return_value = [{"subjectId": "s1", "name": "Math"}]
            t_col.find_one.return_value = {"subjectId": "s1"}
            resp = client.get("/api/focus/sessions?limit=10")
        assert resp.status_code == 200
        body = resp.json()
        assert body["totalSessions"] == 4
        assert body["totalSeconds"] == 3000
        assert body["totalMinutes"] == 50
        assert body["bySubject"][0]["subjectName"] == "Math"
        assert body["bySubject"][0]["totalSeconds"] == 1800
        assert body["bySubject"][0]["sessionCount"] == 2
        assert body["bySubject"][1]["subjectName"] == "History"


class TestGroupsRouterExtended:
    def test_validate_iso_date_invalid_400(self):
        import pytest
        from fastapi import HTTPException

        with pytest.raises(HTTPException) as exc:
            groups_router.validate_iso_date("bad-date")
        assert exc.value.status_code == 400

    def test_generate_invite_code_retries_on_collision(self):
        with patch.object(groups_router, "groups_col") as g_col:
            g_col.find_one.side_effect = [{"inviteCode": "DUP123"}, None]
            code = groups_router.generate_invite_code(6)
        assert len(code) == 6
        assert g_col.find_one.call_count == 2

    def test_search_classmates_with_and_without_query(self, client):
        from unittest.mock import MagicMock

        cursor = MagicMock()
        cursor.limit.return_value = [{"userId": "u2", "fullName": "Minh", "username": "minh", "email": "m@x.com"}]
        with patch.object(groups_router, "users_col") as u_col:
            u_col.find.return_value = cursor
            assert len(client.get("/api/groups/users/search").json()["users"]) == 1
            assert len(client.get("/api/groups/users/search?q=minh").json()["users"]) == 1

    def test_create_group_validation_and_success(self, client):
        assert client.post("/api/groups", json={"name": "   "}).status_code == 400

        with patch.object(groups_router, "subjects_col") as s_col:
            s_col.find_one.return_value = None
            assert client.post("/api/groups", json={"name": "Team", "subjectId": "missing"}).status_code == 404

        with (
            patch.object(groups_router, "subjects_col") as s_col,
            patch.object(groups_router, "groups_col") as g_col,
            patch.object(groups_router, "group_members_col") as m_col,
            patch.object(groups_router, "users_col") as u_col,
            patch.object(groups_router, "group_tasks_col") as gt_col,
        ):
            s_col.find_one.return_value = {"subjectId": "s1", "name": "DSA", "colorHex": "#112233"}
            g_col.find_one.return_value = None
            u_col.find.side_effect = [
                [{"userId": "u2"}],
                [{"userId": "user-123", "fullName": "Duong", "username": "duong", "email": "d@x.com"}],
            ]
            m_col.find.return_value = [
                {"userId": "user-123", "role": "LEADER", "joinedAt": "2026-12-19T00:00:00+00:00"}
            ]
            gt_col.count_documents.return_value = 0
            resp = client.post(
                "/api/groups",
                json={"name": "DSA Crew", "subjectId": "s1", "memberIds": ["u2", "user-123", "u2"]},
            )
        assert resp.status_code == 201
        assert resp.json()["group"]["name"] == "DSA Crew"
        assert m_col.insert_one.call_count == 2

    def test_list_join_and_get_group_detail(self, client):
        from unittest.mock import MagicMock

        group_doc = {
            "groupId": "g1",
            "name": "Team A",
            "inviteCode": "ABC123",
            "leaderId": "u-lead",
            "createdAt": "2026-12-19T00:00:00+00:00",
        }
        cursor = MagicMock()
        cursor.sort.return_value = [group_doc]
        with (
            patch.object(groups_router, "groups_col") as g_col,
            patch.object(groups_router, "group_members_col") as m_col,
            patch.object(groups_router, "users_col") as u_col,
            patch.object(groups_router, "group_tasks_col") as gt_col,
        ):
            m_col.find.return_value = [{"groupId": "g1", "userId": "user-123", "role": "MEMBER", "joinedAt": "2026"}]
            g_col.find.return_value = cursor
            u_col.find.return_value = []
            gt_col.count_documents.return_value = 0
            assert len(client.get("/api/groups").json()["groups"]) == 1

            # Join success
            g_col.find_one.return_value = group_doc
            m_col.find_one.return_value = None
            resp_join = client.post("/api/groups/join", json={"inviteCode": "abc123"})
            assert resp_join.status_code == 200
            assert resp_join.json()["group"]["role"] == "MEMBER"

            # Detail errors and success
            m_col.find_one.return_value = None
            assert client.get("/api/groups/g1").status_code == 404
            m_col.find_one.return_value = {"role": "MEMBER"}
            g_col.find_one.return_value = None
            assert client.get("/api/groups/g1").status_code == 404
            g_col.find_one.return_value = group_doc
            assert client.get("/api/groups/g1").status_code == 200

    def test_group_tasks_crud(self, client):
        from types import SimpleNamespace
        from unittest.mock import MagicMock

        cursor = MagicMock()
        cursor.sort.return_value = [
            {
                "groupTaskId": "gt1",
                "groupId": "g1",
                "title": "Slides",
                "dueDate": "2026-12-20",
                "createdBy": "user-123",
                "assignedTo": ["u2"],
                "isCompleted": False,
            }
        ]
        with (
            patch.object(groups_router, "group_members_col") as m_col,
            patch.object(groups_router, "group_tasks_col") as gt_col,
            patch.object(groups_router, "users_col") as u_col,
        ):
            # Not a member -> 404 across endpoints
            m_col.find_one.return_value = None
            assert client.post("/api/groups/g1/tasks", json={"title": "A"}).status_code == 404
            assert client.get("/api/groups/g1/tasks").status_code == 404
            assert client.patch("/api/groups/g1/tasks/gt1/toggle").status_code == 404
            assert client.delete("/api/groups/g1/tasks/gt1").status_code == 404

            # Member validations & CRUD
            m_col.find_one.return_value = {"groupId": "g1", "userId": "user-123", "role": "LEADER"}
            m_col.find.return_value = [{"userId": "u2"}]
            u_col.find.return_value = [{"userId": "u2", "fullName": "Lan", "username": "lan"}]

            assert client.post("/api/groups/g1/tasks", json={"title": "   "}).status_code == 400
            resp_create = client.post(
                "/api/groups/g1/tasks",
                json={"title": "Slides", "priority": "high", "assignedTo": ["u2", "stranger"]},
            )
            assert resp_create.status_code == 201
            assert resp_create.json()["task"]["assignedTo"] == ["u2"]

            gt_col.find.return_value = cursor
            assert len(client.get("/api/groups/g1/tasks").json()["tasks"]) == 1

            gt_col.find_one.return_value = None
            assert client.patch("/api/groups/g1/tasks/missing/toggle").status_code == 404
            gt_col.find_one.return_value = {
                "groupTaskId": "gt1",
                "groupId": "g1",
                "title": "Slides",
                "dueDate": "2026-12-20",
                "createdBy": "user-123",
                "isCompleted": False,
            }
            assert client.patch("/api/groups/g1/tasks/gt1/toggle").json()["task"]["isCompleted"] is True

            gt_col.delete_one.return_value = SimpleNamespace(deleted_count=0)
            assert client.delete("/api/groups/g1/tasks/missing").status_code == 404
            gt_col.delete_one.return_value = SimpleNamespace(deleted_count=1)
            assert client.delete("/api/groups/g1/tasks/gt1").status_code == 200