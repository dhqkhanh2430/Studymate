from types import SimpleNamespace
from unittest.mock import MagicMock, patch

import pytest
from fastapi import HTTPException

from routers import classes as classes_router


def _make_cursor(docs):
    cursor = MagicMock()
    cursor.sort.return_value = docs
    cursor.__iter__.return_value = iter(docs)
    return cursor


class TestClassesHelpers:
    def test_validate_days_of_week_normal_and_dedup(self):
        assert classes_router.validate_days_of_week([4, 0, 2, 0]) == [0, 2, 4]

    def test_validate_days_of_week_empty_400(self):
        with pytest.raises(HTTPException) as exc:
            classes_router.validate_days_of_week([])
        assert exc.value.status_code == 400

    def test_validate_days_of_week_out_of_range_400(self):
        for bad_days in ([-1], [7], [0, 8]):
            with pytest.raises(HTTPException) as exc:
                classes_router.validate_days_of_week(bad_days)
            assert exc.value.status_code == 400

    def test_serialize_class_without_subject_map(self):
        doc = {
            "classId": "c1",
            "subjectId": "s1",
            "className": "Biology lecture",
            "time": "10:00",
        }
        res = classes_router.serialize_class(doc, None)
        assert res["subjectName"] is None
        assert res["colorHex"] == "#4F46E5"
        assert res["daysOfWeek"] == []
        assert res["repeatWeekly"] is True


class TestClassesEndpoints:
    def test_create_class_success(self, client):
        with (
            patch.object(classes_router, "subjects_col") as s_col,
            patch.object(classes_router, "classes_col") as c_col,
        ):
            s_col.find_one.return_value = {"subjectId": "s1", "name": "Biology", "colorHex": "#11AA22"}
            resp = client.post(
                "/api/classes",
                json={
                    "subjectId": "s1",
                    "className": "  Biology Lecture  ",
                    "time": "  10:00  ",
                    "daysOfWeek": [2, 0, 2],
                    "repeatWeekly": True,
                },
            )
        assert resp.status_code == 201
        cls_data = resp.json()["class"]
        assert cls_data["className"] == "Biology Lecture"
        assert cls_data["time"] == "10:00"
        assert cls_data["daysOfWeek"] == [0, 2]
        assert cls_data["subjectName"] == "Biology"
        assert cls_data["colorHex"] == "#11AA22"
        c_col.insert_one.assert_called_once()

    def test_create_class_validation_errors(self, client):
        assert client.post(
            "/api/classes",
            json={"subjectId": "s1", "className": "   ", "time": "10:00", "daysOfWeek": [0]},
        ).status_code == 400
        assert client.post(
            "/api/classes",
            json={"subjectId": "s1", "className": "Bio", "time": "   ", "daysOfWeek": [0]},
        ).status_code == 400
        assert client.post(
            "/api/classes",
            json={"subjectId": "s1", "className": "Bio", "time": "10:00", "daysOfWeek": []},
        ).status_code == 400

    def test_create_class_subject_not_found_404(self, client):
        with patch.object(classes_router, "subjects_col") as s_col:
            s_col.find_one.return_value = None
            resp = client.post(
                "/api/classes",
                json={"subjectId": "missing", "className": "Bio", "time": "10:00", "daysOfWeek": [0]},
            )
        assert resp.status_code == 404

    def test_list_classes_all_and_filtered(self, client):
        docs = [
            {"classId": "c1", "subjectId": "s1", "className": "Bio", "time": "08:00", "daysOfWeek": [0]},
        ]
        with (
            patch.object(classes_router, "classes_col") as c_col,
            patch.object(classes_router, "subjects_col") as s_col,
        ):
            c_col.find.return_value = _make_cursor(docs)
            s_col.find.return_value = [{"subjectId": "s1", "name": "Biology", "colorHex": "#11AA22"}]
            resp_all = client.get("/api/classes")
            resp_filtered = client.get("/api/classes?subjectId=s1")
        assert resp_all.status_code == 200
        assert len(resp_all.json()["classes"]) == 1
        assert resp_filtered.status_code == 200
        assert c_col.find.call_args[0][0] == {"userId": "user-123", "subjectId": "s1"}

    def test_update_class_not_found_404(self, client):
        with patch.object(classes_router, "classes_col") as c_col:
            c_col.find_one.return_value = None
            resp = client.patch("/api/classes/missing", json={"className": "Updated"})
        assert resp.status_code == 404

    def test_update_class_validation_errors(self, client):
        existing = {"classId": "c1", "subjectId": "s1", "className": "Bio", "time": "10:00", "daysOfWeek": [0]}
        with (
            patch.object(classes_router, "classes_col") as c_col,
            patch.object(classes_router, "subjects_col") as s_col,
        ):
            c_col.find_one.return_value = existing
            s_col.find_one.return_value = None
            assert client.patch("/api/classes/c1", json={"subjectId": "s-bad"}).status_code == 404
            assert client.patch("/api/classes/c1", json={"className": "   "}).status_code == 400
            assert client.patch("/api/classes/c1", json={"time": "   "}).status_code == 400
            assert client.patch("/api/classes/c1", json={"daysOfWeek": [9]}).status_code == 400

    def test_update_class_all_fields(self, client):
        existing = {
            "classId": "c1",
            "subjectId": "s1",
            "className": "Bio",
            "time": "10:00",
            "daysOfWeek": [0],
            "repeatWeekly": True,
        }
        with (
            patch.object(classes_router, "classes_col") as c_col,
            patch.object(classes_router, "subjects_col") as s_col,
        ):
            c_col.find_one.return_value = existing
            s_col.find_one.return_value = {"subjectId": "s2", "name": "Chem", "colorHex": "#0022FF"}
            s_col.find.return_value = [{"subjectId": "s2", "name": "Chem", "colorHex": "#0022FF"}]
            resp = client.patch(
                "/api/classes/c1",
                json={
                    "subjectId": "s2",
                    "className": "  Chem Lab  ",
                    "time": "  14:30  ",
                    "daysOfWeek": [3, 1],
                    "repeatWeekly": False,
                },
            )
        assert resp.status_code == 200
        cls_data = resp.json()["class"]
        assert cls_data["className"] == "Chem Lab"
        assert cls_data["time"] == "14:30"
        assert cls_data["daysOfWeek"] == [1, 3]
        assert cls_data["repeatWeekly"] is False
        c_col.update_one.assert_called_once()

    def test_update_class_empty_payload_no_db_write(self, client):
        existing = {"classId": "c1", "subjectId": "s1", "className": "Bio", "time": "10:00", "daysOfWeek": [0]}
        with (
            patch.object(classes_router, "classes_col") as c_col,
            patch.object(classes_router, "subjects_col") as s_col,
        ):
            c_col.find_one.return_value = existing
            s_col.find.return_value = []
            resp = client.patch("/api/classes/c1", json={})
        assert resp.status_code == 200
        c_col.update_one.assert_not_called()

    def test_delete_class_success_and_404(self, client):
        with patch.object(classes_router, "classes_col") as c_col:
            c_col.delete_one.return_value = SimpleNamespace(deleted_count=0)
            assert client.delete("/api/classes/missing").status_code == 404

            c_col.delete_one.return_value = SimpleNamespace(deleted_count=1)
            resp = client.delete("/api/classes/c1")
            assert resp.status_code == 200
            assert resp.json()["message"] == "Class deleted"
