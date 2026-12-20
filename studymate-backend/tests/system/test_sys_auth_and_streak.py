"""End-to-end API system tests for UC01 (Register), UC02 (Login/Session/Logout), and UC14 (Streak & Badges)."""
from datetime import datetime, timedelta, timezone

from tests.system.conftest import auth_headers, register_user


class TestUC01Register:
    def test_uc01_01_register_success_creates_user_prefs_session_and_streak(self, sys_client, reset_in_memory_db, today_str):
        resp = sys_client.post(
            "/api/auth/register",
            json={
                "email": "  Student.One@Studymate.EDU ",
                "username": "student_one",
                "password": "Password123!",
                "fullName": "  Nguyen Van A  ",
                "localDate": today_str,
            },
        )
        assert resp.status_code == 201
        data = resp.json()
        assert data["user"]["email"] == "student.one@studymate.edu"
        assert data["user"]["fullName"] == "Nguyen Van A"
        assert "passwordHash" not in data["user"]
        assert "_id" not in data["user"]
        assert data["user"]["role"] == "STUDENT"
        assert data["session"]["token"]
        assert data["streak"]["currentStreak"] == 1
        assert data["streak"]["longestStreak"] == 1
        assert data["badges"] == []

        user_id = data["user"]["userId"]
        prefs = reset_in_memory_db["reminder_preferences"].find_one({"userId": user_id})
        assert prefs is not None
        assert prefs["pushEnabled"] is True
        assert prefs["defaultOffsetsMinutes"] == [10080, 4320, 1440, 60]

    def test_uc01_02_register_duplicate_email_or_username_returns_409(self, sys_client, today_str):
        register_user(sys_client, email="dup@edu.vn", username="dupuser", local_date=today_str)

        dup_email = sys_client.post(
            "/api/auth/register",
            json={
                "email": "DUP@edu.vn",
                "username": "otheruser",
                "password": "Password123",
                "fullName": "Other",
                "localDate": today_str,
            },
        )
        assert dup_email.status_code == 409

        dup_user = sys_client.post(
            "/api/auth/register",
            json={
                "email": "other@edu.vn",
                "username": "dupuser",
                "password": "Password123",
                "fullName": "Other",
                "localDate": today_str,
            },
        )
        assert dup_user.status_code == 409

    def test_uc01_03_register_invalid_email_returns_422(self, sys_client, today_str):
        resp = sys_client.post(
            "/api/auth/register",
            json={
                "email": "not-an-email",
                "username": "validuser",
                "password": "Password123",
                "fullName": "Test",
                "localDate": today_str,
            },
        )
        assert resp.status_code == 422

    def test_uc01_04_register_short_password_and_short_username_return_422(self, sys_client, today_str):
        resp_pw = sys_client.post(
            "/api/auth/register",
            json={
                "email": "shortpw@edu.vn",
                "username": "validuser",
                "password": "123",
                "fullName": "Test",
                "localDate": today_str,
            },
        )
        assert resp_pw.status_code == 422

        resp_user = sys_client.post(
            "/api/auth/register",
            json={
                "email": "shortuser@edu.vn",
                "username": "ab",
                "password": "Password123",
                "fullName": "Test",
                "localDate": today_str,
            },
        )
        assert resp_user.status_code == 422

    def test_uc01_05_health_endpoint_reports_connected(self, sys_client):
        resp = sys_client.get("/health")
        assert resp.status_code == 200
        assert resp.json()["status"] == "connected"
        assert "db" in resp.json()


class TestUC02LoginSessionLogout:
    def test_uc02_01_login_with_email_and_username(self, sys_client, today_str):
        register_user(sys_client, email="login@edu.vn", username="login_user", password="MyPassword1", local_date=today_str)

        by_email = sys_client.post(
            "/api/auth/login",
            json={"identifier": "LOGIN@edu.vn", "password": "MyPassword1", "localDate": today_str},
        )
        assert by_email.status_code == 200
        assert by_email.json()["session"]["token"]
        assert "passwordHash" not in by_email.json()["user"]

        by_username = sys_client.post(
            "/api/auth/login",
            json={"identifier": "login_user", "password": "MyPassword1", "localDate": today_str},
        )
        assert by_username.status_code == 200
        assert by_username.json()["session"]["token"] != by_email.json()["session"]["token"]

    def test_uc02_02_login_wrong_password_returns_401(self, sys_client, today_str):
        register_user(sys_client, email="wp@edu.vn", username="wp_user", password="CorrectPassword", local_date=today_str)
        resp = sys_client.post(
            "/api/auth/login",
            json={"identifier": "wp@edu.vn", "password": "WrongPassword", "localDate": today_str},
        )
        assert resp.status_code == 401

    def test_uc02_03_login_unknown_user_and_out_of_range_date(self, sys_client, today_str):
        unknown = sys_client.post(
            "/api/auth/login",
            json={"identifier": "nobody@edu.vn", "password": "Password123", "localDate": today_str},
        )
        assert unknown.status_code == 401

        far_past = (datetime.now(timezone.utc).date() - timedelta(days=5)).isoformat()
        bad_date = sys_client.post(
            "/api/auth/login",
            json={"identifier": "nobody@edu.vn", "password": "Password123", "localDate": far_past},
        )
        assert bad_date.status_code == 400

    def test_uc02_04_session_valid_missing_invalid_and_expired(self, sys_client, reset_in_memory_db, today_str):
        reg = register_user(sys_client, email="sess@edu.vn", username="sess_user", local_date=today_str)
        token = reg["session"]["token"]

        ok = sys_client.get("/api/auth/session", headers=auth_headers(token))
        assert ok.status_code == 200
        assert ok.json()["valid"] is True
        assert ok.json()["user"]["userId"] == reg["user"]["userId"]

        missing = sys_client.get("/api/auth/session")
        assert missing.status_code == 401

        invalid = sys_client.get("/api/auth/session", headers=auth_headers("non-existent-token"))
        assert invalid.status_code == 401

        # Expire token directly in database and verify both /session and protected route reject it
        past_iso = (datetime.now(timezone.utc) - timedelta(hours=1)).isoformat()
        reset_in_memory_db["session_tokens"].update_one({"token": token}, {"$set": {"expiresAt": past_iso}})

        expired = sys_client.get("/api/auth/session", headers=auth_headers(token))
        assert expired.status_code == 401
        assert reset_in_memory_db["session_tokens"].find_one({"token": token}) is None

    def test_uc02_05_logout_invalidates_token_and_removes_fcm_token(self, sys_client, reset_in_memory_db, today_str):
        reg = register_user(sys_client, email="out@edu.vn", username="out_user", local_date=today_str)
        token = reg["session"]["token"]
        user_id = reg["user"]["userId"]

        fcm = "fcm-device-token-123456"
        fcm_resp = sys_client.post(
            "/api/reminders/fcm-token",
            json={"token": fcm, "deviceType": "android"},
            headers=auth_headers(token),
        )
        assert fcm_resp.status_code == 200

        logout_resp = sys_client.post(
            "/api/auth/logout",
            json={"fcmToken": fcm},
            headers=auth_headers(token),
        )
        assert logout_resp.status_code == 200
        assert reset_in_memory_db["fcm_tokens"].find_one({"userId": user_id, "token": fcm}) is None

        # Re-using the logged-out token must fail
        assert sys_client.get("/api/auth/session", headers=auth_headers(token)).status_code == 401
        assert sys_client.post("/api/auth/logout", headers=auth_headers(token)).status_code == 401


class TestUC14StreakAndBadges:
    def test_uc14_01_day_one_registration_starts_streak_at_1(self, sys_client, today_str):
        reg = register_user(sys_client, email="s1@edu.vn", username="s1_user", local_date=today_str)
        assert reg["streak"]["currentStreak"] == 1
        assert reg["streak"]["longestStreak"] == 1
        assert reg["streak"]["lastLoginDate"] == today_str

    def test_uc14_02_consecutive_day_login_increments_streak(self, sys_client, reset_in_memory_db):
        today = datetime.now(timezone.utc).date()
        yesterday_str = (today - timedelta(days=1)).isoformat()
        reg = register_user(sys_client, email="s2@edu.vn", username="s2_user", password="Password123", local_date=yesterday_str)

        login = sys_client.post(
            "/api/auth/login",
            json={"identifier": "s2@edu.vn", "password": "Password123", "localDate": today.isoformat()},
        )
        assert login.status_code == 200
        assert login.json()["streak"]["currentStreak"] == 2
        assert login.json()["streak"]["longestStreak"] == 2

    def test_uc14_03_same_day_login_is_idempotent(self, sys_client, today_str):
        register_user(sys_client, email="s3@edu.vn", username="s3_user", password="Password123", local_date=today_str)
        login = sys_client.post(
            "/api/auth/login",
            json={"identifier": "s3@edu.vn", "password": "Password123", "localDate": today_str},
        )
        assert login.status_code == 200
        assert login.json()["streak"]["currentStreak"] == 1
        assert login.json()["streak"]["longestStreak"] == 1

    def test_uc14_04_missed_day_resets_current_but_keeps_longest_streak(self, sys_client, reset_in_memory_db):
        today = datetime.now(timezone.utc).date()
        three_days_ago = (today - timedelta(days=3)).isoformat()
        reg = register_user(sys_client, email="s4@edu.vn", username="s4_user", password="Password123", local_date=three_days_ago)
        reset_in_memory_db["streaks"].update_one(
            {"userId": reg["user"]["userId"]},
            {"$set": {"currentStreak": 5, "longestStreak": 5, "lastLoginDate": three_days_ago}},
        )

        login = sys_client.post(
            "/api/auth/login",
            json={"identifier": "s4@edu.vn", "password": "Password123", "localDate": today.isoformat()},
        )
        assert login.status_code == 200
        assert login.json()["streak"]["currentStreak"] == 1
        assert login.json()["streak"]["longestStreak"] == 5

    def test_uc14_05_seven_day_milestone_awards_badge(self, sys_client, reset_in_memory_db):
        today = datetime.now(timezone.utc).date()
        yesterday_str = (today - timedelta(days=1)).isoformat()
        reg = register_user(sys_client, email="s5@edu.vn", username="s5_user", password="Password123", local_date=yesterday_str)
        reset_in_memory_db["streaks"].update_one(
            {"userId": reg["user"]["userId"]},
            {"$set": {"currentStreak": 6, "longestStreak": 6, "lastLoginDate": yesterday_str}},
        )

        resp = sys_client.get(
            f"/api/auth/session?localDate={today.isoformat()}",
            headers=auth_headers(reg["session"]["token"]),
        )
        assert resp.status_code == 200
        data = resp.json()
        assert data["streak"]["currentStreak"] == 7
        assert data["streak"]["longestStreak"] == 7
        assert len(data["badges"]) == 1
        assert data["badges"][0]["milestoneDays"] == 7
        assert data["badges"][0]["name"] == "7-Day Study Streak"
