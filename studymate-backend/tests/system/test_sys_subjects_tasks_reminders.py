"""End-to-end API system tests for UC03 (Subjects), UC04 (Individual Tasks), and UC07 (Reminders & Notifications)."""
from datetime import datetime, timedelta, timezone

from tests.system.conftest import auth_headers, register_user


class TestUC03Subjects:
    def test_uc03_01_create_subject_with_and_without_description(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]

        r1 = sys_client.post(
            "/api/subjects",
            json={"name": "Calculus I", "colorHex": "#ff5733", "description": "  Limits & derivatives  "},
            headers=auth_headers(token),
        )
        assert r1.status_code == 201
        s1 = r1.json()["subject"]
        assert s1["name"] == "Calculus I"
        assert s1["colorHex"] == "#FF5733"
        assert s1["description"] == "Limits & derivatives"
        assert s1["pendingCount"] == 0
        assert s1["totalCount"] == 0

        r2 = sys_client.post(
            "/api/subjects",
            json={"name": "Physics"},
            headers=auth_headers(token),
        )
        assert r2.status_code == 201
        assert r2.json()["subject"]["description"] is None
        assert r2.json()["subject"]["colorHex"] == "#4F46E5"

    def test_uc03_02_duplicate_subject_regex_safe_returns_409(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        assert sys_client.post("/api/subjects", json={"name": "C++"}, headers=auth_headers(token)).status_code == 201
        dup = sys_client.post("/api/subjects", json={"name": "c++"}, headers=auth_headers(token))
        assert dup.status_code == 409

    def test_uc03_03_blank_name_and_invalid_color_rejected(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        assert sys_client.post("/api/subjects", json={"name": "   "}, headers=auth_headers(token)).status_code == 400
        assert (
            sys_client.post("/api/subjects", json={"name": "Art", "colorHex": "red"}, headers=auth_headers(token)).status_code
            == 422
        )

    def test_uc03_04_list_subjects_shows_live_task_counts_and_isolates_users(self, sys_client, today_str):
        t1 = register_user(sys_client, email="u1@edu.vn", username="u1_sub", local_date=today_str)["session"]["token"]
        t2 = register_user(sys_client, email="u2@edu.vn", username="u2_sub", local_date=today_str)["session"]["token"]

        sub_id = sys_client.post("/api/subjects", json={"name": "Databases"}, headers=auth_headers(t1)).json()["subject"]["subjectId"]
        due = (datetime.now(timezone.utc).date() + timedelta(days=3)).isoformat()
        sys_client.post(
            "/api/tasks",
            json={"subjectId": sub_id, "title": "ER Diagram", "dueDate": due},
            headers=auth_headers(t1),
        )
        task2 = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub_id, "title": "SQL Lab", "dueDate": due},
            headers=auth_headers(t1),
        ).json()["task"]["taskId"]
        sys_client.patch(f"/api/tasks/{task2}/toggle", headers=auth_headers(t1))

        list_u1 = sys_client.get("/api/subjects", headers=auth_headers(t1)).json()["subjects"]
        assert len(list_u1) == 1
        assert list_u1[0]["totalCount"] == 2
        assert list_u1[0]["pendingCount"] == 1

        list_u2 = sys_client.get("/api/subjects", headers=auth_headers(t2)).json()["subjects"]
        assert list_u2 == []

    def test_uc03_05_update_and_cascade_delete_subject_removes_tasks_and_classes(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub_id = sys_client.post("/api/subjects", json={"name": "SE"}, headers=auth_headers(token)).json()["subject"]["subjectId"]

        upd = sys_client.patch(
            f"/api/subjects/{sub_id}",
            json={"name": "Software Engineering", "colorHex": "#10b981"},
            headers=auth_headers(token),
        )
        assert upd.status_code == 200
        assert upd.json()["subject"]["name"] == "Software Engineering"
        assert upd.json()["subject"]["colorHex"] == "#10B981"

        due = (datetime.now(timezone.utc).date() + timedelta(days=5)).isoformat()
        sys_client.post("/api/tasks", json={"subjectId": sub_id, "title": "PA5", "dueDate": due}, headers=auth_headers(token))
        sys_client.post(
            "/api/classes",
            json={"subjectId": sub_id, "className": "SE Lecture", "time": "08:00", "daysOfWeek": [0, 2]},
            headers=auth_headers(token),
        )

        deleted = sys_client.delete(f"/api/subjects/{sub_id}", headers=auth_headers(token))
        assert deleted.status_code == 200
        assert deleted.json()["deletedTasksCount"] == 1
        assert deleted.json()["deletedClassesCount"] == 1
        assert sys_client.get("/api/tasks", headers=auth_headers(token)).json()["tasks"] == []
        assert sys_client.get("/api/classes", headers=auth_headers(token)).json()["classes"] == []


class TestUC04Tasks:
    def _create_subject(self, sys_client, token: str, name: str = "Math") -> str:
        return sys_client.post("/api/subjects", json={"name": name}, headers=auth_headers(token)).json()["subject"]["subjectId"]

    def test_uc04_01_create_task_with_due_at_and_default_due_at(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub_id = self._create_subject(sys_client, token)
        due = (datetime.now(timezone.utc).date() + timedelta(days=4)).isoformat()

        r1 = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub_id, "title": "Quiz 1", "dueDate": due, "priority": "high", "note": "Ch 1-2"},
            headers=auth_headers(token),
        )
        assert r1.status_code == 201
        t1 = r1.json()["task"]
        assert t1["dueAt"] == f"{due}T23:59:00+00:00"
        assert t1["subjectName"] == "Math"
        assert t1["priority"] == "high"

        r2 = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub_id, "title": "Lab 1", "dueDate": due, "dueAt": f"{due}T17:00:00+07:00"},
            headers=auth_headers(token),
        )
        assert r2.status_code == 201
        assert r2.json()["task"]["dueAt"] == f"{due}T10:00:00+00:00"

    def test_uc04_02_validation_blank_title_bad_date_and_missing_subject(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub_id = self._create_subject(sys_client, token)

        assert (
            sys_client.post(
                "/api/tasks",
                json={"subjectId": sub_id, "title": "   ", "dueDate": today_str},
                headers=auth_headers(token),
            ).status_code
            == 400
        )
        assert (
            sys_client.post(
                "/api/tasks",
                json={"subjectId": sub_id, "title": "Valid", "dueDate": "2026/12/31"},
                headers=auth_headers(token),
            ).status_code
            == 400
        )
        assert (
            sys_client.post(
                "/api/tasks",
                json={"subjectId": "missing-sub", "title": "Valid", "dueDate": today_str},
                headers=auth_headers(token),
            ).status_code
            == 404
        )

    def test_uc04_03_list_tasks_filtered_by_subject_sorted_incomplete_first(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        s1 = self._create_subject(sys_client, token, "Sub A")
        s2 = self._create_subject(sys_client, token, "Sub B")
        d1 = (datetime.now(timezone.utc).date() + timedelta(days=1)).isoformat()
        d2 = (datetime.now(timezone.utc).date() + timedelta(days=5)).isoformat()

        t_done = sys_client.post("/api/tasks", json={"subjectId": s1, "title": "Done", "dueDate": d1}, headers=auth_headers(token)).json()["task"]["taskId"]
        sys_client.post("/api/tasks", json={"subjectId": s1, "title": "Pending", "dueDate": d2}, headers=auth_headers(token))
        sys_client.post("/api/tasks", json={"subjectId": s2, "title": "Other", "dueDate": d1}, headers=auth_headers(token))
        sys_client.patch(f"/api/tasks/{t_done}/toggle", headers=auth_headers(token))

        filtered = sys_client.get(f"/api/tasks?subjectId={s1}", headers=auth_headers(token)).json()["tasks"]
        assert [t["title"] for t in filtered] == ["Pending", "Done"]

    def test_uc04_04_upcoming_buckets_categorize_overdue_1w_2w_and_later(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub = self._create_subject(sys_client, token)
        base = datetime.now(timezone.utc).date()

        buckets_input = [
            ("Overdue Task", -2),
            ("Week Task", 3),
            ("Two Weeks Task", 10),
            ("Later Task", 25),
        ]
        for title, delta in buckets_input:
            sys_client.post(
                "/api/tasks",
                json={"subjectId": sub, "title": title, "dueDate": (base + timedelta(days=delta)).isoformat()},
                headers=auth_headers(token),
            )

        res = sys_client.get(f"/api/tasks/upcoming?localDate={today_str}", headers=auth_headers(token))
        assert res.status_code == 200
        data = res.json()
        assert data["counts"] == {"overdue": 1, "within1Week": 1, "within2Weeks": 1, "moreThan2Weeks": 1}
        assert data["overdue"][0]["title"] == "Overdue Task"
        assert data["within1Week"][0]["title"] == "Week Task"
        assert data["within2Weeks"][0]["title"] == "Two Weeks Task"
        assert data["moreThan2Weeks"][0]["title"] == "Later Task"

    def test_uc04_05_update_toggle_and_delete_task(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub = self._create_subject(sys_client, token)
        due = (datetime.now(timezone.utc).date() + timedelta(days=6)).isoformat()
        task_id = sys_client.post("/api/tasks", json={"subjectId": sub, "title": "Draft", "dueDate": due}, headers=auth_headers(token)).json()["task"]["taskId"]

        upd = sys_client.patch(
            f"/api/tasks/{task_id}",
            json={"title": "Final Report", "priority": "high", "isCompleted": True},
            headers=auth_headers(token),
        )
        assert upd.status_code == 200
        assert upd.json()["task"]["title"] == "Final Report"
        assert upd.json()["task"]["isCompleted"] is True
        assert upd.json()["task"]["completedAt"] is not None

        toggled = sys_client.patch(f"/api/tasks/{task_id}/toggle", headers=auth_headers(token))
        assert toggled.status_code == 200
        assert toggled.json()["task"]["isCompleted"] is False

        assert sys_client.delete(f"/api/tasks/{task_id}", headers=auth_headers(token)).status_code == 200
        assert sys_client.delete(f"/api/tasks/{task_id}", headers=auth_headers(token)).status_code == 404


class TestUC07RemindersAndNotifications:
    def test_uc07_01_register_fcm_token_and_test_push(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]

        before = sys_client.get("/api/reminders/test-push", headers=auth_headers(token))
        assert before.status_code == 200
        assert before.json()["status"] == "error"
        assert before.json()["registeredTokens"] == 0

        reg = sys_client.post(
            "/api/reminders/fcm-token",
            json={"token": "android-fcm-token-abc123", "deviceType": "android"},
            headers=auth_headers(token),
        )
        assert reg.status_code == 200

        after = sys_client.get("/api/reminders/test-push", headers=auth_headers(token))
        assert after.status_code == 200
        assert after.json()["status"] == "success"
        assert after.json()["pushesSentSuccessfully"] == 1

    def test_uc07_02_task_creation_auto_schedules_reminders_and_short_deadline_fallback(self, sys_client, reset_in_memory_db, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub = sys_client.post("/api/subjects", json={"name": "Networks"}, headers=auth_headers(token)).json()["subject"]["subjectId"]

        far_due_dt = datetime.now(timezone.utc) + timedelta(days=10)
        t_far = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub, "title": "Final Project", "dueDate": far_due_dt.date().isoformat(), "dueAt": far_due_dt.isoformat()},
            headers=auth_headers(token),
        ).json()["task"]["taskId"]
        far_reminders = list(reset_in_memory_db["reminders"].find({"taskId": t_far, "status": "PENDING"}))
        assert len(far_reminders) == 4  # default offsets: 7d, 3d, 1d, 1h

        soon_due_dt = datetime.now(timezone.utc) + timedelta(minutes=10)
        t_soon = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub, "title": "Quick Quiz", "dueDate": soon_due_dt.date().isoformat(), "dueAt": soon_due_dt.isoformat()},
            headers=auth_headers(token),
        ).json()["task"]["taskId"]
        soon_reminders = list(reset_in_memory_db["reminders"].find({"taskId": t_soon, "status": "PENDING"}))
        assert len(soon_reminders) == 1
        assert soon_reminders[0]["offsetLabel"] == "due time"

    def test_uc07_03_completing_or_deleting_task_cancels_pending_reminders(self, sys_client, reset_in_memory_db, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub = sys_client.post("/api/subjects", json={"name": "OS"}, headers=auth_headers(token)).json()["subject"]["subjectId"]
        due_dt = datetime.now(timezone.utc) + timedelta(days=5)

        t1 = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub, "title": "Lab 2", "dueDate": due_dt.date().isoformat(), "dueAt": due_dt.isoformat()},
            headers=auth_headers(token),
        ).json()["task"]["taskId"]
        assert reset_in_memory_db["reminders"].count_documents({"taskId": t1, "status": "PENDING"}) > 0

        sys_client.patch(f"/api/tasks/{t1}/toggle", headers=auth_headers(token))
        assert reset_in_memory_db["reminders"].count_documents({"taskId": t1, "status": "PENDING"}) == 0
        assert reset_in_memory_db["reminders"].count_documents({"taskId": t1, "status": "CANCELLED"}) > 0

        t2 = sys_client.post(
            "/api/tasks",
            json={"subjectId": sub, "title": "Lab 3", "dueDate": due_dt.date().isoformat(), "dueAt": due_dt.isoformat()},
            headers=auth_headers(token),
        ).json()["task"]["taskId"]
        sys_client.delete(f"/api/tasks/{t2}", headers=auth_headers(token))
        assert reset_in_memory_db["reminders"].count_documents({"taskId": t2, "status": "PENDING"}) == 0

    def test_uc07_04_cron_check_rejects_unauthorized_caller(self, sys_client):
        resp = sys_client.post("/api/reminders/cron/check", headers={"x-cron-secret": "wrong-secret"})
        assert resp.status_code == 401

        no_header = sys_client.post("/api/reminders/cron/check")
        assert no_header.status_code == 401

    def test_uc07_05_cron_check_processes_due_reminders_and_creates_notifications(self, sys_client, reset_in_memory_db, today_str):
        reg = register_user(sys_client, local_date=today_str)
        token = reg["session"]["token"]
        user_id = reg["user"]["userId"]

        sys_client.post(
            "/api/reminders/fcm-token",
            json={"token": "device-token-cron-12345"},
            headers=auth_headers(token),
        )
        past_iso = (datetime.now(timezone.utc) - timedelta(minutes=5)).isoformat()
        reset_in_memory_db["reminders"].insert_one({
            "reminderId": "rem-due-1",
            "taskId": "task-1",
            "userId": user_id,
            "taskTitle": "Essay Submission",
            "offsetMinutes": 60,
            "offsetLabel": "1 hour",
            "scheduledAt": past_iso,
            "status": "PENDING",
            "createdAt": past_iso,
        })

        cron = sys_client.post("/api/reminders/cron/check", headers={"x-cron-secret": "test-cron-secret"})
        assert cron.status_code == 200
        assert cron.json()["remindersProcessed"] == 1
        assert cron.json()["pushesSent"] == 1

        updated_rem = reset_in_memory_db["reminders"].find_one({"reminderId": "rem-due-1"})
        assert updated_rem["status"] == "SENT"
        notif = reset_in_memory_db["notifications"].find_one({"userId": user_id})
        assert notif is not None
        assert "Essay Submission" in notif["title"]
