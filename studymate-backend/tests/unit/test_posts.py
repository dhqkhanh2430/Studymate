from unittest.mock import MagicMock, patch

from routers import posts as posts_router


def _sample_post(author_id="user-123", group_id=None, comments=None, liked_by=None):
    return {
        "postId": "p1",
        "authorId": author_id,
        "authorName": "Phong",
        "authorInitials": "PH",
        "subjectId": "s1",
        "subjectName": "Data Structures",
        "title": "Binary Tree Notes",
        "content": "Summary of BST traversal.",
        "imagesBase64": [],
        "status": "PUBLISHED",
        "visibility": "PUBLIC",
        "groupId": group_id,
        "groupName": "DSA Team" if group_id else None,
        "likedByUserIds": liked_by or [],
        "comments": comments or [],
        "createdAt": "2026-12-19T08:00:00+00:00",
        "updatedAt": "2026-12-19T08:00:00+00:00",
    }


class TestPostsCRUD:
    def test_create_post_normal(self, client):
        with (
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "study_posts_col") as p_col,
        ):
            u_col.find_one.return_value = {"fullName": "Cao Phong"}
            resp = client.post(
                "/api/posts",
                json={
                    "subjectName": "Data Structures",
                    "title": "BST Guide",
                    "content": "Inorder gives sorted order.",
                    "status": "PUBLISHED",
                    "visibility": "PUBLIC",
                },
            )
        assert resp.status_code == 201
        assert resp.json()["post"]["authorInitials"] == "CP"
        p_col.insert_one.assert_called_once()

    def test_create_post_group_only_missing_group_id_400(self, client):
        resp = client.post(
            "/api/posts",
            json={
                "subjectName": "OS",
                "title": "Internal note",
                "content": "Check lab 2",
                "visibility": "GROUP",
            },
        )
        assert resp.status_code == 400

    def test_create_post_blank_title_400(self, client):
        resp = client.post(
            "/api/posts",
            json={"subjectName": "OS", "title": "   ", "content": "Hello"},
        )
        assert resp.status_code == 400

    def test_delete_post_not_owner_403(self, client):
        with patch.object(posts_router, "study_posts_col") as p_col:
            p_col.find_one.return_value = _sample_post(author_id="other-user")
            resp = client.delete("/api/posts/p1")
        assert resp.status_code == 403


class TestPostsInteractions:
    def test_toggle_like_adds_and_notifies(self, client):
        post_before = _sample_post(author_id="author-1", liked_by=[])
        post_after = _sample_post(author_id="author-1", liked_by=["user-123"])
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "notifications_col") as n_col,
        ):
            p_col.find_one.side_effect = [post_before, post_after]
            u_col.find_one.return_value = {"fullName": "Phong"}
            resp = client.post("/api/posts/p1/like")
        assert resp.status_code == 200
        assert resp.json()["post"]["likeCount"] == 1
        assert resp.json()["post"]["isLiked"] is True
        n_col.insert_one.assert_called_once()

    def test_add_reply_flattens_to_root_comment(self, client):
        existing_comments = [
            {
                "commentId": "c-root",
                "parentCommentId": None,
                "authorId": "other-1",
                "authorName": "David",
                "authorInitials": "DA",
                "content": "Root question",
                "createdAt": "2026-12-19T08:00:00+00:00",
            },
            {
                "commentId": "c-child",
                "parentCommentId": "c-root",
                "authorId": "other-2",
                "authorName": "Minh",
                "authorInitials": "MI",
                "content": "First reply",
                "createdAt": "2026-12-19T08:05:00+00:00",
            },
        ]
        post_doc = _sample_post(author_id="author-1", comments=existing_comments)
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "notifications_col") as n_col,
        ):
            p_col.find_one.return_value = post_doc
            u_col.find_one.return_value = {"fullName": "Phong"}
            resp = client.post(
                "/api/posts/p1/comments",
                json={
                    "content": "Agree with you",
                    "targetCommentId": "c-child",
                    "replyToAuthorName": "Minh",
                },
            )
        assert resp.status_code == 201
        pushed_comment = p_col.update_one.call_args[0][1]["$push"]["comments"]
        assert pushed_comment["parentCommentId"] == "c-root"
        assert pushed_comment["replyToAuthorName"] == "Minh"
        assert n_col.insert_one.call_count == 2

    def test_join_group_from_post_normal(self, client):
        post_doc = _sample_post(author_id="author-1", group_id="g1")
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "groups_col") as g_col,
            patch.object(posts_router, "group_members_col") as m_col,
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "notifications_col") as n_col,
        ):
            p_col.find_one.return_value = post_doc
            g_col.find_one.return_value = {"groupId": "g1", "name": "DSA Team"}
            m_col.find_one.side_effect = [None, {"groupId": "g1", "userId": "user-123"}]
            m_col.count_documents.return_value = 2
            u_col.find_one.return_value = {"fullName": "Phong"}
            resp = client.post("/api/posts/p1/join-group")
        assert resp.status_code == 200
        assert resp.json()["post"]["isGroupMember"] is True
        m_col.insert_one.assert_called_once()
        n_col.insert_one.assert_called_once()


class TestPostsReports:
    def test_report_own_post_returns_400(self, client):
        with patch.object(posts_router, "study_posts_col") as p_col:
            p_col.find_one.return_value = _sample_post(author_id="user-123")
            resp = client.post("/api/posts/p1/report", json={"reason": "Spam"})
        assert resp.status_code == 400

    def test_report_duplicate_pending_returns_409(self, client):
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "post_reports_col") as r_col,
        ):
            p_col.find_one.return_value = _sample_post(author_id="other-user")
            r_col.find_one.return_value = {"reportId": "r1", "status": "PENDING"}
            resp = client.post("/api/posts/p1/report", json={"reason": "Spam"})
        assert resp.status_code == 409

    def test_report_post_normal_201(self, client):
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "post_reports_col") as r_col,
            patch.object(posts_router, "users_col") as u_col,
        ):
            p_col.find_one.return_value = _sample_post(author_id="other-user")
            r_col.find_one.return_value = None
            u_col.find_one.return_value = {"fullName": "Phong"}
            resp = client.post(
                "/api/posts/p1/report",
                json={"reason": "Spam", "details": "Off-topic ad"},
            )
        assert resp.status_code == 201
        r_col.insert_one.assert_called_once()

    def test_resolve_report_remove_post(self, client):
        with (
            patch.object(posts_router, "post_reports_col") as r_col,
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "notifications_col") as n_col,
        ):
            r_col.find_one.return_value = {
                "reportId": "r1",
                "postId": "p1",
                "postAuthorId": "other-user",
                "postTitle": "Bad Post",
                "reason": "Spam",
            }
            u_col.find_one.return_value = {"fullName": "Admin"}
            resp = client.post(
                "/api/posts/reports/r1/resolve",
                json={"action": "REMOVE_POST", "adminNote": "Violated rules"},
            )
        assert resp.status_code == 200
        assert resp.json()["status"] == "REMOVED"
        p_col.delete_one.assert_called_once_with({"postId": "p1"})
        n_col.insert_one.assert_called_once()

    def test_resolve_report_invalid_action_400(self, client):
        with patch.object(posts_router, "post_reports_col") as r_col:
            r_col.find_one.return_value = {"reportId": "r1"}
            resp = client.post(
                "/api/posts/reports/r1/resolve",
                json={"action": "BAN_USER"},
            )
        assert resp.status_code == 400


class TestPostsExtendedCoverage:
    def test_helpers_and_my_groups(self, client):
        with (
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "group_members_col") as m_col,
            patch.object(posts_router, "groups_col") as g_col,
            patch.object(posts_router, "notifications_col") as n_col,
        ):
            u_col.find_one.return_value = None
            assert posts_router._get_author_display("missing") == ("Student", "ST")

            # Same recipient == actor skips notification
            posts_router._create_interaction_notification(
                "u1", "u1", "A", "AA", "POST_LIKE", "p1", "T", "msg"
            )
            n_col.insert_one.assert_not_called()

            # Push notification called and exception ignored
            with patch.object(posts_router, "send_push_to_user", side_effect=RuntimeError("push err")):
                posts_router._create_interaction_notification(
                    "u2", "u1", "A", "AA", "POST_LIKE", "p1", "T", "msg"
                )
            n_col.insert_one.assert_called_once()

            # my-groups empty and non-empty
            m_col.find.return_value = []
            assert client.get("/api/posts/my-groups").json()["groups"] == []

            m_col.find.return_value = [{"groupId": "g1"}]
            g_col.find.return_value = [{"groupId": "g1", "name": "DSA"}]
            m_col.count_documents.return_value = 3
            res = client.get("/api/posts/my-groups").json()["groups"]
            assert len(res) == 1
            assert res[0]["memberCount"] == 3

    def test_create_post_validations_and_group_checks(self, client):
        assert client.post(
            "/api/posts",
            json={"subjectName": "OS", "title": "T", "content": "C", "status": "BAD"},
        ).status_code == 400
        assert client.post(
            "/api/posts",
            json={"subjectName": "OS", "title": "T", "content": "C", "visibility": "SECRET"},
        ).status_code == 400

        with (
            patch.object(posts_router, "groups_col") as g_col,
            patch.object(posts_router, "group_members_col") as m_col,
        ):
            g_col.find_one.return_value = None
            assert client.post(
                "/api/posts",
                json={"subjectName": "OS", "title": "T", "content": "C", "visibility": "GROUP", "groupId": "g-miss"},
            ).status_code == 404

            g_col.find_one.return_value = {"groupId": "g1", "name": "Team"}
            m_col.find_one.return_value = None
            assert client.post(
                "/api/posts",
                json={"subjectName": "OS", "title": "T", "content": "C", "visibility": "GROUP", "groupId": "g1"},
            ).status_code == 403

    def test_list_study_posts_tabs_and_subject_filter(self, client):
        cursor = MagicMock()
        cursor.sort.return_value = cursor
        cursor.limit.return_value = [_sample_post()]
        with (
            patch.object(posts_router, "group_members_col") as m_col,
            patch.object(posts_router, "study_posts_col") as p_col,
        ):
            p_col.find.return_value = cursor
            p_col.count_documents.return_value = 1

            m_col.find.return_value = []
            assert client.get("/api/posts?tab=groups").json()["posts"] == []
            assert len(client.get("/api/posts?tab=mine&subject=Math").json()["posts"]) == 1
            assert len(client.get("/api/posts?tab=latest").json()["posts"]) == 1

            m_col.find.return_value = [{"groupId": "g1"}]
            assert len(client.get("/api/posts?tab=groups").json()["posts"]) == 1

    def test_reports_notifications_and_join_group_edge_cases(self, client):
        cursor = MagicMock()
        cursor.sort.return_value = cursor
        cursor.limit.return_value = [{"reportId": "r1"}]
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "post_reports_col") as r_col,
            patch.object(posts_router, "groups_col") as g_col,
            patch.object(posts_router, "group_members_col") as m_col,
            patch.object(posts_router, "users_col") as u_col,
            patch.object(posts_router, "notifications_col") as n_col,
        ):
            p_col.find_one.return_value = None
            assert client.post("/api/posts/missing/report", json={"reason": "Spam"}).status_code == 404
            p_col.find_one.return_value = _sample_post(author_id="other")
            r_col.find_one.return_value = None
            assert client.post("/api/posts/p1/report", json={"reason": "   "}).status_code == 400

            r_col.find.return_value = cursor
            r_col.count_documents.return_value = 1
            assert client.get("/api/posts/reports?status_filter=PENDING").status_code == 200
            assert client.get("/api/posts/reports?status_filter=RESOLVED").status_code == 200

            r_col.find_one.return_value = None
            assert client.post("/api/posts/reports/missing/resolve", json={"action": "DISMISS"}).status_code == 404
            r_col.find_one.return_value = {"reportId": "r1"}
            u_col.find_one.return_value = {"fullName": "Admin"}
            resp_dismiss = client.post("/api/posts/reports/r1/resolve", json={"action": "DISMISS"})
            assert resp_dismiss.status_code == 200
            assert resp_dismiss.json()["status"] == "DISMISSED"

            # join-group errors
            p_col.find_one.return_value = None
            assert client.post("/api/posts/missing/join-group").status_code == 404
            p_col.find_one.return_value = _sample_post(group_id=None)
            assert client.post("/api/posts/p1/join-group").status_code == 400
            p_col.find_one.return_value = _sample_post(group_id="g1")
            g_col.find_one.return_value = None
            assert client.post("/api/posts/p1/join-group").status_code == 404
            g_col.find_one.return_value = {"groupId": "g1", "name": "DSA"}
            m_col.find_one.return_value = {"groupId": "g1", "userId": "user-123"}
            m_col.count_documents.return_value = 1
            assert client.post("/api/posts/p1/join-group").status_code == 200

            # notifications list & mark read
            n_col.find.return_value = cursor
            n_col.count_documents.return_value = 2
            n_col.update_many.return_value = MagicMock(modified_count=1)
            assert client.get("/api/posts/notifications").json()["unreadCount"] == 2
            assert client.post("/api/posts/notifications/read?notificationId=n1").json()["updatedCount"] == 1

    def test_update_delete_like_and_comment_edge_cases(self, client):
        with (
            patch.object(posts_router, "study_posts_col") as p_col,
            patch.object(posts_router, "post_reports_col") as r_col,
            patch.object(posts_router, "users_col") as u_col,
        ):
            p_col.find_one.return_value = None
            assert client.put("/api/posts/missing", json={"title": "New"}).status_code == 404
            assert client.delete("/api/posts/missing").status_code == 404
            assert client.post("/api/posts/missing/like").status_code == 404
            assert client.post("/api/posts/missing/comments", json={"content": "Hi"}).status_code == 404

            p_col.find_one.return_value = _sample_post(author_id="other")
            assert client.put("/api/posts/p1", json={"title": "New"}).status_code == 403

            p_col.find_one.return_value = _sample_post(author_id="user-123")
            assert client.put("/api/posts/p1", json={"subjectName": "   "}).status_code == 400
            assert client.put("/api/posts/p1", json={"title": "   "}).status_code == 400
            assert client.put("/api/posts/p1", json={"content": "   "}).status_code == 400
            assert client.put("/api/posts/p1", json={"status": "BAD"}).status_code == 400
            assert client.put("/api/posts/p1", json={"visibility": "BAD"}).status_code == 400

            resp_upd = client.put(
                "/api/posts/p1",
                json={
                    "subjectId": "s2",
                    "subjectName": "OS",
                    "title": "Updated",
                    "content": "Updated content",
                    "imagesBase64": ["img1"],
                    "status": "DRAFT",
                    "visibility": "PUBLIC",
                },
            )
            assert resp_upd.status_code == 200
            p_col.update_one.assert_called()

            # Owner delete
            resp_del = client.delete("/api/posts/p1")
            assert resp_del.status_code == 200
            r_col.delete_many.assert_called_once_with({"postId": "p1"})

            # Unlike branch
            p_col.find_one.side_effect = [
                _sample_post(liked_by=["user-123"]),
                _sample_post(liked_by=[]),
            ]
            assert client.post("/api/posts/p1/like").json()["post"]["isLiked"] is False

            # Blank comment
            p_col.find_one.side_effect = None
            p_col.find_one.return_value = _sample_post()
            assert client.post("/api/posts/p1/comments", json={"content": "   "}).status_code == 400

            # Normal top-level comment
            u_col.find_one.return_value = {"fullName": "Duong"}
            assert client.post("/api/posts/p1/comments", json={"content": "Nice post!"}).status_code == 201