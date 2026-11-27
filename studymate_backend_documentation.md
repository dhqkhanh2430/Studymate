# StudyMate Backend API Documentation

## 1. Core Architecture & Design Choices

StudyMate uses a three-tier client-server architecture:

1. **Frontend (Android / Kotlin & Jetpack Compose):** Sends JSON requests and stores the user's session token locally.

2. **Backend API (Python & FastAPI):** Validates incoming data, enforces user ownership rules, computes streak and deadline logic, and formats responses.

3. **Database (MongoDB Atlas via PyMongo):** Stores user accounts, session tokens, study streaks, subjects, and tasks as JSON-like documents.

### Why We Built It This Way

* **Modular Folder Structure:** Instead of putting everything into one large file, the codebase is split into four focused files:

  * `database.py`: Handles the MongoDB connection, collections, indexes, and token verification.

  * `authentication_service.py`: The main entry point that runs the FastAPI app, handles registration/login/streaks, and connects the feature routers.

  * `routers/subjects.py`: Handles creating, viewing, editing, and deleting subjects.

  * `routers/tasks.py`: Handles creating, viewing, updating, completing, and grouping tasks by deadline.

* **Token-Based Authentication (`HTTPBearer`):** After logging in, the Android app receives a random UUID `token`. Every protected endpoint requires the header `Authorization: Bearer <token>`, which automatically identifies the logged-in `userId`.

* **Strict Data Isolation:** Every database query for subjects and tasks filters by **both** the item's ID (`subjectId` or `taskId`) and the verified `userId`. One student can never read, edit, or delete another student's data.

* **UUIDs Over MongoDB `_id`:** Every record uses a clean string UUID (`userId`, `subjectId`, `taskId`) instead of exposing MongoDB's internal `ObjectId`, making JSON parsing in Kotlin simple and predictable.

## 2. Database Layer (`database.py`)

`database.py` loads environment variables from `.env`, connects to MongoDB, creates collections, enforces uniqueness indexes, and provides the shared login check.

### Collections & Indexes

```python
users_col = db["users"]
tokens_col = db["session_tokens"]
streaks_col = db["streaks"]
prefs_col = db["reminder_preferences"]
badges_col = db["badges"]
subjects_col = db["subjects"]
tasks_col = db["tasks"]

users_col.create_index("email", unique=True)
users_col.create_index("username", unique=True)
users_col.create_index("userId", unique=True)
tokens_col.create_index("token", unique=True)
streaks_col.create_index("userId", unique=True)
subjects_col.create_index("subjectId", unique=True)
tasks_col.create_index("taskId", unique=True)
tasks_col.create_index([("userId", 1), ("subjectId", 1)])
```

* **How it works:** Connects to `StudyMate_DB` and locks in unique indexes so duplicate emails, usernames, or IDs can never be saved. The compound index `("userId", 1), ("subjectId", 1)` makes loading tasks per subject fast even as data grows.

### `get_current_user_id(credentials)`

```python
def get_current_user_id(
    credentials: HTTPAuthorizationCredentials = Depends(security),
) -> str:
    token_str = credentials.credentials.strip()
    if not token_str:
        raise HTTPException(status_code=401, detail="Empty session token")

    session = tokens_col.find_one({"token": token_str})
    if not session:
        raise HTTPException(status_code=401, detail="Invalid token")

    if datetime.now(timezone.utc) > datetime.fromisoformat(session["expiresAt"]):
        tokens_col.delete_one({"token": token_str})
        raise HTTPException(status_code=401, detail="Token expired")

    return session["userId"]
```

* **How it works:** Runs automatically before any protected route. It reads the Bearer token from the request header, checks if it exists in `session_tokens`, verifies it has not expired (deleting it if it has), and returns the owner's `userId` string.

* **Expected Output:**

  * **Success:** Returns `"user-uuid-1234"` (the user's `userId`) directly to the route function.

  * **Error (`401 Unauthorized`):** `{"detail": "Invalid token"}` or `{"detail": "Token expired"}`.

## 3. Authentication & Streaks (`authentication_service.py`)

This file initializes the FastAPI server, enables CORS so mobile/web clients can connect, mounts the subject and task routers, and handles user accounts.

### Helper: `sanitize_user(user_doc)`

```python
def sanitize_user(user_doc: dict) -> dict:
    clean = dict(user_doc)
    clean.pop("_id", None)
    clean.pop("passwordHash", None)
    return clean
```

* **How it works:** Copies a user document from MongoDB and removes the internal `_id` and sensitive `passwordHash` before sending user info back to the app.

* **Expected Output:** A clean dictionary containing `userId`, `email`, `username`, `fullName`, `avatarUrl`, `emailVerified`, `role`, and `createdAt`.

### Helper: `update_streak_and_badges(user_id, local_date_str)`

```python
def update_streak_and_badges(user_id: str, local_date_str: str) -> tuple[dict, list[dict]]:
    today = date.fromisoformat(local_date_str)
    yesterday_str = (today - timedelta(days=1)).isoformat()
    streak = streaks_col.find_one({"userId": user_id})
    # Increments streak if lastLoginDate == yesterday, resets to 1 if missed a day
    # Awards milestone badges at 7, 30, and 100 days
```

* **How it works:** Uses the phone's local date (`YYYY-MM-DD`) so timezone differences never break a student's streak. Logging in on consecutive days increments `currentStreak`; logging in twice on the same day leaves it unchanged; missing a day resets it to `1`. Hitting `7`, `30`, or `100` days automatically unlocks a milestone badge.

* **Expected Output:** Returns a tuple `(streak_dict, badges_list)`.

### Endpoints

| Method | Path | Auth Required | Purpose | 
| ----- | ----- | ----- | ----- | 
| `GET` | `/health` | No | Pings MongoDB to confirm the server and database are alive. | 
| `POST` | `/api/auth/register` | No | Creates a user account, default reminder settings, initial token, and Day-1 streak. | 
| `POST` | `/api/auth/login` | No | Verifies email or username + password, issues a new token, and updates the streak. | 
| `GET` | `/api/auth/session` | Yes | Validates an existing token when the app opens to skip the login screen. | 

#### `POST /api/auth/register` & `POST /api/auth/login`

* **Request Body (`login`):**

  ```json
  {
    "identifier": "student01",
    "password": "password123",
    "localDate": "2026-11-27"
  }
  ```

* **Expected Output (`200 OK` for login / `201 Created` for register):**

  ```json
  {
    "user": {
      "userId": "user-uuid-1234",
      "email": "student@studymate.com",
      "username": "student01",
      "fullName": "Nguyen Van A",
      "avatarUrl": null,
      "emailVerified": false,
      "role": "STUDENT",
      "createdAt": "2026-11-27T14:01:28.364348+00:00"
    },
    "session": {
      "token": "session-token-uuid-5678",
      "userId": "user-uuid-1234",
      "issuedAt": "2026-11-27T14:02:03.272063+00:00",
      "expiresAt": "2026-12-04T14:02:03.272063+00:00"
    },
    "streak": {
      "userId": "user-uuid-1234",
      "currentStreak": 1,
      "longestStreak": 1,
      "lastLoginDate": "2026-11-27"
    },
    "badges": []
  }
  ```

* **Possible Errors:** `400` (bad date format), `401` (wrong password/credentials), `409` (email or username already registered).

## 4. Subject Management (`routers/subjects.py`)

All routes in this file start with `/api/subjects` and require a valid `Authorization: Bearer <token>` header.

### Helper: `serialize_subject(doc, user_id)`

```python
def serialize_subject(doc: dict, user_id: str) -> dict:
    sub_id = doc["subjectId"]
    total_count = tasks_col.count_documents({"userId": user_id, "subjectId": sub_id})
    pending_count = tasks_col.count_documents(
        {"userId": user_id, "subjectId": sub_id, "isCompleted": False}
    )
    return {
        "subjectId": sub_id,
        "name": doc["name"],
        "colorHex": doc.get("colorHex", "#4F46E5"),
        "description": doc.get("description"),
        "pendingCount": pending_count,
        "totalCount": total_count,
    }
```

* **How it works:** Formats a subject document and dynamically counts how many total tasks and incomplete (`pendingCount`) tasks belong to that subject so the Android UI can show live progress badges.

### Endpoints

#### 1. `POST /api/subjects` — Create a Subject

* **How it works:** Trims whitespace, validates the hex color (`#RRGGBB`), and checks case-insensitively (using `re.escape` so names like `"C++"` don't break regex) that the user doesn't already have a subject with the same name.

* **Request Body:**

  ```json
  {
    "name": "Software Engineering",
    "colorHex": "#4F46E5",
    "description": "Mobile app architecture and group project"
  }
  ```

* **Expected Output (`201 Created`):**

  ```json
  {
    "message": "Subject created successfully",
    "subject": {
      "subjectId": "subject-uuid-1234",
      "name": "Software Engineering",
      "colorHex": "#4F46E5",
      "description": "Mobile app architecture and group project",
      "pendingCount": 0,
      "totalCount": 0
    }
  }
  ```

* **Possible Errors:** `400` (blank name), `409` (duplicate subject name).

#### 2. `GET /api/subjects` — List All Subjects

* **How it works:** Fetches all subjects owned by the user, sorted oldest-to-newest (`createdAt: 1`), each with live `pendingCount` and `totalCount` numbers.

* **Expected Output (`200 OK`):**

  ```json
  {
    "subjects": [
      {
        "subjectId": "subject-uuid-1234",
        "name": "Software Engineering",
        "colorHex": "#4F46E5",
        "description": "Mobile app architecture and group project",
        "pendingCount": 2,
        "totalCount": 3
      }
    ]
  }
  ```

#### 3. `PATCH /api/subjects/{subject_id}` — Edit a Subject

* **How it works:** Updates only the fields provided (`name`, `colorHex`, or `description`) after verifying ownership and checking that a renamed subject doesn't clash with another existing subject.

* **Expected Output (`200 OK`):** Returns `{"message": "Subject updated", "subject": { ... }}`.

* **Possible Errors:** `400` (blank name), `404` (subject not found), `409` (duplicate name).

#### 4. `DELETE /api/subjects/{subject_id}` — Delete a Subject (Cascade)

* **How it works:** Deletes the subject and automatically deletes all tasks linked to that `subjectId` so no orphaned tasks remain in the database.

* **Expected Output (`200 OK`):**

  ```json
  {
    "message": "Subject deleted",
    "deletedTasksCount": 3
  }
  ```

* **Possible Errors:** `404` (subject not found).

## 5. Tasks & Front-Page Deadline Reminders (`routers/tasks.py`)

All routes in this file start with `/api/tasks` and require a valid `Authorization: Bearer <token>` header.

### Helpers: `validate_iso_date`, `get_user_subject_map`, and `serialize_task`

* **`validate_iso_date(date_str)`:** Ensures dates strictly follow `"YYYY-MM-DD"`, returning `400 Bad Request` otherwise.

* **`get_user_subject_map(user_id)`:** Loads all of the user's subjects into a dictionary (`{subjectId: {name, colorHex}}`) in one query.

* **`serialize_task(doc, subject_map)`:** Attaches the parent subject's `subjectName` and `colorHex` directly onto each task JSON object so the Android app can color-code tasks without making extra API calls.

### Endpoints

#### 1. `POST /api/tasks` — Create a Task

* **How it works:** Verifies the target `subjectId` exists and belongs to the user, validates `dueDate` (`YYYY-MM-DD`) and `priority` (`"low"`, `"medium"`, or `"high"`), and creates the task with `isCompleted: false`.

* **Request Body:**

  ```json
  {
    "subjectId": "subject-uuid-1234",
    "title": "PA5 (App Demo++)",
    "dueDate": "2026-12-10",
    "note": "Upload .apk file to moodle",
    "priority": "high"
  }
  ```

* **Expected Output (`201 Created`):**

  ```json
  {
    "message": "Task created successfully",
    "task": {
      "taskId": "task-uuid-1234",
      "subjectId": "subject-uuid-1234",
      "subjectName": "Software Engineering",
      "colorHex": "#4F46E5",
      "title": "PA5 (App Demo++)",
      "dueDate": "2026-12-10",
      "note": "Upload .apk file to moodle",
      "priority": "high",
      "isCompleted": false,
      "completedAt": null
    }
  }
  ```

* **Possible Errors:** `400` (blank title or invalid date), `404` (subject not found).

#### 2. `GET /api/tasks` — List Tasks (All or Filtered by Subject)

* **How it works:** Accepts an optional query parameter `?subjectId=<id>`. If omitted, returns all tasks across every subject. Results are sorted with incomplete tasks on top (`isCompleted: 1`), then nearest deadline (`dueDate: 1`).

* **Expected Output (`200 OK`):**

  ```json
  {
    "tasks": [
      {
        "taskId": "task-uuid-1234",
        "subjectId": "subject-uuid-1234",
        "subjectName": "Software Engineering",
        "colorHex": "#4F46E5",
        "title": "PA5 (App Demo++)",
        "dueDate": "2026-12-10",
        "note": "Upload .apk file to moodle",
        "priority": "high",
        "isCompleted": false,
        "completedAt": null
      }
    ]
  }
  ```

#### 3. `GET /api/tasks/upcoming?localDate=YYYY-MM-DD` — Front-Page Deadline Buckets

* **How it works:** Fetches all incomplete tasks (`isCompleted: false`) for the user, calculates `daysRemaining = (dueDate - localDate).days`, and sorts them into four front-page sections:

  * `overdue`: `daysRemaining < 0` (past due)

  * `within1Week`: `0 <= daysRemaining <= 7` (due within 7 days)

  * `within2Weeks`: `8 <= daysRemaining <= 14` (due in 8–14 days)

  * `moreThan2Weeks`: `daysRemaining >= 15` (all other future deadlines)

* **Expected Output (`200 OK`):**

  ```json
  {
    "localDate": "2026-11-27",
    "counts": {
      "overdue": 0,
      "within1Week": 1,
      "within2Weeks": 0,
      "moreThan2Weeks": 1
    },
    "overdue": [],
    "within1Week": [
      {
        "taskId": "task-uuid-5678",
        "subjectId": "subject-uuid-1234",
        "subjectName": "Software Engineering",
        "colorHex": "#4F46E5",
        "title": "Database Schema Review",
        "dueDate": "2026-12-01",
        "note": null,
        "priority": "medium",
        "isCompleted": false,
        "completedAt": null,
        "daysRemaining": 4
      }
    ],
    "within2Weeks": [],
    "moreThan2Weeks": [
      {
        "taskId": "task-uuid-1234",
        "subjectId": "subject-uuid-1234",
        "subjectName": "Software Engineering",
        "colorHex": "#4F46E5",
        "title": "PA5 (App Demo++)",
        "dueDate": "2026-12-10",
        "note": "Upload .apk file to moodle",
        "priority": "high",
        "isCompleted": false,
        "completedAt": null,
        "daysRemaining": 13
      }
    ]
  }
  ```

#### 4. `PATCH /api/tasks/{task_id}` — Edit a Task

* **How it works:** Partially updates any combination of `subjectId` (allowing you to move a task to another subject), `title`, `dueDate`, `note`, `priority`, or `isCompleted`.

* **Expected Output (`200 OK`):** Returns `{"message": "Task updated", "task": { ... }}`.

* **Possible Errors:** `400` (blank title or invalid date), `404` (task or target subject not found).

#### 5. `PATCH /api/tasks/{task_id}/toggle` — One-Tap Check/Uncheck

* **How it works:** Flips `isCompleted` between `true` and `false` without needing a request body. When checked (`true`), it records the UTC timestamp in `completedAt`; when unchecked (`false`), it resets `completedAt` to `null`.

* **Expected Output (`200 OK`):** Returns `{"message": "Task status updated", "task": { ... }}`.

* **Possible Errors:** `404` (task not found).

#### 6. `DELETE /api/tasks/{task_id}` — Delete a Task

* **How it works:** Permanently deletes a single task belonging to the user.

* **Expected Output (`200 OK`):** `{"message": "Task deleted"}`.

* **Possible Errors:** `404` (task not found).