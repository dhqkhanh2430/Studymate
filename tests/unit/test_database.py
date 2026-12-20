import importlib
import json
from datetime import datetime, timezone, timedelta
from types import SimpleNamespace
from unittest.mock import MagicMock, patch

import pytest
from fastapi import HTTPException, status

# ----------------------------------------------------------------------
# Helper to import the target module **after** environment variables are set.
# ----------------------------------------------------------------------
@pytest.fixture(scope="session")
def db_module(tmp_path_factory):
    """
    Import ``database`` with a dummy ``MONGO_URI`` so that
    the module does not raise ``RuntimeError`` on import.
    """
    import os

    # Ensure the required env vars exist before import
    os.environ["MONGO_URI"] = "mongodb://localhost:27017"
    os.environ.setdefault("DB_NAME", "StudyMate_DB")
    os.environ.setdefault("TOKEN_EXPIRE_DAYS", "7")

    # Import the module fresh (avoid caching from previous imports)
    spec = importlib.util.find_spec("database")
    if spec is None:
        raise ImportError("Could not find the backend database module")
    with patch("pymongo.MongoClient"):
        module = importlib.import_module("database")
    return module


# ----------------------------------------------------------------------
# Fixtures for a mock ``HTTPAuthorizationCredentials`` object
# ----------------------------------------------------------------------
@pytest.fixture
def credentials():
    """Factory that returns a simple object with a ``credentials`` attribute."""
    def _make(token: str):
        return SimpleNamespace(credentials=token)
    return _make


# ----------------------------------------------------------------------
# Normal case – valid token, not expired
# ----------------------------------------------------------------------
def test_get_current_user_id_success(db_module, credentials):
    token = "valid-token-123"
    future = (datetime.now(timezone.utc) + timedelta(days=1)).isoformat()
    # Mock the collection method
    db_module.tokens_col.find_one = MagicMock(
        return_value={"userId": "user-42", "expiresAt": future}
    )
    # No deletion should happen
    db_module.tokens_col.delete_one = MagicMock()

    result = db_module.get_current_user_id(credentials(token))
    assert result == "user-42"
    db_module.tokens_col.find_one.assert_called_once_with({"token": token})
    db_module.tokens_col.delete_one.assert_not_called()


# ----------------------------------------------------------------------
# Boundary value – token expires exactly at the current moment (valid)
# ----------------------------------------------------------------------
def test_get_current_user_id_expires_now_valid(db_module, credentials):
    token = "edge-token-now"
    now = datetime.now(timezone.utc)
    # ``expiresAt`` equal to ``now`` → not greater, therefore still valid
    db_module.tokens_col.find_one = MagicMock(
        return_value={"userId": "edge-user", "expiresAt": now.isoformat()}
    )
    db_module.tokens_col.delete_one = MagicMock()

    # Patch ``datetime.now`` used inside the function to return the same ``now``
    with patch.object(db_module, "datetime") as mock_dt:
        mock_dt.now.return_value = now
        mock_dt.fromisoformat.side_effect = datetime.fromisoformat
        mock_dt.timezone = timezone

        result = db_module.get_current_user_id(credentials(token))
        assert result == "edge-user"

    db_module.tokens_col.delete_one.assert_not_called()


# ----------------------------------------------------------------------
# Boundary value – token expires one microsecond in the future (valid)
# ----------------------------------------------------------------------
def test_get_current_user_id_expires_just_after(db_module, credentials):
    token = "edge-token-future"
    now = datetime.now(timezone.utc)
    expires = now + timedelta(microseconds=1)

    db_module.tokens_col.find_one = MagicMock(
        return_value={"userId": "future-user", "expiresAt": expires.isoformat()}
    )
    db_module.tokens_col.delete_one = MagicMock()

    with patch.object(db_module, "datetime") as mock_dt:
        mock_dt.now.return_value = now
        mock_dt.fromisoformat.side_effect = datetime.fromisoformat
        mock_dt.timezone = timezone

        result = db_module.get_current_user_id(credentials(token))
        assert result == "future-user"

    db_module.tokens_col.delete_one.assert_not_called()


# ----------------------------------------------------------------------
# Boundary value – token expired one microsecond ago (invalid)
# ----------------------------------------------------------------------
def test_get_current_user_id_expires_just_before(db_module, credentials):
    token = "edge-token-past"
    now = datetime.now(timezone.utc)
    expires = now - timedelta(microseconds=1)

    db_module.tokens_col.find_one = MagicMock(
        return_value={"userId": "past-user", "expiresAt": expires.isoformat()}
    )
    db_module.tokens_col.delete_one = MagicMock()

    with patch.object(db_module, "datetime") as mock_dt:
        mock_dt.now.return_value = now
        mock_dt.fromisoformat.side_effect = datetime.fromisoformat
        mock_dt.timezone = timezone

        with pytest.raises(HTTPException) as exc_info:
            db_module.get_current_user_id(credentials(token))

        exc = exc_info.value
        assert exc.status_code == status.HTTP_401_UNAUTHORIZED
        assert exc.detail == "Token expired"
        db_module.tokens_col.delete_one.assert_called_once_with({"token": token})


# ----------------------------------------------------------------------
# Error case – empty token string
# ----------------------------------------------------------------------
def test_get_current_user_id_empty_token(db_module, credentials):
    token = "   "  # whitespace only
    with pytest.raises(HTTPException) as exc_info:
        db_module.get_current_user_id(credentials(token))

    exc = exc_info.value
    assert exc.status_code == status.HTTP_401_UNAUTHORIZED
    assert exc.detail == "Empty session token"


# ----------------------------------------------------------------------
# Error case – token not found in DB
# ----------------------------------------------------------------------
def test_get_current_user_id_invalid_token(db_module, credentials):
    token = "non‑existent-token"
    db_module.tokens_col.find_one = MagicMock(return_value=None)

    with pytest.raises(HTTPException) as exc_info:
        db_module.get_current_user_id(credentials(token))

    exc = exc_info.value
    assert exc.status_code == status.HTTP_401_UNAUTHORIZED
    assert exc.detail == "Invalid token"
    db_module.tokens_col.find_one.assert_called_once_with({"token": token})


# ----------------------------------------------------------------------
# Error case – token present but missing ``expiresAt`` field
# ----------------------------------------------------------------------
def test_get_current_user_id_missing_expires_at(db_module, credentials):
    token = "no-expire-field"
    # Simulate a malformed session document
    db_module.tokens_col.find_one = MagicMock(return_value={"userId": "uid"})
    db_module.tokens_col.delete_one = MagicMock()

    # The current implementation indexes the required field and propagates KeyError.
    with pytest.raises(KeyError, match="expiresAt"):
        db_module.get_current_user_id(credentials(token))

    # The malformed record is not deleted by the current implementation.
    db_module.tokens_col.delete_one.assert_not_called()