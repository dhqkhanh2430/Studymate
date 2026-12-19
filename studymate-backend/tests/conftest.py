import os
import sys
from unittest.mock import MagicMock, patch

import pytest
from fastapi.testclient import TestClient

BACKEND_DIR = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
if BACKEND_DIR not in sys.path:
    sys.path.insert(0, BACKEND_DIR)

os.environ.setdefault("MONGO_URI", "mongodb://localhost:27017/test_mock")
os.environ.setdefault("DB_NAME", "StudyMate_Test_DB")
os.environ.setdefault("TOKEN_EXPIRE_DAYS", "7")

_mock_client = MagicMock()
_mock_db = MagicMock()
_mock_client.__getitem__.return_value = _mock_db
_mock_db.__getitem__.side_effect = lambda name: MagicMock(name=f"col_{name}")

_mongo_patcher = patch("pymongo.MongoClient", return_value=_mock_client)
_mongo_patcher.start()

import authentication_service  # noqa: E402
import database  # noqa: E402


@pytest.fixture
def client():
    authentication_service.app.dependency_overrides[database.get_current_user_id] = lambda: "user-123"
    with TestClient(authentication_service.app) as c:
        yield c
    authentication_service.app.dependency_overrides.clear()


@pytest.fixture
def raw_client():
    authentication_service.app.dependency_overrides.clear()
    with TestClient(authentication_service.app) as c:
        yield c