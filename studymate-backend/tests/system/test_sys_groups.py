"""End-to-end API system tests for UC05 (Study Groups) and UC06 (Group Tasks)."""
from datetime import datetime, timedelta, timezone

from tests.system.conftest import auth_headers, register_user


class TestUC05StudyGroups:
    def test_uc05_01_create_group_with_subject_and_members_assigns_leader(self, sys_client, today_str):
        leader = register_user(sys_client, email="lead@edu.vn", username="leader_1", full_name="Leader One", local_date=today_str)
        m1 = register_user(sys_client, email="m1@edu.vn", username="member_1", full_name="Member One", local_date=today_str)
        l_token = leader["session"]["token"]

        sub_id = sys_client.post("/api/subjects", json={"name": "AI"}, headers=auth_headers(l_token)).json()["subject"]["subjectId"]

        resp = sys_client.post(
            "/api/groups",
            json={
                "name": "AI Study Squad",
                "subjectId": sub_id,
                "memberIds": [m1["user"]["userId"], "non-existent-id"],
            },
            headers=auth_headers(l_token),
        )
        assert resp.status_code == 201
        grp = resp.json()["group"]
        assert grp["name"] == "AI Study Squad"
        assert grp["role"] == "LEADER"
        assert grp["subjectName"] == "AI"
        assert len(grp["inviteCode"]) == 6
        assert grp["memberCount"] == 2
        roles = {m["userId"]: m["role"] for m in grp["members"]}
        assert roles[leader["user"]["userId"]] == "LEADER"
        assert roles[m1["user"]["userId"]] == "MEMBER"

    def test_uc05_02_create_group_blank_name_or_missing_subject_rejected(self, sys_client, today_str):
        token = register_user(sys_client, local_date=today_str)["session"]["token"]
        assert sys_client.post("/api/groups", json={"name": "   "}, headers=auth_headers(token)).status_code == 400
        assert (
            sys_client.post(
                "/api/groups",
                json={"name": "Bad Sub", "subjectId": "missing-sub"},
                headers=auth_headers(token),
            ).status_code
            == 404
        )

    def test_uc05_03_search_classmates_excludes_self_and_filters_query(self, sys_client, today_str):
        u1 = register_user(sys_client, email="alice@edu.vn", username="alice_w", full_name="Alice Wonderland", local_date=today_str)
        register_user(sys_client, email="bob@edu.vn", username="bob_b", full_name="Bob Builder", local_date=today_str)
        register_user(sys_client, email="charlie@edu.vn", username="charlie_c", full_name="Charlie Chaplin", local_date=today_str)

        all_others = sys_client.get("/api/groups/users/search", headers=auth_headers(u1["session"]["token"])).json()["users"]
        assert len(all_others) == 2
        assert all(u["userId"] != u1["user"]["userId"] for u in all_others)

        bob_only = sys_client.get("/api/groups/users/search?q=bob", headers=auth_headers(u1["session"]["token"])).json()["users"]
        assert len(bob_only) == 1
        assert bob_only[0]["username"] == "bob_b"

    def test_uc05_04_join_group_by_invite_code_duplicate_409_and_invalid_404(self, sys_client, today_str):
        lead_token = register_user(sys_client, email="gl@edu.vn", username="gl_u", local_date=today_str)["session"]["token"]
        joiner_token = register_user(sys_client, email="gj@edu.vn", username="gj_u", local_date=today_str)["session"]["token"]

        code = sys_client.post("/api/groups", json={"name": "Calculus Team"}, headers=auth_headers(lead_token)).json()["group"]["inviteCode"]

        bad = sys_client.post("/api/groups/join", json={"inviteCode": "ZZZZZZ"}, headers=auth_headers(joiner_token))
        assert bad.status_code == 404

        joined = sys_client.post("/api/groups/join", json={"inviteCode": code.lower()}, headers=auth_headers(joiner_token))
        assert joined.status_code == 200
        assert joined.json()["group"]["role"] == "MEMBER"
        assert joined.json()["group"]["memberCount"] == 2

        dup = sys_client.post("/api/groups/join", json={"inviteCode": code}, headers=auth_headers(joiner_token))
        assert dup.status_code == 409

    def test_uc05_05_list_groups_and_detail_access_control(self, sys_client, today_str):
        lead_token = register_user(sys_client, email="ol@edu.vn", username="ol_u", local_date=today_str)["session"]["token"]
        outsider_token = register_user(sys_client, email="oo@edu.vn", username="oo_u", local_date=today_str)["session"]["token"]

        gid = sys_client.post("/api/groups", json={"name": "Secret Club"}, headers=auth_headers(lead_token)).json()["group"]["groupId"]

        assert len(sys_client.get("/api/groups", headers=auth_headers(lead_token)).json()["groups"]) == 1
        assert sys_client.get(f"/api/groups/{gid}", headers=auth_headers(lead_token)).status_code == 200
        assert sys_client.get("/api/groups", headers=auth_headers(outsider_token)).json()["groups"] == []
        assert sys_client.get(f"/api/groups/{gid}", headers=auth_headers(outsider_token)).status_code == 404


class TestUC06GroupTasks:
    def _setup_group(self, sys_client, today_str):
        leader = register_user(sys_client, email="l@grp.vn", username="l_grp", full_name="Group Leader", local_date=today_str)
        member = register_user(sys_client, email="m@grp.vn", username="m_grp", full_name="Group Member", local_date=today_str)
        outsider = register_user(sys_client, email="o@grp.vn", username="o_grp", full_name="Outsider", local_date=today_str)
        group = sys_client.post(
            "/api/groups",
            json={"name": "Thesis Team", "memberIds": [member["user"]["userId"]]},
            headers=auth_headers(leader["session"]["token"]),
        ).json()["group"]
        return leader, member, outsider, group

    def test_uc06_01_create_group_task_filters_non_member_assignees(self, sys_client, today_str):
        leader, member, outsider, group = self._setup_group(sys_client, today_str)
        due = (datetime.now(timezone.utc).date() + timedelta(days=7)).isoformat()

        resp = sys_client.post(
            f"/api/groups/{group['groupId']}/tasks",
            json={
                "title": "Write Chapter 1",
                "dueDate": due,
                "priority": "HIGH",
                "note": "Draft outline",
                "assignedTo": [member["user"]["userId"], outsider["user"]["userId"], member["user"]["userId"]],
            },
            headers=auth_headers(leader["session"]["token"]),
        )
        assert resp.status_code == 201
        task = resp.json()["task"]
        assert task["priority"] == "high"
        assert task["assignedTo"] == [member["user"]["userId"]]
        assert task["assignees"][0]["fullName"] == "Group Member"

    def test_uc06_02_create_group_task_with_default_due_date_and_all_members(self, sys_client, today_str):
        leader, member, _, group = self._setup_group(sys_client, today_str)
        resp = sys_client.post(
            f"/api/groups/{group['groupId']}/tasks",
            json={
                "title": "Team Sync",
                "assignedTo": [leader["user"]["userId"], member["user"]["userId"]],
            },
            headers=auth_headers(member["session"]["token"]),
        )
        assert resp.status_code == 201
        task = resp.json()["task"]
        assert task["dueDate"] == today_str
        assert len(task["assignees"]) == 2

    def test_uc06_03_create_group_task_invalid_title_priority_and_date(self, sys_client, today_str):
        leader, _, _, group = self._setup_group(sys_client, today_str)
        gid = group["groupId"]
        tok = leader["session"]["token"]

        assert sys_client.post(f"/api/groups/{gid}/tasks", json={"title": "  "}, headers=auth_headers(tok)).status_code == 400
        assert (
            sys_client.post(
                f"/api/groups/{gid}/tasks",
                json={"title": "Bad Prio", "priority": "urgent"},
                headers=auth_headers(tok),
            ).status_code
            == 400
        )
        assert (
            sys_client.post(
                f"/api/groups/{gid}/tasks",
                json={"title": "Bad Date", "dueDate": "31-12-2026"},
                headers=auth_headers(tok),
            ).status_code
            == 400
        )

    def test_uc06_04_non_member_blocked_on_all_group_task_endpoints(self, sys_client, today_str):
        leader, _, outsider, group = self._setup_group(sys_client, today_str)
        gid = group["groupId"]
        tid = sys_client.post(
            f"/api/groups/{gid}/tasks",
            json={"title": "Private Task"},
            headers=auth_headers(leader["session"]["token"]),
        ).json()["task"]["groupTaskId"]
        otok = outsider["session"]["token"]

        assert sys_client.get(f"/api/groups/{gid}/tasks", headers=auth_headers(otok)).status_code == 404
        assert sys_client.post(f"/api/groups/{gid}/tasks", json={"title": "Hack"}, headers=auth_headers(otok)).status_code == 404
        assert sys_client.patch(f"/api/groups/{gid}/tasks/{tid}/toggle", headers=auth_headers(otok)).status_code == 404
        assert sys_client.delete(f"/api/groups/{gid}/tasks/{tid}", headers=auth_headers(otok)).status_code == 404

    def test_uc06_05_toggle_and_delete_group_task_update_group_counts(self, sys_client, today_str):
        leader, member, _, group = self._setup_group(sys_client, today_str)
        gid = group["groupId"]
        ltok = leader["session"]["token"]

        t1 = sys_client.post(f"/api/groups/{gid}/tasks", json={"title": "Task 1"}, headers=auth_headers(ltok)).json()["task"]["groupTaskId"]
        t2 = sys_client.post(f"/api/groups/{gid}/tasks", json={"title": "Task 2"}, headers=auth_headers(ltok)).json()["task"]["groupTaskId"]

        detail1 = sys_client.get(f"/api/groups/{gid}", headers=auth_headers(ltok)).json()["group"]
        assert detail1["totalTaskCount"] == 2
        assert detail1["pendingTaskCount"] == 2

        tog = sys_client.patch(f"/api/groups/{gid}/tasks/{t1}/toggle", headers=auth_headers(member["session"]["token"]))
        assert tog.status_code == 200
        assert tog.json()["task"]["isCompleted"] is True

        detail2 = sys_client.get(f"/api/groups/{gid}", headers=auth_headers(ltok)).json()["group"]
        assert detail2["totalTaskCount"] == 2
        assert detail2["pendingTaskCount"] == 1

        assert sys_client.delete(f"/api/groups/{gid}/tasks/{t2}", headers=auth_headers(ltok)).status_code == 200
        detail3 = sys_client.get(f"/api/groups/{gid}", headers=auth_headers(ltok)).json()["group"]
        assert detail3["totalTaskCount"] == 1
        assert detail3["pendingTaskCount"] == 0
