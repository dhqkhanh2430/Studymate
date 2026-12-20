# StudyMate — PA5 Backend Automated Testing & Coverage Report

**Author:** Vu Duc Duong (`VDDuong`)
**Branch:** `test/backend-unit-test`
**Date:** 2026-12-19
**Scope:** Backend Automated Unit Testing, Automated API System Testing, Code Coverage (Statement / Method / Branch), and Functional Coverage (PA5 sections c.1, c.2, c.3, c.4).
*(Frontend Unit Test by Hưng and Testing Agent `run_test_agent.py` by Huy are maintained separately and should be merged into the team's final submission document.)*

---

## 1. Test Environment & Reproduction

All tests execute **100% offline** using `pytest`, `coverage.py`, `FastAPI TestClient`, and an in-memory MongoDB (`tests/system/fake_mongo.py`). No `.env`, live MongoDB server, Firebase credentials, or Groq API key is required.

- **Unit Tests (104 tests):**
  ```powershell
  cd studymate-backend
  $env:COVERAGE_FILE=".coverage"
  python -m pytest tests/unit --cov=routers --cov=authentication_service --cov=database --cov=firebase_service --cov-branch --cov-report=term-missing --cov-report=html
  python measure_method_coverage.py .coverage
  ```
  - Data file: `studymate-backend/.coverage` *(do not commit)*
  - HTML report: `studymate-backend/htmlcov/index.html`

- **API System Tests (65 tests):**
  ```powershell
  cd studymate-backend
  $env:COVERAGE_FILE=".coverage.system"
  python -m coverage run --branch --source=routers,authentication_service,database,firebase_service -m pytest tests/system -v
  python -m coverage report -m
  python -m coverage html -d htmlcov_system
  python measure_method_coverage.py .coverage.system
  ```
  - Data file: `studymate-backend/.coverage.system` *(do not commit)*
  - HTML report: `studymate-backend/htmlcov_system/index.html`

---

## 2. Feature List & Functional Coverage (System Testing)

Based on StudyMate's 14 Use Cases (`UC01`–`UC14`) in `Test_Cases_v1.xlsx`:

| UC ID | Feature Name | Backend Implementation Status | System Test Class / File | Scenarios Automated |
|---|---|---|---|---:|
| `UC01` | User Registration | Implemented (no email verification flow) | `TestUC01Register` (`test_sys_auth_and_streak.py`) | 5 |
| `UC02` | User Login / Session / Logout | Implemented (no password reset flow) | `TestUC02LoginSessionLogout` (`test_sys_auth_and_streak.py`) | 5 |
| `UC03` | Subject Management | Implemented | `TestUC03Subjects` (`test_sys_subjects_tasks_reminders.py`) | 5 |
| `UC04` | Individual Task Management | Implemented | `TestUC04Tasks` (`test_sys_subjects_tasks_reminders.py`) | 5 |
| `UC05` | Study Group Management | Implemented | `TestUC05StudyGroups` (`test_sys_groups.py`) | 5 |
| `UC06` | Group Task Management | Implemented | `TestUC06GroupTasks` (`test_sys_groups.py`) | 5 |
| `UC07` | Automated Reminders & Push Notifications | Implemented | `TestUC07RemindersAndNotifications` (`test_sys_subjects_tasks_reminders.py`) | 5 |
| `UC08` | AI Lesson Summarization (PDF Upload) | **Not implemented** (only text Groq chatbot exists) | — | 0 |
| `UC09` | AI Practice Test Generation | **Not implemented** | — | 0 |
| `UC10` | Focus Mode (Study Timer & History) | Implemented | `TestUC10FocusMode` (`test_sys_classes_focus_posts_analytics.py`) | 5 |
| `UC11` | Study Posts & Community Moderation | Implemented | `TestUC11StudyPosts` (`test_sys_classes_focus_posts_analytics.py`) | 5 |
| `UC12` | Class Schedule Management | Implemented | `TestUC12Classes` (`test_sys_classes_focus_posts_analytics.py`) | 5 |
| `UC13` | Progress Tracking & Analytics | Implemented | `TestUC13Analytics` (`test_sys_classes_focus_posts_analytics.py`) | 5 |
| `UC14` | Learning Streak & Milestone Badges | Implemented | `TestUC14StreakAndBadges` (`test_sys_auth_and_streak.py`) | 5 |
| *Bonus* | AI Study Assistant Chatbot (`routers/chatbot.py`) | Implemented (text chat w/ Groq) | `TestChatbotSystem` (`test_sys_chatbot.py`) | 5 |

- **Functional Coverage (Core UCs):** **12 / 14 = 85.7%** (exceeds PA5 minimum of 80%).
- **Total Automated System Test Scenarios:** **65 / 65 PASSED** (60 covering `UC01–UC07, UC10–UC14` + 5 bonus for AI Study Assistant chatbot).
- **Total Automated Unit Tests:** **104 / 104 PASSED**.

---

## 3. Code Coverage Summary (Unit Test vs System Test — Measured Separately)

| Test Suite | Tests Passed | Statement Coverage | Method / Function Coverage | Branch Coverage (`branch_stats`) | Combined `coverage.py` Report | HTML Export |
|---|---:|---:|---:|---:|---:|---|
| **Backend Unit Tests** (`tests/unit`) | 104 / 104 | **95.55%** (1374/1438) | **95.56%** (86/90) | **88.94%** (370/416) | **94%** | `studymate-backend/htmlcov/index.html` |
| **Backend API System Tests** (`tests/system`) | 65 / 65 | **90.54%** (1302/1438) | **97.78%** (88/90) | **68.75%** (286/416) | **86%** | `studymate-backend/htmlcov_system/index.html` |

> Both suites independently surpass PA5's **≥ 80% statement coverage** requirement.

### 3.1 Per-Module Breakdown — Backend Unit Tests (`.coverage`)

| Module | Stmt % | Methods (Hit/Total) | Method % | Branch % |
|---|---:|---:|---:|---:|
| `authentication_service.py` | 75.2% | 9/10 | 90.0% | 53.6% |
| `database.py` | 94.8% | 1/1 | 100.0% | 62.5% |
| `firebase_service.py` | 82.9% | 2/2 | 100.0% | 63.6% |
| `routers/analytics.py` | 100.0% | 2/2 | 100.0% | 100.0% |
| `routers/chatbot.py` | 100.0% | 9/9 | 100.0% | 95.0% |
| `routers/classes.py` | 100.0% | 7/7 | 100.0% | 100.0% |
| `routers/focus.py` | 100.0% | 4/4 | 100.0% | 86.1% |
| `routers/groups.py` | 100.0% | 16/16 | 100.0% | 95.2% |
| `routers/posts.py` | 98.8% | 18/18 | 100.0% | 93.0% |
| `routers/reminders.py` | 84.3% | 3/6 | 50.0% | 72.2% |
| `routers/subjects.py` | 100.0% | 5/5 | 100.0% | 100.0% |
| `routers/tasks.py` | 100.0% | 10/10 | 100.0% | 98.1% |
| **TOTAL** | **95.55%** | **86/90** | **95.56%** | **88.94%** |

### 3.2 Per-Module Breakdown — Backend API System Tests (`.coverage.system`)

| Module | Stmt % | Methods (Hit/Total) | Method % | Branch % |
|---|---:|---:|---:|---:|
| `authentication_service.py` | 94.1% | 10/10 | 100.0% | 89.3% |
| `database.py` | 93.5% | 1/1 | 100.0% | 50.0% |
| `firebase_service.py` | 43.9% | 1/2 | 50.0% | 18.2% |
| `routers/analytics.py` | 98.3% | 2/2 | 100.0% | 90.0% |
| `routers/chatbot.py` | 91.7% | 9/9 | 100.0% | 55.0% |
| `routers/classes.py` | 95.8% | 7/7 | 100.0% | 72.2% |
| `routers/focus.py` | 96.7% | 4/4 | 100.0% | 83.3% |
| `routers/groups.py` | 96.8% | 16/16 | 100.0% | 88.1% |
| `routers/posts.py` | 84.7% | 17/18 | 94.4% | 60.5% |
| `routers/reminders.py` | 98.6% | 6/6 | 100.0% | 94.4% |
| `routers/subjects.py` | 92.6% | 5/5 | 100.0% | 60.0% |
| `routers/tasks.py` | 87.6% | 10/10 | 100.0% | 63.5% |
| **TOTAL** | **90.54%** | **88/90** | **97.78%** | **68.75%** |

*Uncovered functions in System Tests:* `firebase_service.py:init_firebase()` (external credential file loading stubbed offline) and `routers/posts.py:list_user_groups_for_post()` (UI helper endpoint).

---

## 4. Detailed Mapping of System Test Scenarios to Use Cases

| UC | Test Function | Scenario Description | Result |
|---|---|---|---|
| `UC01` | `test_uc01_01_register_success_creates_user_prefs_session_and_streak` | Register trims/lowercases input, hashes password, creates default prefs, token, streak=1 | PASS |
| `UC01` | `test_uc01_02_register_duplicate_email_or_username_returns_409` | Rejects duplicate email (case-insensitive) and duplicate username with 409 | PASS |
| `UC01` | `test_uc01_03_register_invalid_email_returns_422` | Rejects malformed email address | PASS |
| `UC01` | `test_uc01_04_register_short_password_and_short_username_return_422` | Rejects password < 6 chars and username < 3 chars | PASS |
| `UC01` | `test_uc01_05_health_endpoint_reports_connected` | Verifies `/health` DB ping endpoint | PASS |
| `UC02` | `test_uc02_01_login_with_email_and_username` | Login succeeds with email (case-insensitive) or username and issues distinct tokens | PASS |
| `UC02` | `test_uc02_02_login_wrong_password_returns_401` | Rejects invalid password | PASS |
| `UC02` | `test_uc02_03_login_unknown_user_and_out_of_range_date` | Rejects unknown user (401) and out-of-range `localDate` (400) | PASS |
| `UC02` | `test_uc02_04_session_valid_missing_invalid_and_expired` | Validates session check, rejects missing/invalid/expired tokens and purges expired token | PASS |
| `UC02` | `test_uc02_05_logout_invalidates_token_and_removes_fcm_token` | Logout deletes session token and linked FCM token; subsequent calls return 401 | PASS |
| `UC03` | `test_uc03_01_create_subject_with_and_without_description` | Create subject with normalized uppercase color and optional description | PASS |
| `UC03` | `test_uc03_02_duplicate_subject_regex_safe_returns_409` | Regex-safe duplicate check (e.g., `C++` vs `c++`) returns 409 | PASS |
| `UC03` | `test_uc03_03_blank_name_and_invalid_color_rejected` | Rejects blank name (400) and invalid hex color (422) | PASS |
| `UC03` | `test_uc03_04_list_subjects_shows_live_task_counts_and_isolates_users` | Lists live `totalCount`/`pendingCount` and isolates data per user | PASS |
| `UC03` | `test_uc03_05_update_and_cascade_delete_subject_removes_tasks_and_classes` | Updates subject and cascade-deletes linked tasks and classes | PASS |
| `UC04` | `test_uc04_01_create_task_with_due_at_and_default_due_at` | Normalizes timezone `dueAt` to UTC and defaults to `23:59:00+00:00` | PASS |
| `UC04` | `test_uc04_02_validation_blank_title_bad_date_and_missing_subject` | Rejects blank title (400), malformed date (400), missing subject (404) | PASS |
| `UC04` | `test_uc04_03_list_tasks_filtered_by_subject_sorted_incomplete_first` | Filters by `subjectId` and sorts incomplete tasks before completed | PASS |
| `UC04` | `test_uc04_04_upcoming_buckets_categorize_overdue_1w_2w_and_later` | Categorizes upcoming tasks into 4 date buckets accurately | PASS |
| `UC04` | `test_uc04_05_update_toggle_and_delete_task` | Updates task fields, toggles completion/timestamps, deletes and returns 404 on repeat | PASS |
| `UC05` | `test_uc05_01_create_group_with_subject_and_members_assigns_leader` | Creates group with invite code, assigns LEADER/MEMBER roles, ignores unknown IDs | PASS |
| `UC05` | `test_uc05_02_create_group_blank_name_or_missing_subject_rejected` | Rejects blank group name (400) and nonexistent subject (404) | PASS |
| `UC05` | `test_uc05_03_search_classmates_excludes_self_and_filters_query` | Classmate search excludes caller and filters by query | PASS |
| `UC05` | `test_uc05_04_join_group_by_invite_code_duplicate_409_and_invalid_404` | Case-insensitive join by code; rejects invalid code (404) and duplicate join (409) | PASS |
| `UC05` | `test_uc05_05_list_groups_and_detail_access_control` | Restricts group list and detail to group members only | PASS |
| `UC06` | `test_uc06_01_create_group_task_filters_non_member_assignees` | Normalizes priority, deduplicates assignees, strips non-members | PASS |
| `UC06` | `test_uc06_02_create_group_task_with_default_due_date_and_all_members` | Creates group task with default `dueDate` assigned to all members | PASS |
| `UC06` | `test_uc06_03_create_group_task_invalid_title_priority_and_date` | Rejects blank title, invalid priority, and bad date format | PASS |
| `UC06` | `test_uc06_04_non_member_blocked_on_all_group_task_endpoints` | Returns 404 for outsiders across list/create/toggle/delete group tasks | PASS |
| `UC06` | `test_uc06_05_toggle_and_delete_group_task_update_group_counts` | Toggle/delete updates live `pendingTaskCount` and `totalTaskCount` | PASS |
| `UC07` | `test_uc07_01_register_fcm_token_and_test_push` | `test-push` errors without token, succeeds after FCM token registration | PASS |
| `UC07` | `test_uc07_02_task_creation_auto_schedules_reminders_and_short_deadline_fallback` | Schedules 4 default reminders for far deadlines and `due time` fallback for short ones | PASS |
| `UC07` | `test_uc07_03_completing_or_deleting_task_cancels_pending_reminders` | Completing or deleting a task cancels pending reminders | PASS |
| `UC07` | `test_uc07_04_cron_check_rejects_unauthorized_caller` | Rejects missing or wrong `x-cron-secret` with 401 | PASS |
| `UC07` | `test_uc07_05_cron_check_processes_due_reminders_and_creates_notifications` | Processes due reminders, pushes notification, marks `SENT`, saves in-app notification | PASS |
| `UC10` | `test_uc10_01_save_subject_task_group_task_and_general_sessions` | Saves focus sessions linked to subject, task, group task, and general mode | PASS |
| `UC10` | `test_uc10_02_validation_blank_title_invalid_type_and_minutes` | Rejects invalid `targetType` (400), blank title (400), zero minutes (422) | PASS |
| `UC10` | `test_uc10_03_stopped_early_and_unknown_status_normalization` | Preserves `STOPPED_EARLY` and normalizes unknown status to `COMPLETED` | PASS |
| `UC10` | `test_uc10_04_list_sessions_aggregates_by_subject_sorted_desc` | Computes totals, limits list, and sorts `bySubject` descending | PASS |
| `UC10` | `test_uc10_05_backfills_legacy_task_session_subject_name_on_list` | Backfills missing `subjectName` from linked task on read | PASS |
| `UC11` | `test_uc11_01_create_public_group_and_draft_posts_with_validation` | Creates PUBLIC/GROUP/DRAFT posts and enforces group membership & field validation | PASS |
| `UC11` | `test_uc11_02_feed_tabs_latest_groups_mine_and_subject_filter` | Filters `latest`, `groups`, `mine` tabs and subject name accurately | PASS |
| `UC11` | `test_uc11_03_like_comment_nested_reply_and_notifications_flow` | Like/unlike, nested replies, notifications generated & marked read | PASS |
| `UC11` | `test_uc11_04_join_group_from_post_and_report_moderation_flow` | Joins group from post; reports own (400), duplicate (409), lists & resolves `REMOVE_POST` | PASS |
| `UC11` | `test_uc11_05_owner_edit_delete_and_non_owner_403` | Owner can edit/delete; non-owner receives 403 | PASS |
| `UC12` | `test_uc12_01_create_recurring_and_one_time_classes` | Deduplicates/sorts `daysOfWeek` for weekly recurring and one-time classes | PASS |
| `UC12` | `test_uc12_02_validation_blank_fields_invalid_days_and_missing_subject` | Rejects blank name/time, empty/out-of-range `daysOfWeek`, missing subject | PASS |
| `UC12` | `test_uc12_03_list_classes_sorted_by_time_and_filtered_by_subject` | Lists classes sorted by start time and filtered by `subjectId` | PASS |
| `UC12` | `test_uc12_04_update_class_fields_and_reassign_subject` | Updates class fields and reassigns subject | PASS |
| `UC12` | `test_uc12_05_delete_class_and_404_on_second_delete` | Deletes class and returns 404 on duplicate delete | PASS |
| `UC13` | `test_uc13_01_empty_dashboard_prevents_zero_division` | Returns 0.0 rates without division-by-zero when user has no tasks | PASS |
| `UC13` | `test_uc13_02_on_time_vs_late_rates_and_per_subject_breakdown` | Calculates on-time/late counts, completion rate, and on-time rate accurately | PASS |
| `UC13` | `test_uc13_03_period_filtering_week_month_semester` | Filters tasks across `week`, `month`, `semester`, and `all` periods | PASS |
| `UC13` | `test_uc13_04_deleted_or_unknown_subject_falls_back_gracefully` | Uses `Unknown Subject` fallback for orphaned task | PASS |
| `UC13` | `test_uc13_05_invalid_local_date_returns_400` | Rejects invalid `localDate` query string | PASS |
| `UC14` | `test_uc14_01_day_one_registration_starts_streak_at_1` | Day-1 registration initializes streak to 1 | PASS |
| `UC14` | `test_uc14_02_consecutive_day_login_increments_streak` | Consecutive day login increments current and longest streak | PASS |
| `UC14` | `test_uc14_03_same_day_login_is_idempotent` | Same-day login does not double-increment streak | PASS |
| `UC14` | `test_uc14_04_missed_day_resets_current_but_keeps_longest_streak` | Missed day resets current streak to 1 while preserving `longestStreak` | PASS |
| `UC14` | `test_uc14_05_seven_day_milestone_awards_badge` | Reaching 7 consecutive days awards `7-Day Study Streak` badge | PASS |
| *Chat* | `test_chat_01_conversation_crud` | Create, rename, list, delete chat conversations | PASS |
| *Chat* | `test_chat_02_send_message_creates_auto_titled_conversation_and_persists_history` | Sends message with study context, auto-titles conversation, persists history | PASS |
| *Chat* | `test_chat_03_unconfigured_client_returns_503` | Missing `GROQ_API_KEY` returns 503 | PASS |
| *Chat* | `test_chat_04_provider_error_returns_502` | External provider failure returns 502 | PASS |
| *Chat* | `test_chat_05_clear_history_wipes_conversations_and_messages` | Clear history removes all conversations and messages | PASS |
