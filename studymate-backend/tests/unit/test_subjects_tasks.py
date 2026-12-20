from types import SimpleNamespace
from unittest.mock import MagicMock, patch

import pytest
from fastapi import HTTPException

from routers import subjects as subjects_router
from routers import tasks as tasks_router


def _make_cursor(docs):
    cursor = MagicMock()
    cursor.sort.return_value = docs
    cursor.__iter__.return_value = iter(docs)
    return cursor


class TestSubjectsRouter:
    def test_serialize_subject_counts(self):
        with patch.object(subjects_router, "tasks_col") as t_col:
            t_col.count_documents.side_effect = [5, 2]
            doc = {"subjectId": "s1", "name": "Math", "description": "Algebra"}
            res = subjects_router.serialize_subject(doc, "user-123")
        assert res["subjectId"] == "s1"
        assert res["colorHex"] == "#4F46E5"
        assert res["totalCount"] == 5
        assert res["pendingCount"] == 2

    def test_create_subject_success(self, client):
        with (
            patch.object(subjects_router, "subjects_col") as s_col,
            patch.object(subjects_router, "tasks_col") as t_col,
        ):
            s_col.find_one.return_value = None
            t_col.count_documents.return_value = 0
            resp = client.post(
                "/api/subjects",
                json={"name": "  C++ Programming  ", "colorHex": "#aabbcc", "description": "  Core  "},
            )
        assert resp.status_code == 201
        subj = resp.json()["subject"]
        assert subj["name"] == "C++ Programming"
        assert subj["colorHex"] == "#AABBCC"
        assert subj["description"] == "Core"
        s_col.insert_one.assert_called_once()

    def test_create_subject_without_description(self, client):
        with (
            patch.object(subjects_router, "subjects_col") as s_col,
            patch.object(subjects_router, "tasks_col") as t_col,
        ):
            s_col.find_one.return_value = None
            t_col.count_documents.return_value = 0
            resp = client.post("/api/subjects", json={"name": "Physics"})
        assert resp.status_code == 201
        assert resp.json()["subject"]["description"] is None

    def test_create_subject_blank_name_400(self, client):
        resp = client.post("/api/subjects", json={"name": "   "})
        assert resp.status_code == 400

    def test_create_subject_duplicate_409(self, client):
        with patch.object(subjects_router, "subjects_col") as s_col:
            s_col.find_one.return_value = {"subjectId": "s-existing"}
            resp = client.post("/api/subjects", json={"name": "C++"})
        assert resp.status_code == 409

    def test_create_subject_invalid_color_422(self, client):
        resp = client.post("/api/subjects", json={"name": "Math", "colorHex": "red"})
        assert resp.status_code == 422

    def test_list_subjects(self, client):
        docs = [
            {"subjectId": "s1", "name": "Math", "colorHex": "#111111", "description": None},
            {"subjectId": "s2", "name": "Bio", "colorHex": "#222222", "description": "Cells"},
        ]
        with (
            patch.object(subjects_router, "subjects_col") as s_col,
            patch.object(subjects_router, "tasks_col") as t_col,
        ):
            s_col.find.return_value = _make_cursor(docs)
            t_col.count_documents.return_value = 0
            resp = client.get("/api/subjects")
        assert resp.status_code == 200
        assert len(resp.json()["subjects"]) == 2

    def test_update_subject_not_found_404(self, client):
        with patch.object(subjects_router, "subjects_col") as s_col:
            s_col.find_one.return_value = None
            resp = client.patch("/api/subjects/missing", json={"name": "New"})
        assert resp.status_code == 404

    def test_update_subject_blank_name_400(self, client):
        with patch.object(subjects_router, "subjects_col") as s_col:
            s_col.find_one.return_value = {"subjectId": "s1", "name": "Old"}
            resp = client.patch("/api/subjects/s1", json={"name": "   "})
        assert resp.status_code == 400

    def test_update_subject_duplicate_name_409(self, client):
        with patch.object(subjects_router, "subjects_col") as s_col:
            s_col.find_one.side_effect = [
                {"subjectId": "s1", "name": "Old"},
                {"subjectId": "s2", "name": "Taken"},
            ]
            resp = client.patch("/api/subjects/s1", json={"name": "Taken"})
        assert resp.status_code == 409

    def test_update_subject_all_fields(self, client):
        with (
            patch.object(subjects_router, "subjects_col") as s_col,
            patch.object(subjects_router, "tasks_col") as t_col,
        ):
            s_col.find_one.side_effect = [
                {"subjectId": "s1", "name": "Old", "colorHex": "#000000", "description": "Old desc"},
                None,
            ]
            t_col.count_documents.return_value = 0
            resp = client.patch(
                "/api/subjects/s1",
                json={"name": "  Updated  ", "colorHex": "#ff00aa", "description": "   "},
            )
        assert resp.status_code == 200
        subj = resp.json()["subject"]
        assert subj["name"] == "Updated"
        assert subj["colorHex"] == "#FF00AA"
        assert subj["description"] is None
        s_col.update_one.assert_called_once()

    def test_update_subject_empty_payload_no_db_write(self, client):
        with (
            patch.object(subjects_router, "subjects_col") as s_col,
            patch.object(subjects_router, "tasks_col") as t_col,
        ):
            s_col.find_one.return_value = {"subjectId": "s1", "name": "Keep", "colorHex": "#123456"}
            t_col.count_documents.return_value = 0
            resp = client.patch("/api/subjects/s1", json={})
        assert resp.status_code == 200
        s_col.update_one.assert_not_called()

    def test_delete_subject_not_found_404(self, client):
        with patch.object(subjects_router, "subjects_col") as s_col:
            s_col.delete_one.return_value = SimpleNamespace(deleted_count=0)
            resp = client.delete("/api/subjects/missing")
        assert resp.status_code == 404

    def test_delete_subject_cascades_tasks_and_classes(self, client):
        with (
            patch.object(subjects_router, "subjects_col") as s_col,
            patch.object(subjects_router, "tasks_col") as t_col,
            patch.object(subjects_router, "classes_col") as c_col,
        ):
            s_col.delete_one.return_value = SimpleNamespace(deleted_count=1)
            t_col.delete_many.return_value = SimpleNamespace(deleted_count=3)
            c_col.delete_many.return_value = SimpleNamespace(deleted_count=2)
            resp = client.delete("/api/subjects/s1")
        assert resp.status_code == 200
        assert resp.json()["deletedTasksCount"] == 3
        assert resp.json()["deletedClassesCount"] == 2


class TestTasksHelpers:
    def test_validate_iso_date_valid_and_invalid(self):
        assert tasks_router.validate_iso_date("2026-12-10").isoformat() == "2026-12-10"
        with pytest.raises(HTTPException) as exc:
            tasks_router.validate_iso_date("10-12-2026")
        assert exc.value.status_code == 400

    def test_resolve_due_at_variants(self):
        assert tasks_router.resolve_due_at("2026-12-10", None) == "2026-12-10T23:59:00+00:00"
        assert tasks_router.resolve_due_at("2026-12-10", "2026-12-10T10:00:00Z") == "2026-12-10T10:00:00+00:00"
        assert tasks_router.resolve_due_at("2026-12-10", "2026-12-10T17:00:00+07:00") == "2026-12-10T10:00:00+00:00"
        assert tasks_router.resolve_due_at("2026-12-10", "2026-12-10T12:00:00") == "2026-12-10T12:00:00+00:00"
        with pytest.raises(HTTPException) as exc:
            tasks_router.resolve_due_at("2026-12-10", "not-a-timestamp")
        assert exc.value.status_code == 400

    def test_serialize_task_without_subject_map(self):
        doc = {"taskId": "t1", "subjectId": "s1", "title": "Read", "dueDate": "2026-12-10"}
        res = tasks_router.serialize_task(doc, None)
        assert res["subjectName"] is None
        assert res["colorHex"] == "#4F46E5"


class TestTasksEndpoints:
    def test_create_task_success_with_note_and_due_at(self, client):
        with (
            patch.object(tasks_router, "subjects_col") as s_col,
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "sync_task_reminders") as mock_sync,
        ):
            s_col.find_one.return_value = {"subjectId": "s1", "name": "SE", "colorHex": "#123456"}
            resp = client.post(
                "/api/tasks",
                json={
                    "subjectId": "s1",
                    "title": "  PA5 Demo  ",
                    "dueDate": "2026-12-20",
                    "dueAt": "2026-12-20T17:00:00+07:00",
                    "note": "  Upload APK  ",
                    "priority": "high",
                },
            )
        assert resp.status_code == 201
        task = resp.json()["task"]
        assert task["title"] == "PA5 Demo"
        assert task["dueAt"] == "2026-12-20T10:00:00+00:00"
        assert task["note"] == "Upload APK"
        assert task["subjectName"] == "SE"
        t_col.insert_one.assert_called_once()
        mock_sync.assert_called_once()

    def test_create_task_blank_title_400(self, client):
        resp = client.post(
            "/api/tasks",
            json={"subjectId": "s1", "title": "   ", "dueDate": "2026-12-20"},
        )
        assert resp.status_code == 400

    def test_create_task_subject_not_found_404(self, client):
        with patch.object(tasks_router, "subjects_col") as s_col:
            s_col.find_one.return_value = None
            resp = client.post(
                "/api/tasks",
                json={"subjectId": "s-missing", "title": "Lab", "dueDate": "2026-12-20"},
            )
        assert resp.status_code == 404

    def test_list_tasks_all_and_filtered(self, client):
        sample = [
            {"taskId": "t1", "subjectId": "s1", "title": "Lab 1", "dueDate": "2026-12-20"},
        ]
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
        ):
            t_col.find.return_value = _make_cursor(sample)
            s_col.find.return_value = [{"subjectId": "s1", "name": "SE", "colorHex": "#112233"}]
            resp_all = client.get("/api/tasks")
            resp_filtered = client.get("/api/tasks?subjectId=s1")
        assert resp_all.status_code == 200
        assert len(resp_all.json()["tasks"]) == 1
        assert resp_filtered.status_code == 200
        assert t_col.find.call_args[0][0] == {"userId": "user-123", "subjectId": "s1"}

    def test_get_upcoming_tasks_all_buckets(self, client):
        docs = [
            {"taskId": "t-over", "subjectId": "s1", "title": "Overdue", "dueDate": "2026-12-09"},
            {"taskId": "t-w1", "subjectId": "s1", "title": "Week 1", "dueDate": "2026-12-17"},
            {"taskId": "t-w2", "subjectId": "s1", "title": "Week 2", "dueDate": "2026-12-24"},
            {"taskId": "t-later", "subjectId": "s1", "title": "Later", "dueDate": "2026-12-30"},
        ]
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
        ):
            t_col.find.return_value = _make_cursor(docs)
            s_col.find.return_value = [{"subjectId": "s1", "name": "SE", "colorHex": "#4F46E5"}]
            resp = client.get("/api/tasks/upcoming?localDate=2026-12-10")
        assert resp.status_code == 200
        counts = resp.json()["counts"]
        assert counts == {"overdue": 1, "within1Week": 1, "within2Weeks": 1, "moreThan2Weeks": 1}
        assert resp.json()["overdue"][0]["daysRemaining"] == -1

    def test_update_task_not_found_404(self, client):
        with patch.object(tasks_router, "tasks_col") as t_col:
            t_col.find_one.return_value = None
            resp = client.patch("/api/tasks/missing", json={"title": "Updated"})
        assert resp.status_code == 404

    def test_update_task_validation_errors(self, client):
        existing = {
            "taskId": "t1",
            "subjectId": "s1",
            "title": "Old",
            "dueDate": "2026-12-20",
            "dueAt": "2026-12-20T23:59:00+00:00",
        }
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
        ):
            t_col.find_one.return_value = existing
            s_col.find_one.return_value = None
            assert client.patch("/api/tasks/t1", json={"subjectId": "s-bad"}).status_code == 404
            assert client.patch("/api/tasks/t1", json={"title": "   "}).status_code == 400

    def test_update_task_full_and_complete_cancels_reminders(self, client):
        existing = {
            "taskId": "t1",
            "subjectId": "s1",
            "title": "Old",
            "dueDate": "2026-12-20",
            "dueAt": "2026-12-20T23:59:00+00:00",
            "isCompleted": False,
        }
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
            patch.object(tasks_router, "cancel_task_reminders") as mock_cancel,
        ):
            t_col.find_one.return_value = existing
            s_col.find_one.return_value = {"subjectId": "s2", "name": "OS", "colorHex": "#00FF00"}
            s_col.find.return_value = [{"subjectId": "s2", "name": "OS", "colorHex": "#00FF00"}]
            resp = client.patch(
                "/api/tasks/t1",
                json={
                    "subjectId": "s2",
                    "title": "  New Title  ",
                    "dueDate": "2026-12-25",
                    "note": "   ",
                    "priority": "low",
                    "isCompleted": True,
                },
            )
        assert resp.status_code == 200
        assert resp.json()["task"]["title"] == "New Title"
        assert resp.json()["task"]["note"] is None
        assert resp.json()["task"]["isCompleted"] is True
        mock_cancel.assert_called_once_with("t1", "user-123")

    def test_update_task_due_at_syncs_reminders(self, client):
        existing = {
            "taskId": "t1",
            "subjectId": "s1",
            "title": "Exam",
            "dueDate": "2026-12-20",
            "dueAt": "2026-12-20T23:59:00+00:00",
            "isCompleted": False,
        }
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
            patch.object(tasks_router, "sync_task_reminders") as mock_sync,
        ):
            t_col.find_one.return_value = existing
            s_col.find.return_value = []
            resp = client.patch(
                "/api/tasks/t1",
                json={"dueAt": "2026-12-20T15:00:00Z"},
            )
        assert resp.status_code == 200
        mock_sync.assert_called_once()

    def test_update_task_note_only_no_reminder_change_and_empty_update(self, client):
        existing = {
            "taskId": "t1",
            "subjectId": "s1",
            "title": "Exam",
            "dueDate": "2026-12-20",
            "dueAt": "2026-12-20T23:59:00+00:00",
            "isCompleted": False,
        }
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
            patch.object(tasks_router, "sync_task_reminders") as mock_sync,
            patch.object(tasks_router, "cancel_task_reminders") as mock_cancel,
        ):
            t_col.find_one.return_value = existing
            s_col.find.return_value = []
            assert client.patch("/api/tasks/t1", json={"note": "Updated note"}).status_code == 200
            assert client.patch("/api/tasks/t1", json={}).status_code == 200
        mock_sync.assert_not_called()
        mock_cancel.assert_not_called()

    def test_toggle_task_completion_both_directions_and_404(self, client):
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "subjects_col") as s_col,
            patch.object(tasks_router, "cancel_task_reminders") as mock_cancel,
            patch.object(tasks_router, "sync_task_reminders") as mock_sync,
        ):
            s_col.find.return_value = []
            t_col.find_one.return_value = None
            assert client.patch("/api/tasks/missing/toggle").status_code == 404

            t_col.find_one.return_value = {
                "taskId": "t1",
                "subjectId": "s1",
                "title": "Task",
                "dueDate": "2026-12-20",
                "dueAt": "2026-12-20T23:59:00+00:00",
                "isCompleted": False,
            }
            resp1 = client.patch("/api/tasks/t1/toggle")
            assert resp1.status_code == 200
            assert resp1.json()["task"]["isCompleted"] is True
            mock_cancel.assert_called_once_with("t1", "user-123")

            t_col.find_one.return_value = {
                "taskId": "t1",
                "subjectId": "s1",
                "title": "Task",
                "dueDate": "2026-12-20",
                "dueAt": "2026-12-20T23:59:00+00:00",
                "isCompleted": True,
            }
            resp2 = client.patch("/api/tasks/t1/toggle")
            assert resp2.status_code == 200
            assert resp2.json()["task"]["isCompleted"] is False
            mock_sync.assert_called_once()

    def test_delete_task_success_and_404(self, client):
        with (
            patch.object(tasks_router, "tasks_col") as t_col,
            patch.object(tasks_router, "cancel_task_reminders") as mock_cancel,
        ):
            t_col.delete_one.return_value = SimpleNamespace(deleted_count=0)
            assert client.delete("/api/tasks/missing").status_code == 404

            t_col.delete_one.return_value = SimpleNamespace(deleted_count=1)
            resp = client.delete("/api/tasks/t1")
            assert resp.status_code == 200
            mock_cancel.assert_called_once_with("t1", "user-123")
