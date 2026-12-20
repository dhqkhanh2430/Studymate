from datetime import date, timedelta

import pytest


def _registration_payload(**overrides):
    payload = {
        "email": "new.student@example.com",
        "username": "newstudent",
        "password": "Password123",
        "fullName": "New Student",
        "localDate": date.today().isoformat(),
    }
    payload.update(overrides)
    return payload


def _create_subject(api_state, subject_id="subject-1"):
    api_state["collections"]["subjects_col"].insert_one(
        {
            "subjectId": subject_id,
            "userId": api_state["user_id"],
            "name": "Biology",
            "colorHex": "#4F46E5",
        }
    )
    return subject_id


def _create_group(api_state, group_id="group-1"):
    collections = api_state["collections"]
    api_state["seed_user"]()
    api_state["seed_user"](
        user_id="member-2",
        email="member@example.com",
        username="member",
    )
    group = {
        "groupId": group_id,
        "name": "Study Group",
        "inviteCode": "ABC123",
        "leaderId": api_state["user_id"],
        "createdAt": "2026-01-01T00:00:00+00:00",
    }
    collections["groups_col"].insert_one(group)
    collections["group_members_col"].insert_many(
        [
            {"groupId": group_id, "userId": api_state["user_id"], "role": "LEADER"},
            {"groupId": group_id, "userId": "member-2", "role": "MEMBER"},
        ]
    )
    return group_id


@pytest.mark.parametrize(
    ("scenario", "payload", "expected_status"),
    [
        ("UC01-01-valid-registration", _registration_payload(), 201),
        ("UC01-02-invalid-email", _registration_payload(email="not-an-email"), 422),
        (
            "UC01-03-password-under-eight-characters",
            _registration_payload(password="Pass123"),
            422,
        ),
        ("UC01-04-missing-username", _registration_payload(username=None), 422),
        ("UC01-05-duplicate-email", _registration_payload(), 409),
    ],
)
def test_uc01_user_registration(api_state, scenario, payload, expected_status):
    del scenario
    if payload["email"] == "new.student@example.com" and expected_status == 409:
        api_state["seed_user"](email=payload["email"], username="existing")

    response = api_state["client"].post("/api/auth/register", json=payload)

    assert response.status_code == expected_status
    if expected_status == 201:
        result = response.json()
        assert result["user"]["email"] == payload["email"].lower()
        assert "passwordHash" not in result["user"]
        assert result["session"]["token"]


@pytest.mark.parametrize(
    ("scenario", "identifier", "password", "verified", "expected_status"),
    [
        ("UC02-01-login-by-email", "student@example.com", "Password123", True, 200),
        ("UC02-02-login-by-username", "student", "Password123", True, 200),
        ("UC02-03-invalid-password", "student@example.com", "wrong", True, 401),
        ("UC02-04-unknown-user", "missing", "Password123", True, 401),
        ("UC02-05-unverified-account", "student@example.com", "Password123", False, 403),
    ],
)
def test_uc02_user_login(
    api_state, scenario, identifier, password, verified, expected_status
):
    del scenario
    api_state["seed_user"](verified=verified)

    response = api_state["client"].post(
        "/api/auth/login",
        json={
            "identifier": identifier,
            "password": password,
            "localDate": date.today().isoformat(),
        },
    )

    assert response.status_code == expected_status
    if response.status_code == 200:
        assert response.json()["session"]["token"]


@pytest.mark.parametrize(
    ("scenario", "payload", "expected_status"),
    [
        (
            "UC03-01-create-subject",
            {"name": " Biology ", "description": "Cell study"},
            201,
        ),
        ("UC03-02-blank-name", {"name": "   "}, 400),
        ("UC03-03-duplicate-name-case-insensitive", {"name": "biology"}, 409),
        ("UC03-04-invalid-color", {"name": "Chemistry", "colorHex": "blue"}, 422),
        ("UC03-05-notes-over-three-hundred-characters", {"name": "Chemistry", "description": "x" * 301}, 422),
    ],
)
def test_uc03_subject_creation(api_state, scenario, payload, expected_status):
    del scenario
    if expected_status == 409:
        _create_subject(api_state)

    response = api_state["client"].post("/api/subjects", json=payload)

    assert response.status_code == expected_status
    if expected_status == 201:
        assert response.json()["subject"]["name"] == "Biology"


@pytest.mark.parametrize(
    ("scenario", "payload", "expected_status"),
    [
        (
            "UC04-01-create-subject-task",
            {
                "subjectId": "subject-1",
                "title": "Read chapter 1",
                "dueDate": (date.today() + timedelta(days=30)).isoformat(),
            },
            201,
        ),
        (
            "UC04-02-missing-task-title",
            {"subjectId": "subject-1", "dueDate": "2027-01-01"},
            422,
        ),
        (
            "UC04-03-blank-task-title",
            {"subjectId": "subject-1", "title": "  ", "dueDate": "2027-01-01"},
            400,
        ),
        (
            "UC04-04-invalid-due-date",
            {"subjectId": "subject-1", "title": "Read chapter", "dueDate": "2027/01/01"},
            400,
        ),
        (
            "UC04-05-nonexistent-subject",
            {"subjectId": "missing", "title": "Read chapter", "dueDate": "2027-01-01"},
            404,
        ),
    ],
)
def test_uc04_subject_task_assignment(api_state, scenario, payload, expected_status):
    del scenario
    if payload["subjectId"] == "subject-1":
        _create_subject(api_state)

    response = api_state["client"].post("/api/tasks", json=payload)

    assert response.status_code == expected_status
    if expected_status == 201:
        assert response.json()["task"]["title"] == "Read chapter 1"
        assert response.json()["task"]["priority"] == "medium"


@pytest.mark.parametrize(
    ("scenario", "payload", "expected_status"),
    [
        ("UC05-01-create-group", {"name": "Biology team"}, 201),
        ("UC05-02-blank-group-name", {"name": "  "}, 400),
        ("UC05-03-invalid-subject", {"name": "Biology team", "subjectId": "missing"}, 404),
        (
            "UC05-04-add-valid-member",
            {"name": "Biology team", "memberIds": ["member-2", "missing"]},
            201,
        ),
        (
            "UC05-05-deduplicate-member-ids",
            {"name": "Biology team", "memberIds": ["member-2", "member-2"]},
            201,
        ),
    ],
)
def test_uc05_group_creation(api_state, scenario, payload, expected_status):
    del scenario
    api_state["seed_user"]()
    api_state["seed_user"](
        user_id="member-2",
        email="member@example.com",
        username="member",
    )

    response = api_state["client"].post("/api/groups", json=payload)

    assert response.status_code == expected_status
    if expected_status == 201:
        group = response.json()["group"]
        assert group["role"] == "LEADER"
        if payload.get("memberIds"):
            assert group["memberCount"] == 2


@pytest.mark.parametrize(
    ("scenario", "payload", "expected_status"),
    [
        (
            "UC06-01-assign-group-task",
            {"title": "Review notes", "dueDate": "2099-12-31", "assignedTo": ["member-2"]},
            201,
        ),
        (
            "UC06-02-user-not-a-group-member",
            {"title": "Review notes", "dueDate": "2099-12-31"},
            404,
        ),
        (
            "UC06-03-blank-task-title",
            {"title": "  ", "dueDate": "2099-12-31"},
            400,
        ),
        (
            "UC06-04-invalid-priority",
            {"title": "Review notes", "dueDate": "2099-12-31", "priority": "urgent"},
            400,
        ),
        (
            "UC06-05-filter-invalid-and-duplicate-assignees",
            {
                "title": "Review notes",
                "dueDate": "2099-12-31",
                "assignedTo": ["member-2", "member-2", "not-a-member"],
            },
            201,
        ),
    ],
)
def test_uc06_group_task_assignment(api_state, scenario, payload, expected_status):
    del scenario
    _create_group(api_state)
    group_id = "missing-group" if expected_status == 404 else "group-1"

    response = api_state["client"].post(
        f"/api/groups/{group_id}/tasks",
        json=payload,
    )

    assert response.status_code == expected_status
    if expected_status == 201:
        assigned_to = response.json()["task"]["assignedTo"]
        if payload.get("assignedTo"):
            assert assigned_to == ["member-2"]
