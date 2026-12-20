import copy
import re
import os
from types import SimpleNamespace
from unittest.mock import patch

import pytest
from fastapi.testclient import TestClient

os.environ.setdefault("MONGO_URI", "mongodb://localhost:27017")

with patch("pymongo.MongoClient"):
    import authentication_service
    import database
    import routers.groups as groups_router
    import routers.reminders as reminders_router
    import routers.subjects as subjects_router
    import routers.tasks as tasks_router


class FakeCursor:
    def __init__(self, documents):
        self.documents = documents

    def sort(self, key, direction=None):
        fields = key if isinstance(key, list) else [(key, direction or 1)]
        for field, order in reversed(fields):
            self.documents.sort(key=lambda doc: doc.get(field), reverse=order < 0)
        return self

    def limit(self, count):
        self.documents = self.documents[:count]
        return self

    def __iter__(self):
        return iter(copy.deepcopy(self.documents))


class FakeCollection:
    def __init__(self):
        self.documents = []

    @staticmethod
    def _matches_value(actual, expected):
        if not isinstance(expected, dict):
            return actual == expected

        for operator, value in expected.items():
            if operator == "$in" and actual not in value:
                return False
            if operator == "$ne" and actual == value:
                return False
            if operator == "$regex":
                options = expected.get("$options", "")
                flags = re.IGNORECASE if "i" in options else 0
                if actual is None or re.search(value, str(actual), flags) is None:
                    return False
        return True

    @classmethod
    def _matches(cls, document, query):
        for key, expected in query.items():
            if key == "$or":
                if not any(cls._matches(document, clause) for clause in expected):
                    return False
            elif not cls._matches_value(document.get(key), expected):
                return False
        return True

    @staticmethod
    def _project(document, projection):
        if not projection:
            return copy.deepcopy(document)
        included = {key for key, value in projection.items() if value and key != "_id"}
        if included:
            return {key: copy.deepcopy(document[key]) for key in included if key in document}
        return {
            key: copy.deepcopy(value)
            for key, value in document.items()
            if projection.get(key, 1)
        }

    def insert_one(self, document):
        self.documents.append(copy.deepcopy(document))
        return SimpleNamespace(inserted_id=None)

    def insert_many(self, documents):
        self.documents.extend(copy.deepcopy(documents))
        return SimpleNamespace(inserted_ids=[])

    def find_one(self, query, projection=None):
        for document in self.documents:
            if self._matches(document, query):
                return self._project(document, projection)
        return None

    def find(self, query=None, projection=None):
        query = query or {}
        documents = [
            self._project(document, projection)
            for document in self.documents
            if self._matches(document, query)
        ]
        return FakeCursor(documents)

    def count_documents(self, query):
        return sum(1 for document in self.documents if self._matches(document, query))

    def update_one(self, query, update, upsert=False):
        for document in self.documents:
            if self._matches(document, query):
                document.update(copy.deepcopy(update.get("$set", {})))
                return SimpleNamespace(matched_count=1, modified_count=1)
        if upsert:
            document = copy.deepcopy(update.get("$setOnInsert", {}))
            document.update(copy.deepcopy(update.get("$set", {})))
            self.documents.append(document)
            return SimpleNamespace(matched_count=0, modified_count=0, upserted_id=None)
        return SimpleNamespace(matched_count=0, modified_count=0)

    def update_many(self, query, update):
        modified = 0
        for document in self.documents:
            if self._matches(document, query):
                document.update(copy.deepcopy(update.get("$set", {})))
                modified += 1
        return SimpleNamespace(matched_count=modified, modified_count=modified)

    def delete_one(self, query):
        for index, document in enumerate(self.documents):
            if self._matches(document, query):
                del self.documents[index]
                return SimpleNamespace(deleted_count=1)
        return SimpleNamespace(deleted_count=0)

    def delete_many(self, query):
        kept = [doc for doc in self.documents if not self._matches(doc, query)]
        deleted = len(self.documents) - len(kept)
        self.documents = kept
        return SimpleNamespace(deleted_count=deleted)

    def find_one_and_delete(self, query):
        for index, document in enumerate(self.documents):
            if self._matches(document, query):
                return self.documents.pop(index)
        return None


@pytest.fixture
def api_state(monkeypatch):
    collection_names = (
        "badges_col",
        "classes_col",
        "fcm_tokens_col",
        "group_members_col",
        "group_tasks_col",
        "groups_col",
        "prefs_col",
        "reminders_col",
        "streaks_col",
        "subjects_col",
        "tasks_col",
        "tokens_col",
        "users_col",
    )
    collections = {name: FakeCollection() for name in collection_names}
    modules = (
        database,
        authentication_service,
        groups_router,
        reminders_router,
        subjects_router,
        tasks_router,
    )
    for module in modules:
        for name, collection in collections.items():
            if hasattr(module, name):
                monkeypatch.setattr(module, name, collection)

    user_id = "student-1"
    monkeypatch.setitem(
        authentication_service.app.dependency_overrides,
        database.get_current_user_id,
        lambda: user_id,
    )

    client = TestClient(authentication_service.app)

    def seed_user(
        user_id="student-1",
        email="student@example.com",
        username="student",
        password="Password123",
        verified=True,
    ):
        collections["users_col"].insert_one(
            {
                "userId": user_id,
                "email": email,
                "username": username,
                "passwordHash": authentication_service.pwd_context.hash(password),
                "fullName": "Study Student",
                "emailVerified": verified,
                "role": "STUDENT",
            }
        )

    return {
        "client": client,
        "collections": collections,
        "seed_user": seed_user,
        "user_id": user_id,
    }
