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


