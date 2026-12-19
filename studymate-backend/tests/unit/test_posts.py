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