import uuid
from datetime import datetime, timezone
from typing import List, Optional

from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field

from database import (
    get_current_user_id,
    group_members_col,
    groups_col,
    notifications_col,
    post_reports_col,
    study_posts_col,
    users_col,
)

try:
    from firebase_service import send_push_to_user
except Exception:
    send_push_to_user = None

router = APIRouter(prefix="/api/posts", tags=["Study Posts"])

VALID_POST_STATUS = {"PUBLISHED", "DRAFT"}
VALID_VISIBILITY = {"PUBLIC", "GROUP"}
VALID_RESOLVE_ACTIONS = {"DISMISS", "REMOVE_POST"}
POST_NOTIF_TYPES = [
    "POST_LIKE",
    "POST_COMMENT",
    "COMMENT_REPLY",
    "GROUP_POST_JOIN",
    "POST_REMOVED",
]


class StudyPostCreateRequest(BaseModel):
    subjectId: Optional[str] = None
    subjectName: str = Field(..., min_length=1, max_length=100)
    title: str = Field(..., min_length=1, max_length=150)
    content: str = Field(..., min_length=1, max_length=500)
    imagesBase64: List[str] = Field(default_factory=list, max_length=3)
    status: str = Field(default="PUBLISHED")
    visibility: str = Field(default="PUBLIC")  # PUBLIC | GROUP
    groupId: Optional[str] = None


class StudyPostUpdateRequest(BaseModel):
    subjectId: Optional[str] = None
    subjectName: Optional[str] = Field(default=None, min_length=1, max_length=100)
    title: Optional[str] = Field(default=None, min_length=1, max_length=150)
    content: Optional[str] = Field(default=None, min_length=1, max_length=500)
    imagesBase64: Optional[List[str]] = Field(default=None, max_length=3)
    status: Optional[str] = None
    visibility: Optional[str] = None
    groupId: Optional[str] = None


class PostCommentCreateRequest(BaseModel):
    content: str = Field(..., min_length=1, max_length=300)
    parentCommentId: Optional[str] = None
    targetCommentId: Optional[str] = None
    replyToAuthorName: Optional[str] = None


class PostReportCreateRequest(BaseModel):
    reason: str = Field(..., min_length=1, max_length=100)
    details: Optional[str] = Field(default="", max_length=300)


class PostReportResolveRequest(BaseModel):
    action: str = Field(...)  # DISMISS | REMOVE_POST
    adminNote: Optional[str] = Field(default="", max_length=300)


def _get_author_display(user_id: str) -> tuple[str, str]:
    user = users_col.find_one({"userId": user_id}, {"fullName": 1, "username": 1})
    if not user:
        return "Student", "ST"
    name = (user.get("fullName") or user.get("username") or "Student").strip()
    parts = [p for p in name.split(" ") if p]
    initials = "".join(p[0].upper() for p in parts[:2]) if parts else "ST"
    return name, initials


def _get_user_group_ids(user_id: str) -> list[str]:
    memberships = list(group_members_col.find({"userId": user_id}, {"groupId": 1}))
    return [m["groupId"] for m in memberships if m.get("groupId")]


def _validate_and_resolve_group(
    user_id: str,
    visibility: str,
    group_id: Optional[str],
) -> tuple[Optional[str], Optional[str]]:
    clean_gid = (group_id or "").strip()
    if visibility == "GROUP" and not clean_gid:
        raise HTTPException(
            status_code=400,
            detail="Please select a study group for group-only posts",
        )
    if not clean_gid:
        return None, None

    group_doc = groups_col.find_one({"groupId": clean_gid})
    if not group_doc:
        raise HTTPException(status_code=404, detail="Selected study group not found")

    is_member = group_members_col.find_one({"groupId": clean_gid, "userId": user_id})
    if not is_member:
        raise HTTPException(
            status_code=403,
            detail="You must be a member of the group to link it to a post",
        )
    return clean_gid, group_doc.get("name", "Study Group")


def _create_interaction_notification(
    recipient_id: Optional[str],
    actor_id: str,
    actor_name: str,
    actor_initials: str,
    notif_type: str,
    post_id: str,
    post_title: str,
    message: str,
    preview_text: str = "",
):
    if not recipient_id or recipient_id == actor_id:
        return

    now_iso = datetime.now(timezone.utc).isoformat()
    doc = {
        "notificationId": str(uuid.uuid4()),
        "userId": recipient_id,
        "type": notif_type,
        "actorId": actor_id,
        "actorName": actor_name,
        "actorInitials": actor_initials,
        "postId": post_id,
        "postTitle": post_title,
        "message": message,
        "previewText": preview_text[:120],
        "isRead": False,
        "createdAt": now_iso,
    }
    notifications_col.insert_one(doc.copy())

    if send_push_to_user is not None:
        try:
            send_push_to_user(
                user_id=recipient_id,
                title="StudyMate Community",
                body=message,
                data={"postId": post_id, "type": notif_type},
            )
        except Exception:
            pass


def _serialize_post(doc: dict, current_user_id: str, user_group_ids: Optional[set[str]] = None) -> dict:
    liked_users = doc.get("likedByUserIds") or []
    raw_comments = doc.get("comments") or []
    serialized_comments = [
        {
            "commentId": c.get("commentId", ""),
            "parentCommentId": c.get("parentCommentId"),
            "replyToAuthorName": c.get("replyToAuthorName"),
            "authorId": c.get("authorId", ""),
            "authorName": c.get("authorName", "Student"),
            "authorInitials": c.get("authorInitials", "ST"),
            "content": c.get("content", ""),
            "createdAt": c.get("createdAt", ""),
        }
        for c in raw_comments
    ]

    group_id = doc.get("groupId")
    group_name = doc.get("groupName")
    group_member_count = 0
    is_group_member = False

    if group_id:
        group_doc = groups_col.find_one({"groupId": group_id}, {"name": 1})
        if group_doc:
            group_name = group_doc.get("name", group_name or "Study Group")
        group_member_count = group_members_col.count_documents({"groupId": group_id})
        if user_group_ids is not None:
            is_group_member = group_id in user_group_ids
        else:
            is_group_member = (
                group_members_col.find_one({"groupId": group_id, "userId": current_user_id})
                is not None
            )

    return {
        "postId": doc["postId"],
        "authorId": doc.get("authorId", ""),
        "authorName": doc.get("authorName", "Student"),
        "authorInitials": doc.get("authorInitials", "ST"),
        "subjectId": doc.get("subjectId"),
        "subjectName": doc.get("subjectName", "General"),
        "title": doc.get("title", ""),
        "content": doc.get("content", ""),
        "imagesBase64": doc.get("imagesBase64") or [],
        "status": doc.get("status", "PUBLISHED"),
        "visibility": doc.get("visibility", "PUBLIC"),
        "groupId": group_id,
        "groupName": group_name,
        "groupMemberCount": group_member_count,
        "isGroupMember": is_group_member,
        "likeCount": len(liked_users),
        "isLiked": current_user_id in liked_users,
        "commentCount": len(serialized_comments),
        "comments": serialized_comments,
        "isOwner": doc.get("authorId") == current_user_id,
        "createdAt": doc.get("createdAt", ""),
        "updatedAt": doc.get("updatedAt", doc.get("createdAt", "")),
    }


@router.get("/my-groups")
def list_user_groups_for_post(user_id: str = Depends(get_current_user_id)):
    group_ids = _get_user_group_ids(user_id)
    if not group_ids:
        return {"groups": []}

    groups = list(groups_col.find({"groupId": {"$in": group_ids}}, {"_id": 0}))
    result = []
    for g in groups:
        gid = g["groupId"]
        member_count = group_members_col.count_documents({"groupId": gid})
        result.append(
            {
                "groupId": gid,
                "name": g.get("name", "Study Group"),
                "description": g.get("description", ""),
                "memberCount": member_count,
            }
        )
    return {"groups": result}


@router.post("", status_code=status.HTTP_201_CREATED)
def create_study_post(
    payload: StudyPostCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    clean_status = payload.status.strip().upper()
    if clean_status not in VALID_POST_STATUS:
        raise HTTPException(status_code=400, detail="status must be PUBLISHED or DRAFT")

    clean_visibility = payload.visibility.strip().upper()
    if clean_visibility not in VALID_VISIBILITY:
        raise HTTPException(status_code=400, detail="visibility must be PUBLIC or GROUP")

    clean_title = payload.title.strip()
    clean_content = payload.content.strip()
    clean_subject = payload.subjectName.strip()
    if not clean_title or not clean_content or not clean_subject:
        raise HTTPException(status_code=400, detail="Title, content, and subject cannot be blank")

    resolved_gid, resolved_gname = _validate_and_resolve_group(
        user_id=user_id,
        visibility=clean_visibility,
        group_id=payload.groupId,
    )

    clean_images = [img.strip() for img in payload.imagesBase64 if img and img.strip()][:3]
    author_name, author_initials = _get_author_display(user_id)
    now_iso = datetime.now(timezone.utc).isoformat()

    doc = {
        "postId": str(uuid.uuid4()),
        "authorId": user_id,
        "authorName": author_name,
        "authorInitials": author_initials,
        "subjectId": payload.subjectId.strip() if payload.subjectId else None,
        "subjectName": clean_subject,
        "title": clean_title,
        "content": clean_content,
        "imagesBase64": clean_images,
        "status": clean_status,
        "visibility": clean_visibility,
        "groupId": resolved_gid,
        "groupName": resolved_gname,
        "likedByUserIds": [],
        "comments": [],
        "createdAt": now_iso,
        "updatedAt": now_iso,
    }
    study_posts_col.insert_one(doc.copy())

    return {
        "message": "Post published" if clean_status == "PUBLISHED" else "Draft saved",
        "post": _serialize_post(doc, user_id),
    }


@router.get("")
def list_study_posts(
    tab: str = Query(default="latest"),  # latest | groups | mine
    subject: Optional[str] = Query(default=None),
    limit: int = Query(default=40, ge=1, le=100),
    user_id: str = Depends(get_current_user_id),
):
    clean_tab = tab.strip().lower()
    user_group_ids = _get_user_group_ids(user_id)
    user_group_set = set(user_group_ids)
    query: dict = {}

    if clean_tab == "mine":
        query["authorId"] = user_id
    elif clean_tab == "groups":
        query["status"] = "PUBLISHED"
        if not user_group_ids:
            my_posts_count = study_posts_col.count_documents({"authorId": user_id})
            return {
                "myPostsCount": my_posts_count,
                "myGroupPostsCount": 0,
                "posts": [],
            }
        query["groupId"] = {"$in": user_group_ids}
    else:
        query["status"] = "PUBLISHED"
        query["$or"] = [
            {"visibility": "PUBLIC"},
            {"visibility": {"$exists": False}},
            {"visibility": None},
        ]

    if subject and subject.strip() and subject.strip().lower() != "all subjects":
        query["subjectName"] = subject.strip()

    docs = list(study_posts_col.find(query).sort("createdAt", -1).limit(limit))
    my_posts_count = study_posts_col.count_documents({"authorId": user_id})
    my_group_posts_count = (
        study_posts_col.count_documents({"status": "PUBLISHED", "groupId": {"$in": user_group_ids}})
        if user_group_ids
        else 0
    )

    return {
        "myPostsCount": my_posts_count,
        "myGroupPostsCount": my_group_posts_count,
        "posts": [_serialize_post(d, user_id, user_group_set) for d in docs],
    }


@router.post("/{post_id}/report", status_code=status.HTTP_201_CREATED)
def report_study_post(
    post_id: str,
    payload: PostReportCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    post_doc = study_posts_col.find_one({"postId": post_id})
    if not post_doc:
        raise HTTPException(status_code=404, detail="Post not found")

    if post_doc.get("authorId") == user_id:
        raise HTTPException(status_code=400, detail="You cannot report your own post")

    existing_pending = post_reports_col.find_one(
        {"postId": post_id, "reporterId": user_id, "status": "PENDING"}
    )
    if existing_pending:
        raise HTTPException(
            status_code=409,
            detail="You have already reported this post. An admin is reviewing it.",
        )

    clean_reason = payload.reason.strip()
    if not clean_reason:
        raise HTTPException(status_code=400, detail="Report reason is required")

    reporter_name, reporter_initials = _get_author_display(user_id)
    now_iso = datetime.now(timezone.utc).isoformat()

    report_doc = {
        "reportId": str(uuid.uuid4()),
        "postId": post_id,
        "postTitle": post_doc.get("title", "Untitled post"),
        "postContent": post_doc.get("content", ""),
        "postSubjectName": post_doc.get("subjectName", "General"),
        "postAuthorId": post_doc.get("authorId", ""),
        "postAuthorName": post_doc.get("authorName", "Student"),
        "reporterId": user_id,
        "reporterName": reporter_name,
        "reporterInitials": reporter_initials,
        "reason": clean_reason,
        "details": (payload.details or "").strip(),
        "status": "PENDING",  # PENDING | DISMISSED | REMOVED
        "adminNote": "",
        "resolvedBy": None,
        "createdAt": now_iso,
        "resolvedAt": None,
    }
    post_reports_col.insert_one(report_doc.copy())

    return {
        "message": "Report submitted to admin",
        "reportId": report_doc["reportId"],
    }


@router.get("/reports")
def list_post_reports(
    status_filter: str = Query(default="ALL"),  # ALL | PENDING | RESOLVED
    limit: int = Query(default=50, ge=1, le=100),
    user_id: str = Depends(get_current_user_id),
):
    clean_filter = status_filter.strip().upper()
    query: dict = {}
    if clean_filter == "PENDING":
        query["status"] = "PENDING"
    elif clean_filter == "RESOLVED":
        query["status"] = {"$in": ["DISMISSED", "REMOVED"]}

    docs = list(post_reports_col.find(query, {"_id": 0}).sort("createdAt", -1).limit(limit))
    pending_count = post_reports_col.count_documents({"status": "PENDING"})

    return {
        "pendingCount": pending_count,
        "reports": docs,
    }


@router.post("/reports/{report_id}/resolve")
def resolve_post_report(
    report_id: str,
    payload: PostReportResolveRequest,
    user_id: str = Depends(get_current_user_id),
):
    report_doc = post_reports_col.find_one({"reportId": report_id})
    if not report_doc:
        raise HTTPException(status_code=404, detail="Report not found")

    action = payload.action.strip().upper()
    if action not in VALID_RESOLVE_ACTIONS:
        raise HTTPException(status_code=400, detail="action must be DISMISS or REMOVE_POST")

    admin_name, admin_initials = _get_author_display(user_id)
    now_iso = datetime.now(timezone.utc).isoformat()
    clean_note = (payload.adminNote or "").strip()

    if action == "REMOVE_POST":
        target_post_id = report_doc.get("postId")
        post_author_id = report_doc.get("postAuthorId")
        post_title = report_doc.get("postTitle", "your post")

        if target_post_id:
            study_posts_col.delete_one({"postId": target_post_id})
            post_reports_col.update_many(
                {"postId": target_post_id, "status": "PENDING"},
                {
                    "$set": {
                        "status": "REMOVED",
                        "adminNote": clean_note,
                        "resolvedBy": admin_name,
                        "resolvedAt": now_iso,
                    }
                },
            )

        reason_label = report_doc.get("reason", "Community guidelines violation")
        note_suffix = f" ({clean_note})" if clean_note else ""
        _create_interaction_notification(
            recipient_id=post_author_id,
            actor_id=user_id,
            actor_name="StudyMate Admin",
            actor_initials="AD",
            notif_type="POST_REMOVED",
            post_id=target_post_id or "",
            post_title=post_title,
            message=f"Your post \"{post_title}\" was removed due to: {reason_label}{note_suffix}",
        )
        new_status = "REMOVED"
    else:
        post_reports_col.update_one(
            {"reportId": report_id},
            {
                "$set": {
                    "status": "DISMISSED",
                    "adminNote": clean_note,
                    "resolvedBy": admin_name,
                    "resolvedAt": now_iso,
                }
            },
        )
        new_status = "DISMISSED"

    return {
        "message": "Post removed" if new_status == "REMOVED" else "Report dismissed",
        "reportId": report_id,
        "status": new_status,
    }


@router.post("/{post_id}/join-group")
def join_group_from_post(
    post_id: str,
    user_id: str = Depends(get_current_user_id),
):
    existing_post = study_posts_col.find_one({"postId": post_id})
    if not existing_post:
        raise HTTPException(status_code=404, detail="Post not found")

    group_id = existing_post.get("groupId")
    if not group_id:
        raise HTTPException(status_code=400, detail="This post does not have an attached study group")

    group_doc = groups_col.find_one({"groupId": group_id})
    if not group_doc:
        raise HTTPException(status_code=404, detail="Study group no longer exists")

    already_member = group_members_col.find_one({"groupId": group_id, "userId": user_id})
    if not already_member:
        now_iso = datetime.now(timezone.utc).isoformat()
        group_members_col.insert_one(
            {
                "groupId": group_id,
                "userId": user_id,
                "role": "MEMBER",
                "joinedAt": now_iso,
            }
        )
        actor_name, actor_initials = _get_author_display(user_id)
        group_name = group_doc.get("name", "Study Group")
        post_title = existing_post.get("title", "your post")
        _create_interaction_notification(
            recipient_id=existing_post.get("authorId"),
            actor_id=user_id,
            actor_name=actor_name,
            actor_initials=actor_initials,
            notif_type="GROUP_POST_JOIN",
            post_id=post_id,
            post_title=post_title,
            message=f"{actor_name} joined \"{group_name}\" from your post",
        )

    return {
        "message": f"Joined {group_doc.get('name', 'Study Group')}",
        "post": _serialize_post(existing_post, user_id),
    }


@router.get("/notifications")
def list_post_notifications(
    limit: int = Query(default=30, ge=1, le=100),
    user_id: str = Depends(get_current_user_id),
):
    query = {"userId": user_id, "type": {"$in": POST_NOTIF_TYPES}}
    unread_count = notifications_col.count_documents({**query, "isRead": False})
    docs = list(notifications_col.find(query, {"_id": 0}).sort("createdAt", -1).limit(limit))
    return {
        "unreadCount": unread_count,
        "notifications": docs,
    }


@router.post("/notifications/read")
def mark_post_notifications_read(
    notificationId: Optional[str] = Query(default=None),
    user_id: str = Depends(get_current_user_id),
):
    query: dict = {"userId": user_id, "type": {"$in": POST_NOTIF_TYPES}, "isRead": False}
    if notificationId and notificationId.strip():
        query["notificationId"] = notificationId.strip()

    res = notifications_col.update_many(query, {"$set": {"isRead": True}})
    return {"updatedCount": res.modified_count}


@router.put("/{post_id}")
def update_study_post(
    post_id: str,
    payload: StudyPostUpdateRequest,
    user_id: str = Depends(get_current_user_id),
):
    existing = study_posts_col.find_one({"postId": post_id})
    if not existing:
        raise HTTPException(status_code=404, detail="Post not found")
    if existing.get("authorId") != user_id:
        raise HTTPException(status_code=403, detail="You can only edit your own posts")

    updates: dict = {"updatedAt": datetime.now(timezone.utc).isoformat()}
    if payload.subjectId is not None:
        updates["subjectId"] = payload.subjectId.strip() or None
    if payload.subjectName is not None:
        clean_subj = payload.subjectName.strip()
        if not clean_subj:
            raise HTTPException(status_code=400, detail="Subject cannot be blank")
        updates["subjectName"] = clean_subj
    if payload.title is not None:
        clean_title = payload.title.strip()
        if not clean_title:
            raise HTTPException(status_code=400, detail="Title cannot be blank")
        updates["title"] = clean_title
    if payload.content is not None:
        clean_content = payload.content.strip()
        if not clean_content:
            raise HTTPException(status_code=400, detail="Content cannot be blank")
        updates["content"] = clean_content
    if payload.imagesBase64 is not None:
        updates["imagesBase64"] = [img.strip() for img in payload.imagesBase64 if img and img.strip()][:3]
    if payload.status is not None:
        clean_status = payload.status.strip().upper()
        if clean_status not in VALID_POST_STATUS:
            raise HTTPException(status_code=400, detail="status must be PUBLISHED or DRAFT")
        updates["status"] = clean_status

    next_visibility = (
        payload.visibility.strip().upper()
        if payload.visibility is not None
        else existing.get("visibility", "PUBLIC")
    )
    if next_visibility not in VALID_VISIBILITY:
        raise HTTPException(status_code=400, detail="visibility must be PUBLIC or GROUP")

    next_group_id = payload.groupId if payload.groupId is not None else existing.get("groupId")
    resolved_gid, resolved_gname = _validate_and_resolve_group(
        user_id=user_id,
        visibility=next_visibility,
        group_id=next_group_id,
    )
    updates["visibility"] = next_visibility
    updates["groupId"] = resolved_gid
    updates["groupName"] = resolved_gname

    study_posts_col.update_one({"postId": post_id}, {"$set": updates})
    updated_doc = study_posts_col.find_one({"postId": post_id})
    return {
        "message": "Post updated",
        "post": _serialize_post(updated_doc, user_id),
    }


@router.delete("/{post_id}")
def delete_study_post(
    post_id: str,
    user_id: str = Depends(get_current_user_id),
):
    existing = study_posts_col.find_one({"postId": post_id})
    if not existing:
        raise HTTPException(status_code=404, detail="Post not found")
    if existing.get("authorId") != user_id:
        raise HTTPException(status_code=403, detail="You can only delete your own posts")

    study_posts_col.delete_one({"postId": post_id})
    post_reports_col.delete_many({"postId": post_id})
    return {"message": "Post deleted", "postId": post_id}


@router.post("/{post_id}/like")
def toggle_like_post(
    post_id: str,
    user_id: str = Depends(get_current_user_id),
):
    existing = study_posts_col.find_one({"postId": post_id})
    if not existing:
        raise HTTPException(status_code=404, detail="Post not found")

    liked_users = existing.get("likedByUserIds") or []
    if user_id in liked_users:
        study_posts_col.update_one({"postId": post_id}, {"$pull": {"likedByUserIds": user_id}})
    else:
        study_posts_col.update_one({"postId": post_id}, {"$addToSet": {"likedByUserIds": user_id}})
        actor_name, actor_initials = _get_author_display(user_id)
        post_title = existing.get("title", "your post")
        _create_interaction_notification(
            recipient_id=existing.get("authorId"),
            actor_id=user_id,
            actor_name=actor_name,
            actor_initials=actor_initials,
            notif_type="POST_LIKE",
            post_id=post_id,
            post_title=post_title,
            message=f"{actor_name} liked your post \"{post_title}\"",
        )

    updated_doc = study_posts_col.find_one({"postId": post_id})
    return {
        "message": "Like toggled",
        "post": _serialize_post(updated_doc, user_id),
    }


@router.post("/{post_id}/comments", status_code=status.HTTP_201_CREATED)
def add_post_comment(
    post_id: str,
    payload: PostCommentCreateRequest,
    user_id: str = Depends(get_current_user_id),
):
    existing = study_posts_col.find_one({"postId": post_id})
    if not existing:
        raise HTTPException(status_code=404, detail="Post not found")

    clean_text = payload.content.strip()
    if not clean_text:
        raise HTTPException(status_code=400, detail="Comment cannot be blank")

    existing_comments = existing.get("comments") or []
    resolved_parent_id: Optional[str] = None
    target_comment_author_id: Optional[str] = None

    lookup_id = (payload.targetCommentId or payload.parentCommentId or "").strip()
    if lookup_id:
        target_doc = next((c for c in existing_comments if c.get("commentId") == lookup_id), None)
        if target_doc:
            target_comment_author_id = target_doc.get("authorId")
            resolved_parent_id = target_doc.get("parentCommentId") or target_doc.get("commentId")

    clean_reply_to = (
        payload.replyToAuthorName.strip()
        if resolved_parent_id and payload.replyToAuthorName and payload.replyToAuthorName.strip()
        else None
    )

    actor_name, actor_initials = _get_author_display(user_id)
    comment_doc = {
        "commentId": str(uuid.uuid4()),
        "parentCommentId": resolved_parent_id,
        "replyToAuthorName": clean_reply_to,
        "authorId": user_id,
        "authorName": actor_name,
        "authorInitials": actor_initials,
        "content": clean_text,
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }

    study_posts_col.update_one(
        {"postId": post_id},
        {"$push": {"comments": comment_doc}},
    )

    post_author_id = existing.get("authorId")
    post_title = existing.get("title", "your post")

    if post_author_id and post_author_id != user_id:
        _create_interaction_notification(
            recipient_id=post_author_id,
            actor_id=user_id,
            actor_name=actor_name,
            actor_initials=actor_initials,
            notif_type="POST_COMMENT",
            post_id=post_id,
            post_title=post_title,
            message=f"{actor_name} commented on \"{post_title}\"",
            preview_text=clean_text,
        )

    if (
        target_comment_author_id
        and target_comment_author_id != user_id
        and target_comment_author_id != post_author_id
    ):
        _create_interaction_notification(
            recipient_id=target_comment_author_id,
            actor_id=user_id,
            actor_name=actor_name,
            actor_initials=actor_initials,
            notif_type="COMMENT_REPLY",
            post_id=post_id,
            post_title=post_title,
            message=f"{actor_name} replied to your comment on \"{post_title}\"",
            preview_text=clean_text,
        )

    updated_doc = study_posts_col.find_one({"postId": post_id})
    return {
        "message": "Comment added",
        "post": _serialize_post(updated_doc, user_id),
    }