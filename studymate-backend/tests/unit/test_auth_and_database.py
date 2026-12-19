from datetime import datetime, timedelta, timezone
from types import SimpleNamespace
from unittest.mock import patch

import pytest
from fastapi import HTTPException

import authentication_service as auth_svc
import database
import firebase_service


class TestAuthHelpers:
    def test_sanitize_user_removes_sensitive_fields(self):
        raw = {"_id": "abc", "userId": "u1", "passwordHash": "secret", "username": "phong"}
        clean = auth_svc.sanitize_user(raw)
        assert "_id" not in clean
        assert "passwordHash" not in clean
        assert clean["username"] == "phong"

    def test_validate_logical_date_normal_and_boundary(self):
        today = datetime.now(timezone.utc).date()
        auth_svc.validate_logical_date(today)
        auth_svc.validate_logical_date(today - timedelta(days=1))
        auth_svc.validate_logical_date(today + timedelta(days=1))

    def test_validate_logical_date_out_of_range_error(self):
        today = datetime.now(timezone.utc).date()
        with pytest.raises(HTTPException) as exc:
            auth_svc.validate_logical_date(today - timedelta(days=2))
        assert exc.value.status_code == 400

    def test_update_streak_first_time(self):
        with patch.object(auth_svc, "streaks_col") as s_col, patch.object(auth_svc, "badges_col") as b_col:
            s_col.find_one.return_value = None
            b_col.find.return_value = []
            streak, badges = auth_svc.update_streak_and_badges("u1", "2026-12-19")
            assert streak["currentStreak"] == 1
            assert streak["longestStreak"] == 1
            assert badges == []
            s_col.insert_one.assert_called_once()

    def test_update_streak_hits_7_day_badge(self):
        with patch.object(auth_svc, "streaks_col") as s_col, patch.object(auth_svc, "badges_col") as b_col:
            s_col.find_one.return_value = {
                "userId": "u1",
                "currentStreak": 6,
                "longestStreak": 6,
                "lastLoginDate": "2026-12-18",
            }
            b_col.find.return_value = [{"milestoneDays": 7}]
            streak, badges = auth_svc.update_streak_and_badges("u1", "2026-12-19")
            assert streak["currentStreak"] == 7
            assert len(badges) == 1
            b_col.update_one.assert_called_once()

    def test_update_streak_invalid_date_error(self):
        with pytest.raises(HTTPException) as exc:
            auth_svc.update_streak_and_badges("u1", "19-12-2026")
        assert exc.value.status_code == 400


class TestAuthEndpoints:
    def test_register_duplicate_returns_409(self, raw_client):
        today = datetime.now(timezone.utc).date().isoformat()
        with patch.object(auth_svc, "users_col") as u_col:
            u_col.find_one.return_value = {"userId": "existing"}
            resp = raw_client.post(
                "/api/auth/register",
                json={
                    "email": "test@example.com",
                    "username": "phong",
                    "password": "password123",
                    "fullName": "Phong",
                    "localDate": today,
                },
            )
        assert resp.status_code == 409

    def test_register_short_password_bva_422(self, raw_client):
        today = datetime.now(timezone.utc).date().isoformat()
        resp = raw_client.post(
            "/api/auth/register",
            json={
                "email": "test@example.com",
                "username": "phong",
                "password": "123",
                "fullName": "Phong",
                "localDate": today,
            },
        )
        assert resp.status_code == 422

    def test_login_invalid_credentials_401(self, raw_client):
        today = datetime.now(timezone.utc).date().isoformat()
        with patch.object(auth_svc, "users_col") as u_col:
            u_col.find_one.return_value = None
            resp = raw_client.post(
                "/api/auth/login",
                json={"identifier": "nobody@example.com", "password": "wrong", "localDate": today},
            )
        assert resp.status_code == 401

    def test_check_session_missing_and_expired(self, raw_client):
        resp_missing = raw_client.get("/api/auth/session")
        assert resp_missing.status_code == 401

        expired_iso = (datetime.now(timezone.utc) - timedelta(hours=1)).isoformat()
        with patch.object(auth_svc, "tokens_col") as t_col:
            t_col.find_one.return_value = {"token": "tok1", "userId": "u1", "expiresAt": expired_iso}
            resp_exp = raw_client.get("/api/auth/session", headers={"Authorization": "Bearer tok1"})
        assert resp_exp.status_code == 401
        t_col.delete_one.assert_called_once_with({"token": "tok1"})

    def test_logout_success(self, raw_client):
        with patch.object(auth_svc, "tokens_col") as t_col, patch.object(auth_svc, "fcm_tokens_col") as f_col:
            t_col.find_one_and_delete.return_value = {"userId": "u1", "token": "tok1"}
            resp = raw_client.post(
                "/api/auth/logout",
                headers={"Authorization": "Bearer tok1"},
                json={"fcmToken": "fcm-abc-12345"},
            )
        assert resp.status_code == 200
        f_col.delete_one.assert_called_once()


class TestDatabaseAndFirebase:
    def test_get_current_user_id_valid(self):
        future = (datetime.now(timezone.utc) + timedelta(days=1)).isoformat()
        creds = SimpleNamespace(credentials="valid-token")
        with patch.object(database, "tokens_col") as t_col:
            t_col.find_one.return_value = {"userId": "u1", "expiresAt": future}
            assert database.get_current_user_id(creds) == "u1"

    def test_get_current_user_id_empty_401(self):
        creds = SimpleNamespace(credentials="   ")
        with pytest.raises(HTTPException) as exc:
            database.get_current_user_id(creds)
        assert exc.value.status_code == 401

    def test_send_push_cleans_stale_tokens(self):
        mock_response = SimpleNamespace(
            failure_count=1,
            success_count=1,
            responses=[SimpleNamespace(success=True), SimpleNamespace(success=False)],
        )
        with (
            patch.object(firebase_service, "init_firebase"),
            patch.object(firebase_service.firebase_admin, "_apps", {"default": True}),
            patch.object(firebase_service, "fcm_tokens_col") as f_col,
            patch.object(firebase_service.messaging, "send_each_for_multicast", return_value=mock_response),
        ):
            f_col.find.return_value = [{"token": "t-ok"}, {"token": "t-stale"}]
            sent = firebase_service.send_push_to_user("u1", "Title", "Body", {"k": 1})
            assert sent == 1
            f_col.delete_many.assert_called_once_with({"userId": "u1", "token": {"$in": ["t-stale"]}})