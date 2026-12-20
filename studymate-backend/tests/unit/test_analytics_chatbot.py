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


