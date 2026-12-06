import json
import os
from typing import Optional

import firebase_admin
from firebase_admin import credentials, messaging

from database import fcm_tokens_col


def init_firebase():
    #Initializes Firebase Admin SDK once, supporting Render env var or local JSON file.
    if firebase_admin._apps:
        return

    cred_json = os.getenv("FIREBASE_CREDENTIALS_JSON")
    if cred_json:
        cred = credentials.Certificate(json.loads(cred_json))
    elif os.path.exists("firebase-key.json"):
        cred = credentials.Certificate("firebase-key.json")
    else:
        print("WARNING: Firebase credentials not found. Push notifications are disabled.")
        return

    firebase_admin.initialize_app(cred)


def send_push_to_user(
    user_id: str,
    title: str,
    body: str,
    data: Optional[dict] = None,
) -> int:
    #Sends a push notification to all registered devices for a user. Returns success count.
    init_firebase()
    if not firebase_admin._apps:
        return 0

    docs = list(fcm_tokens_col.find({"userId": user_id}, {"token": 1}))
    tokens = [doc["token"] for doc in docs]
    if not tokens:
        return 0

    message = messaging.MulticastMessage(
        notification=messaging.Notification(title=title, body=body),
        data={k: str(v) for k, v in (data or {}).items()},
        tokens=tokens,
    )

    response = messaging.send_each_for_multicast(message)

    #Remove expired or uninstalled app tokens so MongoDB stays clean
    if response.failure_count > 0:
        stale_tokens = []
        for idx, resp in enumerate(response.responses):
            if not resp.success:
                stale_tokens.append(tokens[idx])
        if stale_tokens:
            fcm_tokens_col.delete_many({"userId": user_id, "token": {"$in": stale_tokens}})

    return response.success_count