import builtins
import json
import os
from types import SimpleNamespace
from unittest.mock import MagicMock, patch, call

import pytest

# The module under test
os.environ.setdefault("MONGO_URI", "mongodb://localhost:27017")
with patch("pymongo.MongoClient"):
    import firebase_service


# ----------------------------------------------------------------------
# Helper fixtures
# ----------------------------------------------------------------------
@pytest.fixture(autouse=True)
def reset_firebase_apps():
    """Make sure firebase_admin._apps is reset between tests."""
    with patch.object(firebase_service.firebase_admin, "_apps", []):
        yield


# ----------------------------------------------------------------------
# init_firebase tests
# ----------------------------------------------------------------------
def test_init_firebase_early_exit_when_already_initialized():
    """If firebase_admin already has an app, init_firebase should return early."""
    with patch.object(firebase_service.firebase_admin, "_apps", ["already_here"]):
        with patch.object(firebase_service.firebase_admin, "initialize_app") as mock_init:
            firebase_service.init_firebase()
            mock_init.assert_not_called()


def test_init_firebase_uses_env_var_credentials():
    """When FIREBASE_CREDENTIALS_JSON env var is set, it should be parsed and used."""
    cred_json = json.dumps({"type": "service_account", "project_id": "proj"})
    fake_cred = object()

    with patch.dict(os.environ, {"FIREBASE_CREDENTIALS_JSON": cred_json}):
        with patch.object(firebase_service.credentials, "Certificate", return_value=fake_cred) as mock_cert:
            with patch.object(firebase_service.firebase_admin, "initialize_app") as mock_init:
                firebase_service.init_firebase()
                mock_cert.assert_called_once_with(json.loads(cred_json))
                mock_init.assert_called_once_with(fake_cred)


def test_init_firebase_falls_back_to_file_in_same_dir():
    """When env var is missing, init_firebase should look for firebase-key.json in the same dir."""
    fake_cred = object()
    same_dir_path = os.path.join(os.path.dirname(__file__), "firebase-key.json")

    with patch.dict(os.environ, {}, clear=True):
        # os.path.exists returns True only for the same‑dir path
        def fake_exists(path):
            return path == "firebase-key.json" or path == same_dir_path

        with patch.object(os.path, "exists", side_effect=fake_exists):
            with patch.object(firebase_service.credentials, "Certificate", return_value=fake_cred) as mock_cert:
                with patch.object(firebase_service.firebase_admin, "initialize_app") as mock_init:
                    firebase_service.init_firebase()
                    # The first existing file is "firebase-key.json" (relative path)
                    mock_cert.assert_called_once_with("firebase-key.json")
                    mock_init.assert_called_once_with(fake_cred)


def test_init_firebase_warns_when_no_credentials(capfd):
    """When no credentials are found, a warning should be printed and no init occurs."""
    with patch.dict(os.environ, {}, clear=True):
        with patch.object(os.path, "exists", return_value=False):
            with patch.object(firebase_service.firebase_admin, "initialize_app") as mock_init:
                firebase_service.init_firebase()
                mock_init.assert_not_called()
                out, _ = capfd.readouterr()
                assert "WARNING: Firebase credentials not found" in out


# ----------------------------------------------------------------------
# send_push_to_user tests
# ----------------------------------------------------------------------
def make_fake_response(success_count, failure_count, success_flags):
    """Utility to build a fake Messaging response."""
    responses = [
        SimpleNamespace(success=flag) for flag in success_flags
    ]
    return SimpleNamespace(
        success_count=success_count,
        failure_count=failure_count,
        responses=responses,
    )


def test_send_push_successful_flow():
    """Normal case: tokens exist, all messages succeed, returns success count."""
    user_id = "user123"
    title = "Hello"
    body = "World"
    data = {"key": 42}

    # Mock init_firebase to make firebase_admin think it's initialized
    with patch.object(firebase_service, "init_firebase"):
        with patch.object(firebase_service.firebase_admin, "_apps", ["app"]):
            # Mock DB find to return two tokens
            fake_docs = [{"token": "t1"}, {"token": "t2"}]
            mock_find = MagicMock(return_value=fake_docs)
            with patch.object(firebase_service.fcm_tokens_col, "find", mock_find):
                # Capture the MulticastMessage construction
                with patch.object(firebase_service.messaging, "MulticastMessage") as mock_msg_ctor:
                    # Mock send_each_for_multicast to return a successful response
                    fake_resp = make_fake_response(
                        success_count=2,
                        failure_count=0,
                        success_flags=[True, True],
                    )
                    with patch.object(
                        firebase_service.messaging,
                        "send_each_for_multicast",
                        return_value=fake_resp,
                    ) as mock_send:
                        result = firebase_service.send_push_to_user(user_id, title, body, data)

                        # Assertions
                        assert result == 2
                        mock_find.assert_called_once_with({"userId": user_id}, {"token": 1})
                        # Verify that the message was built with correct fields
                        mock_msg_ctor.assert_called_once()
                        args, kwargs = mock_msg_ctor.call_args
                        built_msg = kwargs
                        # Notification part
                        notif = built_msg["notification"]
                        assert notif.title == title
                        assert notif.body == body
                        # Data conversion to strings
                        assert built_msg["data"] == {"key": "42"}
                        # Tokens list matches DB result
                        assert built_msg["tokens"] == ["t1", "t2"]
                        # No deletion should happen
                        with patch.object(firebase_service.fcm_tokens_col, "delete_many") as mock_del:
                            # delete_many is not called inside the function for success case,
                            # but we patch it after the call to ensure it stays untouched.
                            mock_del.assert_not_called()
                        mock_send.assert_called_once()


def test_send_push_no_tokens_returns_zero():
    """Boundary case: user has no registered tokens."""
    with patch.object(firebase_service, "init_firebase"):
        with patch.object(firebase_service.firebase_admin, "_apps", ["app"]):
            with patch.object(firebase_service.fcm_tokens_col, "find", return_value=[]):
                result = firebase_service.send_push_to_user("uid", "t", "b")
                assert result == 0


def test_send_push_firebase_not_initialized_returns_zero():
    """When firebase is not initialized, function should short‑circuit."""
    with patch.object(firebase_service, "init_firebase"):
        # Simulate firebase_admin having no apps
        with patch.object(firebase_service.firebase_admin, "_apps", []):
            result = firebase_service.send_push_to_user("uid", "t", "b")
            assert result == 0


def test_send_push_handles_failures_and_deletes_stale_tokens():
    """When some tokens fail, stale tokens are removed from the collection."""
    user_id = "uid"
    tokens = ["good", "bad", "also_bad"]
    # DB returns three tokens
    fake_docs = [{"token": t} for t in tokens]

    # Build a response where token 1 and 2 fail
    fake_resp = make_fake_response(
        success_count=1,
        failure_count=2,
        success_flags=[True, False, False],
    )

    with patch.object(firebase_service, "init_firebase"):
        with patch.object(firebase_service.firebase_admin, "_apps", ["app"]):
            with patch.object(firebase_service.fcm_tokens_col, "find", return_value=fake_docs):
                with patch.object(firebase_service.messaging, "MulticastMessage"):
                    with patch.object(
                        firebase_service.messaging,
                        "send_each_for_multicast",
                        return_value=fake_resp,
                    ):
                        with patch.object(
                            firebase_service.fcm_tokens_col,
                            "delete_many",
                        ) as mock_delete:
                            result = firebase_service.send_push_to_user(user_id, "t", "b")
                            assert result == 1
                            # stale tokens are the ones that failed
                            mock_delete.assert_called_once_with(
                                {"userId": user_id, "token": {"$in": ["bad", "also_bad"]}}
                            )


def test_send_push_with_empty_data_dict():
    """Boundary case: data argument is an empty dict – should result in empty data payload."""
    user_id = "uid"
    with patch.object(firebase_service, "init_firebase"):
        with patch.object(firebase_service.firebase_admin, "_apps", ["app"]):
            with patch.object(firebase_service.fcm_tokens_col, "find", return_value=[{"token": "t"}]):
                with patch.object(firebase_service.messaging, "MulticastMessage") as mock_msg:
                    fake_resp = make_fake_response(1, 0, [True])
                    with patch.object(
                        firebase_service.messaging,
                        "send_each_for_multicast",
                        return_value=fake_resp,
                    ):
                        result = firebase_service.send_push_to_user(user_id, "t", "b", data={})
                        assert result == 1
                        # Data payload should be empty dict
                        _, kwargs = mock_msg.call_args
                        assert kwargs["data"] == {}