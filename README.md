# StudyMate

StudyMate is a student productivity mobile application consisting of:
- **`studymate-frontend/`**: Android app (Kotlin / Jetpack Compose)
- **`studymate-backend/`**: FastAPI REST API + MongoDB backend

---

## Backend Automated Testing & Coverage (PA5)

All backend unit and system tests run **100% offline** (no `.env`, MongoDB server, Firebase credentials, or Groq API key required).

### 1. Setup

```powershell
cd studymate-backend
python -m pip install -r requirements.txt pytest pytest-cov
```

> **Note (Windows):** If your user path contains spaces (e.g., `C:\Users\First Last\...`), run `python -m pytest` and `python -m coverage` instead of bare `pytest` / `coverage`.

### 2. Run Backend Unit Tests (separate `.coverage` + `htmlcov/`)

```powershell
cd studymate-backend
$env:COVERAGE_FILE=".coverage"
python -m pytest tests/unit --cov=routers --cov=authentication_service --cov=database --cov=firebase_service --cov-branch --cov-report=term-missing --cov-report=html
python measure_method_coverage.py .coverage
```

HTML report output: `studymate-backend/htmlcov/index.html`

### 3. Run Backend API System Tests (separate `.coverage.system` + `htmlcov_system/`)

System tests exercise the FastAPI routers, Bearer token authentication, password hashing, streak/badge updates, cascade deletes, reminder scheduling/cron processing, groups, focus aggregation, study posts/moderation, classes, analytics, and chatbot end-to-end against an in-memory MongoDB (`tests/system/fake_mongo.py`). Only external network boundaries (Firebase Cloud Messaging and Groq LLM API) are stubbed.

```powershell
cd studymate-backend
$env:COVERAGE_FILE=".coverage.system"
python -m coverage run --branch --source=routers,authentication_service,database,firebase_service -m pytest tests/system -v
python -m coverage report -m
python -m coverage html -d htmlcov_system
python measure_method_coverage.py .coverage.system
```

HTML report output: `studymate-backend/htmlcov_system/index.html`

### 4. Testing Report & Security Hygiene

- Detailed backend testing report (PA5 c.4): [studymate-backend/PA5_Backend_Testing_Report.md](studymate-backend/PA5_Backend_Testing_Report.md)
- Do **not** commit `.env`, `firebase-key.json`, `.coverage`, or `.coverage.system`.
