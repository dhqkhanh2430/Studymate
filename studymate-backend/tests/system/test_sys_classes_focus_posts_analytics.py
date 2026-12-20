"""End-to-end API system tests for UC10 (Focus Mode), UC11 (Study Posts), UC12 (Classes), and UC13 (Analytics)."""
from datetime import datetime, timedelta, timezone

from tests.system.conftest import auth_headers, register_user


class TestUC10FocusMode:
    def test_uc10_01_save_subject_task_group_task_and_general_sessions(self, sys_client, today_str):
        user = register_user(sys_client, local_date=today_str)
        tok = user["session"]["token"]
        sub_id = sys_client.post("/api/subjects", json={"name": "Algorithms"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]
        due = (datetime.now(timezone.utc).date() + timedelta(days=2)).isoformat()
        task_id = sys_client.post("/api/tasks", json={"subjectId": sub_id, "title": "DP Set", "dueDate": due}, headers=auth_headers(tok)).json()["task"]["taskId"]
        grp = sys_client.post("/api/groups", json={"name": "Algo Group", "subjectId": sub_id}, headers=auth_headers(tok)).json()["group"]
        gtask_id = sys_client.post(f"/api/groups/{grp['groupId']}/tasks", json={"title": "Slide Deck"}, headers=auth_headers(tok)).json()["task"]["groupTaskId"]

        s1 = sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "subject", "targetId": sub_id, "targetTitle": "Algorithms", "plannedMinutes": 25, "actualSeconds": 1500, "backgroundSound": "Rain"},
            headers=auth_headers(tok),
        )
        assert s1.status_code == 201
        assert s1.json()["session"]["subjectName"] == "Algorithms"

        s2 = sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "task", "targetId": task_id, "targetTitle": "DP Set", "plannedMinutes": 30, "actualSeconds": 1800},
            headers=auth_headers(tok),
        )
        assert s2.status_code == 201
        assert s2.json()["session"]["subjectId"] == sub_id
        assert s2.json()["session"]["subjectName"] == "Algorithms"

        s3 = sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "task", "targetId": gtask_id, "targetTitle": "Slide Deck", "plannedMinutes": 20, "actualSeconds": 900},
            headers=auth_headers(tok),
        )
        assert s3.status_code == 201
        assert s3.json()["session"]["subjectId"] == sub_id

        s4 = sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "general", "targetTitle": "Deep Reading", "plannedMinutes": 15, "actualSeconds": 600},
            headers=auth_headers(tok),
        )
        assert s4.status_code == 201
        assert s4.json()["session"]["subjectName"] is None

    def test_uc10_02_validation_blank_title_invalid_type_and_minutes(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        assert (
            sys_client.post(
                "/api/focus/sessions",
                json={"targetType": "invalid", "targetTitle": "X", "plannedMinutes": 25, "actualSeconds": 100},
                headers=auth_headers(tok),
            ).status_code
            == 400
        )
        assert (
            sys_client.post(
                "/api/focus/sessions",
                json={"targetType": "general", "targetTitle": "   ", "plannedMinutes": 25, "actualSeconds": 100},
                headers=auth_headers(tok),
            ).status_code
            == 400
        )
        assert (
            sys_client.post(
                "/api/focus/sessions",
                json={"targetType": "general", "targetTitle": "Study", "plannedMinutes": 0, "actualSeconds": 100},
                headers=auth_headers(tok),
            ).status_code
            == 422
        )

    def test_uc10_03_stopped_early_and_unknown_status_normalization(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        early = sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "general", "targetTitle": "Short", "plannedMinutes": 25, "actualSeconds": 300, "status": "stopped_early"},
            headers=auth_headers(tok),
        )
        assert early.status_code == 201
        assert early.json()["session"]["status"] == "STOPPED_EARLY"

        unknown = sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "general", "targetTitle": "Odd", "plannedMinutes": 25, "actualSeconds": 300, "status": "WEIRD"},
            headers=auth_headers(tok),
        )
        assert unknown.status_code == 201
        assert unknown.json()["session"]["status"] == "COMPLETED"

    def test_uc10_04_list_sessions_aggregates_by_subject_sorted_desc(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        s_math = sys_client.post("/api/subjects", json={"name": "Math"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]
        s_eng = sys_client.post("/api/subjects", json={"name": "English"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]

        sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "subject", "targetId": s_eng, "targetTitle": "English", "plannedMinutes": 15, "actualSeconds": 600},
            headers=auth_headers(tok),
        )
        sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "subject", "targetId": s_math, "targetTitle": "Math", "plannedMinutes": 30, "actualSeconds": 1800},
            headers=auth_headers(tok),
        )
        sys_client.post(
            "/api/focus/sessions",
            json={"targetType": "subject", "targetId": s_math, "targetTitle": "Math", "plannedMinutes": 20, "actualSeconds": 1200},
            headers=auth_headers(tok),
        )

        res = sys_client.get("/api/focus/sessions?limit=2", headers=auth_headers(tok))
        assert res.status_code == 200
        data = res.json()
        assert data["totalSessions"] == 3
        assert data["totalSeconds"] == 3600
        assert data["totalMinutes"] == 60
        assert len(data["sessions"]) == 2
        assert data["bySubject"][0]["subjectName"] == "Math"
        assert data["bySubject"][0]["totalSeconds"] == 3000
        assert data["bySubject"][1]["subjectName"] == "English"

    def test_uc10_05_backfills_legacy_task_session_subject_name_on_list(self, sys_client, reset_in_memory_db, today_str):
        user = register_user(sys_client, local_date=today_str)
        tok = user["session"]["token"]
        sub_id = sys_client.post("/api/subjects", json={"name": "Biology"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]
        due = (datetime.now(timezone.utc).date() + timedelta(days=1)).isoformat()
        task_id = sys_client.post("/api/tasks", json={"subjectId": sub_id, "title": "Cell Notes", "dueDate": due}, headers=auth_headers(tok)).json()["task"]["taskId"]

        reset_in_memory_db["focus_sessions"].insert_one({
            "sessionId": "legacy-1",
            "userId": user["user"]["userId"],
            "targetType": "task",
            "targetId": task_id,
            "targetTitle": "Cell Notes",
            "subjectId": None,
            "subjectName": None,
            "plannedMinutes": 25,
            "actualSeconds": 1500,
            "backgroundSound": "None",
            "status": "COMPLETED",
            "localDate": today_str,
            "completedAt": datetime.now(timezone.utc).isoformat(),
        })

        data = sys_client.get("/api/focus/sessions", headers=auth_headers(tok)).json()
        assert len(data["bySubject"]) == 1
        assert data["bySubject"][0]["subjectName"] == "Biology"


class TestUC11StudyPosts:
    def _setup_two_users_and_group(self, sys_client, today_str):
        author = register_user(sys_client, email="author@edu.vn", username="author_u", full_name="Author One", local_date=today_str)
        reader = register_user(sys_client, email="reader@edu.vn", username="reader_u", full_name="Reader Two", local_date=today_str)
        third = register_user(sys_client, email="third@edu.vn", username="third_u", full_name="Third Three", local_date=today_str)
        group = sys_client.post(
            "/api/groups",
            json={"name": "Study Circle"},
            headers=auth_headers(author["session"]["token"]),
        ).json()["group"]
        return author, reader, third, group

    def test_uc11_01_create_public_group_and_draft_posts_with_validation(self, sys_client, today_str):
        author, reader, _, group = self._setup_two_users_and_group(sys_client, today_str)
        atok = author["session"]["token"]

        pub = sys_client.post(
            "/api/posts",
            json={"subjectName": "Physics", "title": "Newton Tips", "content": "Always draw FBDs first.", "status": "PUBLISHED", "visibility": "PUBLIC"},
            headers=auth_headers(atok),
        )
        assert pub.status_code == 201
        assert pub.json()["post"]["authorInitials"] == "AO"

        grp_post = sys_client.post(
            "/api/posts",
            json={"subjectName": "Physics", "title": "Group Notes", "content": "Only for members.", "visibility": "GROUP", "groupId": group["groupId"]},
            headers=auth_headers(atok),
        )
        assert grp_post.status_code == 201
        assert grp_post.json()["post"]["groupName"] == "Study Circle"

        draft = sys_client.post(
            "/api/posts",
            json={"subjectName": "Math", "title": "WIP", "content": "Draft body", "status": "DRAFT"},
            headers=auth_headers(atok),
        )
        assert draft.status_code == 201
        assert draft.json()["post"]["status"] == "DRAFT"

        # Validation failures
        assert sys_client.post("/api/posts", json={"subjectName": "Math", "title": "X", "content": "Y", "visibility": "GROUP"}, headers=auth_headers(atok)).status_code == 400
        assert sys_client.post("/api/posts", json={"subjectName": "Math", "title": "X", "content": "Y", "status": "BAD"}, headers=auth_headers(atok)).status_code == 400
        assert sys_client.post("/api/posts", json={"subjectName": "Math", "title": "   ", "content": "Y"}, headers=auth_headers(atok)).status_code == 400
        assert sys_client.post("/api/posts", json={"subjectName": "Math", "title": "X", "content": "Y", "groupId": group["groupId"]}, headers=auth_headers(reader["session"]["token"])).status_code == 403

    def test_uc11_02_feed_tabs_latest_groups_mine_and_subject_filter(self, sys_client, today_str):
        author, reader, _, group = self._setup_two_users_and_group(sys_client, today_str)
        atok, rtok = author["session"]["token"], reader["session"]["token"]

        sys_client.post("/api/posts", json={"subjectName": "Math", "title": "Public Math", "content": "C1"}, headers=auth_headers(atok))
        sys_client.post("/api/posts", json={"subjectName": "History", "title": "Public History", "content": "C2"}, headers=auth_headers(atok))
        sys_client.post("/api/posts", json={"subjectName": "Math", "title": "Group Only", "content": "C3", "visibility": "GROUP", "groupId": group["groupId"]}, headers=auth_headers(atok))
        sys_client.post("/api/posts", json={"subjectName": "Math", "title": "Draft", "content": "C4", "status": "DRAFT"}, headers=auth_headers(atok))

        latest = sys_client.get("/api/posts?tab=latest", headers=auth_headers(rtok)).json()
        assert len(latest["posts"]) == 2
        latest_math = sys_client.get("/api/posts?tab=latest&subject=Math", headers=auth_headers(rtok)).json()
        assert [p["title"] for p in latest_math["posts"]] == ["Public Math"]

        groups_reader = sys_client.get("/api/posts?tab=groups", headers=auth_headers(rtok)).json()
        assert groups_reader["posts"] == []
        groups_author = sys_client.get("/api/posts?tab=groups", headers=auth_headers(atok)).json()
        assert [p["title"] for p in groups_author["posts"]] == ["Group Only"]

        mine = sys_client.get("/api/posts?tab=mine", headers=auth_headers(atok)).json()
        assert mine["myPostsCount"] == 4

    def test_uc11_03_like_comment_nested_reply_and_notifications_flow(self, sys_client, today_str):
        author, reader, third, _ = self._setup_two_users_and_group(sys_client, today_str)
        atok, rtok, ttok = author["session"]["token"], reader["session"]["token"], third["session"]["token"]

        post_id = sys_client.post(
            "/api/posts",
            json={"subjectName": "CS", "title": "Recursion", "content": "Always define base case."},
            headers=auth_headers(atok),
        ).json()["post"]["postId"]

        liked = sys_client.post(f"/api/posts/{post_id}/like", headers=auth_headers(rtok)).json()["post"]
        assert liked["likeCount"] == 1
        assert liked["isLiked"] is True

        unliked = sys_client.post(f"/api/posts/{post_id}/like", headers=auth_headers(rtok)).json()["post"]
        assert unliked["likeCount"] == 0
        assert unliked["isLiked"] is False

        c1 = sys_client.post(f"/api/posts/{post_id}/comments", json={"content": "Great tip!"}, headers=auth_headers(rtok)).json()["post"]["comments"][0]
        c2_res = sys_client.post(
            f"/api/posts/{post_id}/comments",
            json={"content": "I agree!", "targetCommentId": c1["commentId"], "replyToAuthorName": "Reader Two"},
            headers=auth_headers(ttok),
        ).json()["post"]["comments"]
        assert len(c2_res) == 2
        assert c2_res[1]["parentCommentId"] == c1["commentId"]
        assert c2_res[1]["replyToAuthorName"] == "Reader Two"

        # Author got POST_LIKE + 2 POST_COMMENT notifications; Reader got COMMENT_REPLY notification
        a_notifs = sys_client.get("/api/posts/notifications", headers=auth_headers(atok)).json()
        assert a_notifs["unreadCount"] == 3
        r_notifs = sys_client.get("/api/posts/notifications", headers=auth_headers(rtok)).json()
        assert r_notifs["unreadCount"] == 1
        assert r_notifs["notifications"][0]["type"] == "COMMENT_REPLY"

        marked = sys_client.post("/api/posts/notifications/read", headers=auth_headers(atok)).json()
        assert marked["updatedCount"] == 3
        assert sys_client.get("/api/posts/notifications", headers=auth_headers(atok)).json()["unreadCount"] == 0

    def test_uc11_04_join_group_from_post_and_report_moderation_flow(self, sys_client, today_str):
        author, reader, third, group = self._setup_two_users_and_group(sys_client, today_str)
        atok, rtok, ttok = author["session"]["token"], reader["session"]["token"], third["session"]["token"]

        post_id = sys_client.post(
            "/api/posts",
            json={"subjectName": "Chem", "title": "Join Us", "content": "Organic prep", "visibility": "PUBLIC", "groupId": group["groupId"]},
            headers=auth_headers(atok),
        ).json()["post"]["postId"]

        joined = sys_client.post(f"/api/posts/{post_id}/join-group", headers=auth_headers(rtok))
        assert joined.status_code == 200
        assert joined.json()["post"]["isGroupMember"] is True

        # Report own post -> 400; reader reports -> 201; duplicate report -> 409
        assert sys_client.post(f"/api/posts/{post_id}/report", json={"reason": "Spam"}, headers=auth_headers(atok)).status_code == 400
        rep = sys_client.post(f"/api/posts/{post_id}/report", json={"reason": "Off-topic", "details": "Not Chem"}, headers=auth_headers(rtok))
        assert rep.status_code == 201
        report_id = rep.json()["reportId"]
        assert sys_client.post(f"/api/posts/{post_id}/report", json={"reason": "Spam"}, headers=auth_headers(rtok)).status_code == 409

        pending = sys_client.get("/api/posts/reports?status_filter=PENDING", headers=auth_headers(ttok)).json()
        assert pending["pendingCount"] == 1

        resolved = sys_client.post(
            f"/api/posts/reports/{report_id}/resolve",
            json={"action": "REMOVE_POST", "adminNote": "Removed"},
            headers=auth_headers(ttok),
        )
        assert resolved.status_code == 200
        assert resolved.json()["status"] == "REMOVED"
        assert sys_client.get("/api/posts?tab=latest", headers=auth_headers(rtok)).json()["posts"] == []

    def test_uc11_05_owner_edit_delete_and_non_owner_403(self, sys_client, today_str):
        author, reader, _, _ = self._setup_two_users_and_group(sys_client, today_str)
        atok, rtok = author["session"]["token"], reader["session"]["token"]

        post_id = sys_client.post(
            "/api/posts",
            json={"subjectName": "Lit", "title": "Old", "content": "Body"},
            headers=auth_headers(atok),
        ).json()["post"]["postId"]

        assert sys_client.put(f"/api/posts/{post_id}", json={"title": "Hack"}, headers=auth_headers(rtok)).status_code == 403
        assert sys_client.delete(f"/api/posts/{post_id}", headers=auth_headers(rtok)).status_code == 403

        upd = sys_client.put(f"/api/posts/{post_id}", json={"title": "New Title"}, headers=auth_headers(atok))
        assert upd.status_code == 200
        assert upd.json()["post"]["title"] == "New Title"

        assert sys_client.delete(f"/api/posts/{post_id}", headers=auth_headers(atok)).status_code == 200


class TestUC12Classes:
    def _make_sub(self, sys_client, tok: str, name: str = "Physics") -> str:
        return sys_client.post("/api/subjects", json={"name": name}, headers=auth_headers(tok)).json()["subject"]["subjectId"]

    def test_uc12_01_create_recurring_and_one_time_classes(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub_id = self._make_sub(sys_client, tok)

        r1 = sys_client.post(
            "/api/classes",
            json={"subjectId": sub_id, "className": "Lecture A", "time": "08:30", "daysOfWeek": [2, 0, 2], "repeatWeekly": True},
            headers=auth_headers(tok),
        )
        assert r1.status_code == 201
        c1 = r1.json()["class"]
        assert c1["daysOfWeek"] == [0, 2]
        assert c1["repeatWeekly"] is True
        assert c1["subjectName"] == "Physics"

        r2 = sys_client.post(
            "/api/classes",
            json={"subjectId": sub_id, "className": "Lab Review", "time": "14:00", "daysOfWeek": [4], "repeatWeekly": False},
            headers=auth_headers(tok),
        )
        assert r2.status_code == 201
        assert r2.json()["class"]["repeatWeekly"] is False

    def test_uc12_02_validation_blank_fields_invalid_days_and_missing_subject(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        sub_id = self._make_sub(sys_client, tok)

        assert sys_client.post("/api/classes", json={"subjectId": sub_id, "className": "   ", "time": "09:00", "daysOfWeek": [0]}, headers=auth_headers(tok)).status_code == 400
        assert sys_client.post("/api/classes", json={"subjectId": sub_id, "className": "Cls", "time": "   ", "daysOfWeek": [0]}, headers=auth_headers(tok)).status_code == 400
        assert sys_client.post("/api/classes", json={"subjectId": sub_id, "className": "Cls", "time": "09:00", "daysOfWeek": []}, headers=auth_headers(tok)).status_code == 400
        assert sys_client.post("/api/classes", json={"subjectId": sub_id, "className": "Cls", "time": "09:00", "daysOfWeek": [7]}, headers=auth_headers(tok)).status_code == 400
        assert sys_client.post("/api/classes", json={"subjectId": "missing", "className": "Cls", "time": "09:00", "daysOfWeek": [0]}, headers=auth_headers(tok)).status_code == 404

    def test_uc12_03_list_classes_sorted_by_time_and_filtered_by_subject(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        s1 = self._make_sub(sys_client, tok, "Chem")
        s2 = self._make_sub(sys_client, tok, "Bio")

        sys_client.post("/api/classes", json={"subjectId": s1, "className": "PM", "time": "15:00", "daysOfWeek": [1]}, headers=auth_headers(tok))
        sys_client.post("/api/classes", json={"subjectId": s1, "className": "AM", "time": "07:30", "daysOfWeek": [1]}, headers=auth_headers(tok))
        sys_client.post("/api/classes", json={"subjectId": s2, "className": "Bio Lab", "time": "10:00", "daysOfWeek": [3]}, headers=auth_headers(tok))

        all_cls = sys_client.get("/api/classes", headers=auth_headers(tok)).json()["classes"]
        assert [c["time"] for c in all_cls] == ["07:30", "10:00", "15:00"]

        chem_cls = sys_client.get(f"/api/classes?subjectId={s1}", headers=auth_headers(tok)).json()["classes"]
        assert [c["className"] for c in chem_cls] == ["AM", "PM"]

    def test_uc12_04_update_class_fields_and_reassign_subject(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        s1 = self._make_sub(sys_client, tok, "Old Sub")
        s2 = self._make_sub(sys_client, tok, "New Sub")
        cid = sys_client.post("/api/classes", json={"subjectId": s1, "className": "Orig", "time": "08:00", "daysOfWeek": [0]}, headers=auth_headers(tok)).json()["class"]["classId"]

        upd = sys_client.patch(
            f"/api/classes/{cid}",
            json={"subjectId": s2, "className": "Updated", "time": "09:30", "daysOfWeek": [1, 3], "repeatWeekly": False},
            headers=auth_headers(tok),
        )
        assert upd.status_code == 200
        c = upd.json()["class"]
        assert c["subjectName"] == "New Sub"
        assert c["className"] == "Updated"
        assert c["daysOfWeek"] == [1, 3]
        assert c["repeatWeekly"] is False

    def test_uc12_05_delete_class_and_404_on_second_delete(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        s1 = self._make_sub(sys_client, tok)
        cid = sys_client.post("/api/classes", json={"subjectId": s1, "className": "Temp", "time": "11:00", "daysOfWeek": [5]}, headers=auth_headers(tok)).json()["class"]["classId"]

        assert sys_client.delete(f"/api/classes/{cid}", headers=auth_headers(tok)).status_code == 200
        assert sys_client.delete(f"/api/classes/{cid}", headers=auth_headers(tok)).status_code == 404


class TestUC13Analytics:
    def test_uc13_01_empty_dashboard_prevents_zero_division(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        res = sys_client.get("/api/analytics/tasks", headers=auth_headers(tok))
        assert res.status_code == 200
        data = res.json()
        assert data["summary"] == {
            "totalTasks": 0,
            "completedTasks": 0,
            "pendingTasks": 0,
            "onTimeTasks": 0,
            "lateTasks": 0,
            "completionRate": 0.0,
            "onTimeRate": 0.0,
        }
        assert data["bySubject"] == []

    def test_uc13_02_on_time_vs_late_rates_and_per_subject_breakdown(self, sys_client, reset_in_memory_db, today_str):
        user = register_user(sys_client, local_date=today_str)
        tok = user["session"]["token"]
        uid = user["user"]["userId"]
        s1 = sys_client.post("/api/subjects", json={"name": "Math"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]
        s2 = sys_client.post("/api/subjects", json={"name": "Econ"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]

        base_dt = datetime.now(timezone.utc)
        reset_in_memory_db["tasks"].insert_many([
            {
                "taskId": "t-ontime", "userId": uid, "subjectId": s1, "title": "T1",
                "dueDate": base_dt.date().isoformat(),
                "dueAt": (base_dt + timedelta(hours=2)).isoformat(),
                "isCompleted": True, "completedAt": base_dt.isoformat(),
            },
            {
                "taskId": "t-late", "userId": uid, "subjectId": s1, "title": "T2",
                "dueDate": (base_dt.date() - timedelta(days=2)).isoformat(),
                "dueAt": (base_dt - timedelta(days=2)).isoformat(),
                "isCompleted": True, "completedAt": base_dt.isoformat(),
            },
            {
                "taskId": "t-pending", "userId": uid, "subjectId": s2, "title": "T3",
                "dueDate": (base_dt.date() + timedelta(days=2)).isoformat(),
                "dueAt": (base_dt + timedelta(days=2)).isoformat(),
                "isCompleted": False, "completedAt": None,
            },
        ])

        summary = sys_client.get("/api/analytics/tasks?period=all", headers=auth_headers(tok)).json()
        assert summary["summary"]["totalTasks"] == 3
        assert summary["summary"]["completedTasks"] == 2
        assert summary["summary"]["pendingTasks"] == 1
        assert summary["summary"]["onTimeTasks"] == 1
        assert summary["summary"]["lateTasks"] == 1
        assert summary["summary"]["completionRate"] == 66.7
        assert summary["summary"]["onTimeRate"] == 50.0

    def test_uc13_03_period_filtering_week_month_semester(self, sys_client, reset_in_memory_db, today_str):
        user = register_user(sys_client, local_date=today_str)
        tok = user["session"]["token"]
        uid = user["user"]["userId"]
        s1 = sys_client.post("/api/subjects", json={"name": "Stat"}, headers=auth_headers(tok)).json()["subject"]["subjectId"]
        today = datetime.now(timezone.utc).date()

        for idx, days_ago in enumerate([3, 20, 90, 200]):
            reset_in_memory_db["tasks"].insert_one({
                "taskId": f"tp-{idx}", "userId": uid, "subjectId": s1, "title": f"Task {idx}",
                "dueDate": (today - timedelta(days=days_ago)).isoformat(),
                "isCompleted": False,
            })

        assert sys_client.get(f"/api/analytics/tasks?period=week&localDate={today_str}", headers=auth_headers(tok)).json()["summary"]["totalTasks"] == 1
        assert sys_client.get(f"/api/analytics/tasks?period=month&localDate={today_str}", headers=auth_headers(tok)).json()["summary"]["totalTasks"] == 2
        assert sys_client.get(f"/api/analytics/tasks?period=semester&localDate={today_str}", headers=auth_headers(tok)).json()["summary"]["totalTasks"] == 3
        assert sys_client.get(f"/api/analytics/tasks?period=all&localDate={today_str}", headers=auth_headers(tok)).json()["summary"]["totalTasks"] == 4

    def test_uc13_04_deleted_or_unknown_subject_falls_back_gracefully(self, sys_client, reset_in_memory_db, today_str):
        user = register_user(sys_client, local_date=today_str)
        tok = user["session"]["token"]
        reset_in_memory_db["tasks"].insert_one({
            "taskId": "orphan-1", "userId": user["user"]["userId"], "subjectId": "deleted-sub",
            "title": "Orphan Task", "dueDate": today_str, "isCompleted": True, "completedAt": None,
        })

        data = sys_client.get("/api/analytics/tasks", headers=auth_headers(tok)).json()
        assert data["summary"]["onTimeTasks"] == 1
        assert data["bySubject"][0]["subjectName"] == "Unknown Subject"

    def test_uc13_05_invalid_local_date_returns_400(self, sys_client, today_str):
        tok = register_user(sys_client, local_date=today_str)["session"]["token"]
        assert sys_client.get("/api/analytics/tasks?localDate=not-a-date", headers=auth_headers(tok)).status_code == 400
