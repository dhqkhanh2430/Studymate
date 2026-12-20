import copy
import re
import uuid
from typing import Any, Iterable, Optional


class FakeInsertOneResult:
    def __init__(self, inserted_id: Any):
        self.inserted_id = inserted_id


class FakeInsertManyResult:
    def __init__(self, inserted_ids: list[Any]):
        self.inserted_ids = inserted_ids


class FakeUpdateResult:
    def __init__(self, matched_count: int, modified_count: int, upserted_id: Any = None):
        self.matched_count = matched_count
        self.modified_count = modified_count
        self.upserted_id = upserted_id


class FakeDeleteResult:
    def __init__(self, deleted_count: int):
        self.deleted_count = deleted_count


def _apply_projection(doc: dict, projection: Optional[dict]) -> dict:
    result = copy.deepcopy(doc)
    if not projection:
        return result

    include_keys = {k for k, v in projection.items() if v}
    exclude_keys = {k for k, v in projection.items() if not v}

    if include_keys:
        out = {}
        if "_id" not in exclude_keys and "_id" in result:
            out["_id"] = result["_id"]
        for k in include_keys:
            if k in result:
                out[k] = result[k]
        return out

    for k in exclude_keys:
        result.pop(k, None)
    return result


def _match_condition(value: Any, condition: Any, exists: bool) -> bool:
    if isinstance(condition, dict) and any(k.startswith("$") for k in condition):
        if "$exists" in condition:
            if bool(condition["$exists"]) != exists:
                return False
        if "$in" in condition:
            items = condition["$in"]
            if isinstance(value, list):
                if not any(v in items for v in value):
                    return False
            elif value not in items:
                return False
        if "$ne" in condition:
            if value == condition["$ne"]:
                return False
        if "$gte" in condition:
            if value is None or value < condition["$gte"]:
                return False
        if "$lte" in condition:
            if value is None or value > condition["$lte"]:
                return False
        if "$gt" in condition:
            if value is None or value <= condition["$gt"]:
                return False
        if "$lt" in condition:
            if value is None or value >= condition["$lt"]:
                return False
        if "$regex" in condition:
            if not isinstance(value, str):
                return False
            flags = re.IGNORECASE if "i" in condition.get("$options", "") else 0
            if re.search(condition["$regex"], value, flags) is None:
                return False
        return True

    if condition is None:
        return not exists or value is None

    if isinstance(value, list) and not isinstance(condition, list):
        return condition in value

    return value == condition


def _matches(doc: dict, query: Optional[dict]) -> bool:
    if not query:
        return True
    for key, condition in query.items():
        if key == "$or":
            if not any(_matches(doc, sub) for sub in condition):
                return False
        elif key == "$and":
            if not all(_matches(doc, sub) for sub in condition):
                return False
        else:
            exists = key in doc
            value = doc.get(key)
            if not _match_condition(value, condition, exists):
                return False
    return True


def _apply_update(doc: dict, update: dict, is_insert: bool = False) -> bool:
    modified = False
    if "$setOnInsert" in update and is_insert:
        for k, v in update["$setOnInsert"].items():
            doc[k] = copy.deepcopy(v)
            modified = True
    if "$set" in update:
        for k, v in update["$set"].items():
            if doc.get(k) != v or k not in doc:
                doc[k] = copy.deepcopy(v)
                modified = True
    if "$push" in update:
        for k, v in update["$push"].items():
            lst = doc.setdefault(k, [])
            lst.append(copy.deepcopy(v))
            modified = True
    if "$addToSet" in update:
        for k, v in update["$addToSet"].items():
            lst = doc.setdefault(k, [])
            if v not in lst:
                lst.append(copy.deepcopy(v))
                modified = True
    if "$pull" in update:
        for k, v in update["$pull"].items():
            if isinstance(doc.get(k), list):
                new_list = [item for item in doc[k] if item != v]
                if len(new_list) != len(doc[k]):
                    doc[k] = new_list
                    modified = True
    return modified


def _extract_equality_fields(query: dict) -> dict:
    seed = {}
    for k, v in (query or {}).items():
        if k.startswith("$"):
            continue
        if isinstance(v, dict) and any(op.startswith("$") for op in v):
            continue
        seed[k] = copy.deepcopy(v)
    return seed


class FakeCursor:
    def __init__(self, docs: list[dict], projection: Optional[dict] = None):
        self._docs = docs
        self._projection = projection
        self._sort_spec: list[tuple[str, int]] = []
        self._limit: Optional[int] = None

    def sort(self, key_or_list: Any, direction: int = 1) -> "FakeCursor":
        if isinstance(key_or_list, str):
            self._sort_spec = [(key_or_list, direction)]
        else:
            self._sort_spec = list(key_or_list)
        return self

    def limit(self, n: int) -> "FakeCursor":
        self._limit = n
        return self

    def _materialize(self) -> list[dict]:
        docs = list(self._docs)
        for field, direction in reversed(self._sort_spec):
            reverse = direction < 0
            docs.sort(
                key=lambda d: (d.get(field) is None, d.get(field, "")),
                reverse=reverse,
            )
        if self._limit is not None:
            docs = docs[: self._limit]
        return [_apply_projection(d, self._projection) for d in docs]

    def __iter__(self):
        return iter(self._materialize())

    def __len__(self):
        return len(self._materialize())


class FakeCollection:
    def __init__(self, name: str):
        self.name = name
        self._docs: list[dict] = []

    def clear(self) -> None:
        self._docs.clear()

    def create_index(self, *args, **kwargs) -> str:
        return "fake_index"

    def insert_one(self, doc: dict) -> FakeInsertOneResult:
        stored = copy.deepcopy(doc)
        if "_id" not in stored:
            stored["_id"] = str(uuid.uuid4())
        doc.setdefault("_id", stored["_id"])
        self._docs.append(stored)
        return FakeInsertOneResult(stored["_id"])

    def insert_many(self, docs: Iterable[dict]) -> FakeInsertManyResult:
        ids = []
        for d in docs:
            ids.append(self.insert_one(d).inserted_id)
        return FakeInsertManyResult(ids)

    def find_one(self, query: Optional[dict] = None, projection: Optional[dict] = None) -> Optional[dict]:
        for doc in self._docs:
            if _matches(doc, query):
                return _apply_projection(doc, projection)
        return None

    def find(self, query: Optional[dict] = None, projection: Optional[dict] = None) -> FakeCursor:
        matched = [doc for doc in self._docs if _matches(doc, query)]
        return FakeCursor(matched, projection)

    def count_documents(self, query: Optional[dict] = None) -> int:
        return sum(1 for doc in self._docs if _matches(doc, query))

    def update_one(self, query: dict, update: dict, upsert: bool = False) -> FakeUpdateResult:
        for doc in self._docs:
            if _matches(doc, query):
                modified = _apply_update(doc, update, is_insert=False)
                return FakeUpdateResult(1, 1 if modified else 0)
        if upsert:
            new_doc = _extract_equality_fields(query)
            new_doc["_id"] = str(uuid.uuid4())
            _apply_update(new_doc, update, is_insert=True)
            self._docs.append(new_doc)
            return FakeUpdateResult(0, 1, upserted_id=new_doc["_id"])
        return FakeUpdateResult(0, 0)

    def update_many(self, query: dict, update: dict) -> FakeUpdateResult:
        matched = 0
        modified = 0
        for doc in self._docs:
            if _matches(doc, query):
                matched += 1
                if _apply_update(doc, update, is_insert=False):
                    modified += 1
        return FakeUpdateResult(matched, modified)

    def find_one_and_update(
        self,
        query: dict,
        update: dict,
        return_document: bool = False,
    ) -> Optional[dict]:
        for doc in self._docs:
            if _matches(doc, query):
                before = copy.deepcopy(doc)
                _apply_update(doc, update, is_insert=False)
                return copy.deepcopy(doc) if return_document else before
        return None

    def find_one_and_delete(self, query: dict) -> Optional[dict]:
        for idx, doc in enumerate(self._docs):
            if _matches(doc, query):
                return copy.deepcopy(self._docs.pop(idx))
        return None

    def delete_one(self, query: dict) -> FakeDeleteResult:
        for idx, doc in enumerate(self._docs):
            if _matches(doc, query):
                self._docs.pop(idx)
                return FakeDeleteResult(1)
        return FakeDeleteResult(0)

    def delete_many(self, query: dict) -> FakeDeleteResult:
        before = len(self._docs)
        self._docs = [doc for doc in self._docs if not _matches(doc, query)]
        return FakeDeleteResult(before - len(self._docs))


class FakeAdmin:
    def command(self, name: str) -> dict:
        if name == "ping":
            return {"ok": 1}
        raise ValueError(f"Unsupported admin command: {name}")


class FakeDatabase:
    def __init__(self, name: str = "StudyMate_SystemTest_DB"):
        self.name = name
        self._collections: dict[str, FakeCollection] = {}

    def __getitem__(self, name: str) -> FakeCollection:
        if name not in self._collections:
            self._collections[name] = FakeCollection(name)
        return self._collections[name]

    def reset(self) -> None:
        for col in self._collections.values():
            col.clear()


class FakeMongoClient:
    def __init__(self, *args, **kwargs):
        self.admin = FakeAdmin()
        self._dbs: dict[str, FakeDatabase] = {}

    def __getitem__(self, name: str) -> FakeDatabase:
        if name not in self._dbs:
            self._dbs[name] = FakeDatabase(name)
        return self._dbs[name]
