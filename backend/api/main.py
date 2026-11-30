#!/usr/bin/env python3
import json
import hmac
import os
import time
import secrets
import hashlib
import ipaddress
import base64
import subprocess
import socket
import urllib.request
import urllib.parse
import re
from http.server import ThreadingHTTPServer, BaseHTTPRequestHandler
from pathlib import Path
from urllib.parse import urlparse

from account_store import (
    AccountDataError,
    CLIENT_APPS,
    atomic_write_json,
    load_sessions,
    load_users,
    validate_sessions,
    validate_users,
)

BASE = Path(os.environ.get("FOCUSGATE_BASE", str(Path(__file__).resolve().parents[1])))
WEB = BASE / "web"
PROFILE = BASE / "data" / "profile.json"
UPLOADS = WEB / "uploads"
AVATARS = UPLOADS / "avatars"
UPLOADS.mkdir(parents=True, exist_ok=True)
AVATARS.mkdir(parents=True, exist_ok=True)


MOBILE_ENV = Path(os.environ.get("FOCUSGATE_MOBILE_ENV", str(BASE / "mobile.env")))
CONFIG_ENV = Path(os.environ.get("FOCUSGATE_CONFIG", str(BASE / "config.env")))
FRICTION_BIN = str(Path(__file__).resolve().parents[1] / "server" / "friction")
USERS_FILE = BASE / "data" / "users.json"
SESSIONS_FILE = BASE / "data" / "sessions.json"
SESSION_TTL_SECONDS = 60 * 60 * 24 * 30
TOTP_ISSUER = "FocusGate"
TOTP_DIGITS = 6
TOTP_PERIOD_SECONDS = 30
TOTP_PENDING_TTL_SECONDS = 10 * 60
EMAIL_CODE_TTL_SECONDS = 10 * 60


def read_mobile_key() -> str:
    try:
        for line in MOBILE_ENV.read_text().splitlines():
            if line.startswith("FOCUSGATE_MOBILE_KEY="):
                return line.split("=", 1)[1].strip()
    except Exception:
        pass
    return ""


def read_users() -> dict:
    return load_users(USERS_FILE).data


def write_users(data: dict) -> None:
    validate_users(data)
    atomic_write_json(USERS_FILE, data, 0o600)


def hash_password(password: str, iterations: int = 260000) -> str:
    salt = secrets.token_urlsafe(18)
    digest = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode(),
        salt.encode(),
        iterations,
    ).hex()
    return f"pbkdf2_sha256${iterations}${salt}${digest}"


def current_bearer_token(headers) -> str:
    auth = headers.get("Authorization", "").strip()
    if not auth.lower().startswith("bearer "):
        return ""
    return auth.split(" ", 1)[1].strip()


def session_public_id(token: str) -> str:
    return hashlib.sha256(token.encode()).hexdigest()[:16]


def account_id_for_user(user: dict | None, users_data: dict) -> str:
    if not user:
        return ""
    account_id = str(user.get("account_id", "")).strip()
    return account_id if account_id in users_data.get("users", {}) else ""


def mobile_security_sessions_payload(user: dict | None, headers) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    current_token = current_bearer_token(headers)
    sessions_data = read_sessions()
    sessions = sessions_data.get("sessions", {})

    rows = []
    now = int(time.time())

    for token, item in sessions.items():
        if str(item.get("account_id", "")) != account_id:
            continue

        created_at = int(item.get("created_at", 0) or 0)
        expires_at = int(item.get("expires_at", 0) or 0)

        rows.append({
            "id": session_public_id(token),
            "account_id": account_id,
            "client_app": item.get("client_app"),
            "current": bool(token == current_token),
            "created_at": created_at,
            "expires_at": expires_at,
            "age_seconds": max(0, now - created_at) if created_at else 0,
            "expires_in_seconds": max(0, expires_at - now) if expires_at else 0,
        })

    rows.sort(key=lambda x: (not x["current"], -int(x.get("created_at", 0))))

    return 200, {
        "ok": True,
        "sessions": rows,
    }


def mobile_change_password_payload(user: dict | None, headers, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    current_password = str(body.get("current_password", ""))
    new_password = str(body.get("new_password", ""))

    if not current_password or not new_password:
        return 400, {"ok": False, "error": "current_password and new_password required"}

    if len(new_password) < 8:
        return 400, {"ok": False, "error": "new password must be at least 8 characters"}

    if len(new_password) > 128:
        return 400, {"ok": False, "error": "new password is too long"}

    if current_password == new_password:
        return 400, {"ok": False, "error": "new password must be different"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    users = users_data.get("users", {})

    if not account_id or account_id not in users:
        return 401, {"ok": False, "error": "invalid user"}

    target = users[account_id]

    if not verify_password(current_password, str(target.get("password_hash", ""))):
        return 401, {"ok": False, "error": "current password is incorrect"}

    target["password_hash"] = hash_password(new_password)
    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    # Por seguridad: al cambiar password, revoca todas las sesiones excepto la actual.
    current_token = current_bearer_token(headers)
    sessions_data = read_sessions()
    sessions = sessions_data.get("sessions", {})
    kept = {}

    for token, item in sessions.items():
        if str(item.get("account_id", "")) == account_id and token != current_token:
            continue
        kept[token] = item

    sessions_data["sessions"] = kept
    write_sessions(sessions_data)

    return 200, {
        "ok": True,
        "message": "password updated",
        "revoked_other_sessions": True,
    }


def mobile_revoke_session_payload(user: dict | None, headers, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    session_id = str(body.get("session_id", "")).strip()
    if not session_id:
        return 400, {"ok": False, "error": "session_id required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    current_token = current_bearer_token(headers)
    sessions_data = read_sessions()
    sessions = sessions_data.get("sessions", {})

    removed = False
    kept = {}

    for token, item in sessions.items():
        belongs_to_user = str(item.get("account_id", "")) == account_id
        matches_id = session_public_id(token) == session_id

        if belongs_to_user and matches_id:
            if token == current_token:
                return 400, {"ok": False, "error": "cannot revoke current session here"}
            removed = True
            continue

        kept[token] = item

    if not removed:
        return 404, {"ok": False, "error": "session not found"}

    sessions_data["sessions"] = kept
    write_sessions(sessions_data)

    return 200, {
        "ok": True,
        "message": "session revoked",
    }


def mobile_logout_payload(user: dict | None, headers) -> tuple[int, dict]:
    token = current_bearer_token(headers)
    if not token:
        return 400, {"ok": False, "error": "no bearer token"}

    sessions_data = read_sessions()
    sessions = sessions_data.get("sessions", {})

    if token in sessions:
        sessions.pop(token, None)
        sessions_data["sessions"] = sessions
        write_sessions(sessions_data)

    return 200, {
        "ok": True,
        "message": "logged out",
    }




def normalize_username(value) -> str:
    # Nombre de usuario visible/login: permite unicode y símbolos bonitos,
    # pero quita espacios raros y evita caracteres peligrosos para rutas/logs.
    username = str(value or "").strip()
    username = re.sub(r"\s+", " ", username)
    return username[:40]


def valid_username(username: str) -> bool:
    if len(username) < 2 or len(username) > 40:
        return False

    if username != username.strip():
        return False

    if username in {".", ".."}:
        return False

    for ch in username:
        code = ord(ch)
        if code < 32 or code == 127:
            return False
        if ch in {"/", "\\", "\x00"}:
            return False

    return True


def username_taken(users: dict, new_username: str, account_id: str | None = None) -> bool:
    wanted = str(new_username).casefold()
    for key, user in users.items():
        if account_id is not None and key == account_id:
            continue
        if str(user.get("username", "")).casefold() == wanted:
            return True
    return False


def normalize_email(value) -> str:
    return str(value or "").strip().lower()[:254]


def valid_email(email: str) -> bool:
    if len(email) < 5 or len(email) > 254:
        return False
    return bool(re.fullmatch(r"[^@\s]+@[^@\s]+\.[^@\s]+", email))


def hash_email_code(code: str) -> str:
    return hashlib.sha256(str(code).encode()).hexdigest()


def new_email_code() -> str:
    return str(secrets.randbelow(1_000_000)).zfill(6)


def mobile_account_payload(user: dict | None) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    fresh = users_data.get("users", {}).get(account_id, user)
    profile = read_profile_for_user(fresh)

    return 200, {
        "ok": True,
        "user": user_public(fresh, profile),
        "account": {
            "account_id": account_id,
            "username": str(fresh.get("username", "")),
            "display_name": str(fresh.get("display_name", "")),
            "email": str(fresh.get("email", "")).strip(),
            "email_verified": bool(fresh.get("email_verified", False) and str(fresh.get("email", "")).strip()),
            "pending_email": str(fresh.get("pending_email", "")).strip(),
            "role": str(fresh.get("role", "user")),
        },
    }


def mobile_email_begin_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    current_password = str(body.get("current_password", ""))
    email = normalize_email(body.get("email", ""))

    if not current_password:
        return 400, {"ok": False, "error": "current_password required"}

    if not valid_email(email):
        return 400, {"ok": False, "error": "invalid email"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    ok, err = require_current_password(account_id, current_password, users_data)
    if not ok:
        return 401, {"ok": False, "error": err}

    users = users_data.get("users", {})
    target = users[account_id]

    code = new_email_code()
    now = int(time.time())

    target["pending_email"] = email
    target["email_verification_code_hash"] = hash_email_code(code)
    target["email_verification_created_at"] = now

    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    return 200, {
        "ok": True,
        "pending_email": email,
        "expires_in_seconds": EMAIL_CODE_TTL_SECONDS,

        # Temporal/lab: cuando agreguemos SMTP/ntfy, este campo desaparece.
        "dev_verification_code": code,
    }


def mobile_email_confirm_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    code = normalize_totp_code(body.get("code", body.get("verification_code", "")))
    if len(code) != 6:
        return 400, {"ok": False, "error": "verification code required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    users = users_data.get("users", {})
    target = users.get(account_id, {})

    pending_email = normalize_email(target.get("pending_email", ""))
    code_hash = str(target.get("email_verification_code_hash", "")).strip()
    created_at = int(target.get("email_verification_created_at", 0) or 0)
    now = int(time.time())

    if not pending_email or not code_hash:
        return 400, {"ok": False, "error": "no pending email verification"}

    if created_at and now - created_at > EMAIL_CODE_TTL_SECONDS:
        target.pop("pending_email", None)
        target.pop("email_verification_code_hash", None)
        target.pop("email_verification_created_at", None)
        users[account_id] = target
        users_data["users"] = users
        write_users(users_data)
        return 400, {"ok": False, "error": "email verification expired"}

    if not hmac.compare_digest(code_hash, hash_email_code(code)):
        return 401, {"ok": False, "error": "invalid verification code"}

    target["email"] = pending_email
    target["email_verified"] = True
    target["email_verified_at"] = now
    target.pop("pending_email", None)
    target.pop("email_verification_code_hash", None)
    target.pop("email_verification_created_at", None)

    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    return 200, {
        "ok": True,
        "email": pending_email,
        "email_verified": True,
        "user": user_public(target, read_profile_for_user(target)),
    }


def mobile_username_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    current_password = str(body.get("current_password", ""))
    new_username = normalize_username(body.get("username", body.get("new_username", "")))

    if not current_password:
        return 400, {"ok": False, "error": "current_password required"}

    if not valid_username(new_username):
        return 400, {
            "ok": False,
            "error": "username must be 2-40 chars; no slashes, line breaks or control characters",
        }

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    if new_username.casefold() == str(user.get("username", "")).casefold():
        return 400, {"ok": False, "error": "new username must be different"}

    users = users_data.get("users", {})
    if username_taken(users, new_username, account_id):
        return 409, {"ok": False, "error": "username already exists"}

    ok, err = require_current_password(account_id, current_password, users_data)
    if not ok:
        return 401, {"ok": False, "error": err}

    target = dict(users.get(account_id, {}))
    if not target:
        return 401, {"ok": False, "error": "invalid user"}

    target["username"] = new_username
    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    return 200, {
        "ok": True,
        "account_id": account_id,
        "username": new_username,
        "display_name": str(target.get("display_name", "")),
        "user": user_public(target, read_profile_for_user(target)),
    }


def mobile_2fa_status_payload(user: dict | None) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    return 200, {
        "ok": True,
        "totp_enabled": user_totp_enabled(user),
        "pending": bool(str(user.get("totp_pending_secret", "")).strip()),
        "issuer": TOTP_ISSUER,
        "digits": TOTP_DIGITS,
        "period": TOTP_PERIOD_SECONDS,
    }


def mobile_2fa_begin_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    current_password = str(body.get("current_password", ""))
    if not current_password:
        return 400, {"ok": False, "error": "current_password required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    ok, err = require_current_password(account_id, current_password, users_data)
    if not ok:
        return 401, {"ok": False, "error": err}

    users = users_data.get("users", {})
    target = users[account_id]

    if user_totp_enabled(target):
        return 400, {"ok": False, "error": "2FA is already enabled"}

    secret = new_totp_secret()
    now = int(time.time())

    target["totp_pending_secret"] = secret
    target["totp_pending_created_at"] = now
    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    return 200, {
        "ok": True,
        "secret": secret,
        "otpauth_uri": otpauth_uri(str(target.get("username", "")), secret),
        "expires_in_seconds": TOTP_PENDING_TTL_SECONDS,
        "issuer": TOTP_ISSUER,
        "digits": TOTP_DIGITS,
        "period": TOTP_PERIOD_SECONDS,
    }


def mobile_2fa_confirm_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    code = normalize_totp_code(body.get("totp_code", body.get("code", "")))
    if not code:
        return 400, {"ok": False, "error": "totp_code required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    users = users_data.get("users", {})
    target = users.get(account_id, {})
    secret = str(target.get("totp_pending_secret", "")).strip()
    created_at = int(target.get("totp_pending_created_at", 0) or 0)
    now = int(time.time())

    if not secret:
        return 400, {"ok": False, "error": "no pending 2FA setup"}

    if created_at and now - created_at > TOTP_PENDING_TTL_SECONDS:
        target.pop("totp_pending_secret", None)
        target.pop("totp_pending_created_at", None)
        users[account_id] = target
        users_data["users"] = users
        write_users(users_data)
        return 400, {"ok": False, "error": "pending 2FA setup expired"}

    if not verify_totp_code(secret, code):
        return 401, {"ok": False, "error": "invalid two factor code"}

    target["totp_enabled"] = True
    target["totp_secret"] = secret
    target["totp_enabled_at"] = now
    target.pop("totp_pending_secret", None)
    target.pop("totp_pending_created_at", None)

    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    return 200, {
        "ok": True,
        "totp_enabled": True,
        "message": "2FA enabled",
    }


def mobile_2fa_disable_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    current_password = str(body.get("current_password", ""))
    code = normalize_totp_code(body.get("totp_code", body.get("code", "")))

    if not current_password or not code:
        return 400, {"ok": False, "error": "current_password and totp_code required"}

    users_data = read_users()
    account_id = account_id_for_user(user, users_data)
    if not account_id:
        return 401, {"ok": False, "error": "invalid user"}

    ok, err = require_current_password(account_id, current_password, users_data)
    if not ok:
        return 401, {"ok": False, "error": err}

    users = users_data.get("users", {})
    target = users.get(account_id, {})

    if not user_totp_enabled(target):
        return 400, {"ok": False, "error": "2FA is not enabled"}

    if not verify_totp_code(str(target.get("totp_secret", "")), code):
        return 401, {"ok": False, "error": "invalid two factor code"}

    target["totp_enabled"] = False
    target.pop("totp_secret", None)
    target.pop("totp_enabled_at", None)
    target.pop("totp_pending_secret", None)
    target.pop("totp_pending_created_at", None)

    users[account_id] = target
    users_data["users"] = users
    write_users(users_data)

    return 200, {
        "ok": True,
        "totp_enabled": False,
        "message": "2FA disabled",
    }


def write_sessions(data: dict) -> None:
    validate_sessions(data, set(read_users().get("users", {})))
    atomic_write_json(SESSIONS_FILE, data, 0o600)


def read_sessions() -> dict:
    data = load_sessions(SESSIONS_FILE, set(read_users().get("users", {})))

    now = int(time.time())
    sessions = data.get("sessions", {})
    clean = {}

    for token, item in sessions.items():
        try:
            if int(item.get("expires_at", 0)) > now:
                clean[token] = item
        except Exception:
            pass

    if clean != sessions:
        data["sessions"] = clean
        write_sessions(data)

    return data


def user_totp_enabled(user: dict | None) -> bool:
    if not user:
        return False
    return bool(user.get("totp_enabled", False) and str(user.get("totp_secret", "")).strip())


def user_public(user: dict, profile: dict | None = None) -> dict:
    data = {
        "account_id": user.get("account_id", ""),
        "username": user.get("username", ""),
        "display_name": user.get("display_name", user.get("username", "")),
        "role": user.get("role", "user"),
        "enabled": bool(user.get("enabled", False)),
        "security": {
            "totp_enabled": user_totp_enabled(user),
        },
    }

    email = str(user.get("email", "")).strip()
    data["email"] = email
    data["email_verified"] = bool(user.get("email_verified", False) and email)

    if profile is not None:
        data["profile"] = profile

    return data



def normalize_totp_code(value) -> str:
    return re.sub(r"\D+", "", str(value or ""))[:TOTP_DIGITS]


def new_totp_secret() -> str:
    # 160-bit secret, compatible con apps TOTP.
    return base64.b32encode(secrets.token_bytes(20)).decode("ascii").rstrip("=")


def decode_totp_secret(secret: str) -> bytes:
    clean = re.sub(r"\s+", "", str(secret or "")).upper()
    if not clean:
        raise ValueError("empty secret")
    clean += "=" * ((8 - len(clean) % 8) % 8)
    return base64.b32decode(clean, casefold=True)


def hotp_code(secret: str, counter: int) -> str:
    key = decode_totp_secret(secret)
    msg = int(counter).to_bytes(8, "big")
    digest = hmac.new(key, msg, hashlib.sha1).digest()
    offset = digest[-1] & 0x0F
    binary = int.from_bytes(digest[offset:offset + 4], "big") & 0x7FFFFFFF
    value = binary % (10 ** TOTP_DIGITS)
    return str(value).zfill(TOTP_DIGITS)


def verify_totp_code(secret: str, code, now: int | None = None, window: int = 1) -> bool:
    clean_code = normalize_totp_code(code)
    if len(clean_code) != TOTP_DIGITS:
        return False

    now = int(now or time.time())
    counter = now // TOTP_PERIOD_SECONDS

    for drift in range(-window, window + 1):
        expected = hotp_code(secret, counter + drift)
        if hmac.compare_digest(expected, clean_code):
            return True

    return False


def otpauth_uri(username: str, secret: str) -> str:
    label = urllib.parse.quote(f"{TOTP_ISSUER}:{username}")
    issuer = urllib.parse.quote(TOTP_ISSUER)
    return (
        f"otpauth://totp/{label}"
        f"?secret={urllib.parse.quote(secret)}"
        f"&issuer={issuer}"
        f"&algorithm=SHA1"
        f"&digits={TOTP_DIGITS}"
        f"&period={TOTP_PERIOD_SECONDS}"
    )


def require_current_password(account_id: str, password: str, users_data: dict) -> tuple[bool, str]:
    users = users_data.get("users", {})
    target = users.get(account_id)
    if not target:
        return False, "invalid user"

    if not verify_password(password, str(target.get("password_hash", ""))):
        return False, "current password is incorrect"

    return True, ""


def verify_password(password: str, password_hash: str) -> bool:
    try:
        algo, iterations, salt, expected = password_hash.split("$", 3)
        if algo != "pbkdf2_sha256":
            return False

        digest = hashlib.pbkdf2_hmac(
            "sha256",
            password.encode(),
            salt.encode(),
            int(iterations),
        ).hex()

        return hmac.compare_digest(digest, expected)
    except Exception:
        return False


def read_profile_for_user(user: dict | None = None) -> dict:
    if not user:
        return read_profile()

    profile_path = str(user.get("profile_path", "profile.json")).strip() or "profile.json"
    profile_path = profile_path.lstrip("/")

    # Evita path traversal simple.
    if ".." in Path(profile_path).parts:
        raise ValueError("invalid profile path")

    target = BASE / "data" / profile_path
    if not target.exists():
        return read_profile()

    return json.loads(target.read_text())


def issue_session(account_id: str, client_app: str) -> str:
    if not isinstance(client_app, str) or client_app not in CLIENT_APPS:
        raise AccountDataError("invalid session client_app")
    token = secrets.token_urlsafe(32)
    now = int(time.time())

    data = read_sessions()
    data.setdefault("sessions", {})
    data["sessions"][token] = {
        "account_id": account_id,
        "client_app": client_app,
        "created_at": now,
        "expires_at": now + SESSION_TTL_SECONDS,
    }

    write_sessions(data)
    return token


def identity_from_bearer(headers) -> tuple[dict, dict] | None:
    auth = headers.get("Authorization", "").strip()
    if not auth.lower().startswith("bearer "):
        return None

    token = auth.split(" ", 1)[1].strip()
    if not token:
        return None

    sessions = read_sessions().get("sessions", {})
    item = sessions.get(token)
    if not item:
        return None

    account_id = str(item.get("account_id", ""))
    user = read_users().get("users", {}).get(account_id)

    if not user or not user.get("enabled", False):
        return None

    return user, item


def user_from_bearer(headers) -> dict | None:
    identity = identity_from_bearer(headers)
    return identity[0] if identity else None


def mobile_me_payload(user: dict | None, session: dict | None) -> dict:
    if not user:
        return {"ok": True, "legacy_key": True, "user": None}
    return {
        "ok": True,
        "user": user_public(user, read_profile_for_user(user)),
        "client_app": session.get("client_app") if session else None,
    }


def mobile_login_payload(body: dict) -> tuple[int, dict]:
    if not isinstance(body, dict):
        return 400, {"ok": False, "error": "JSON object required"}
    if "client_app" not in body:
        return 400, {"ok": False, "error_code": "client_app_required", "error": "client_app required"}
    client_app = body["client_app"]
    if not isinstance(client_app, str) or client_app not in CLIENT_APPS:
        return 400, {"ok": False, "error_code": "invalid_client_app", "error": "unsupported client_app"}
    username = str(body.get("username", "")).strip()
    password = str(body.get("password", ""))
    totp_code = normalize_totp_code(body.get("totp_code", body.get("code", "")))

    if not username or not password:
        return 400, {"ok": False, "error": "username and password required"}

    user_store = load_users(USERS_FILE)
    account_id = user_store.username_index.get(username.casefold(), "")
    user = user_store.data.get("users", {}).get(account_id)
    if not user or not user.get("enabled", False):
        return 401, {"ok": False, "error": "invalid credentials"}

    if not verify_password(password, str(user.get("password_hash", ""))):
        return 401, {"ok": False, "error": "invalid credentials"}

    if user_totp_enabled(user):
        if not totp_code:
            return 401, {
                "ok": False,
                "error": "two factor code required",
                "two_factor_required": True,
            }

        if not verify_totp_code(str(user.get("totp_secret", "")), totp_code):
            return 401, {
                "ok": False,
                "error": "invalid two factor code",
                "two_factor_required": True,
            }

    token = issue_session(account_id, client_app)
    profile = read_profile_for_user(user)

    return 200, {
        "ok": True,
        "token": token,
        "client_app": client_app,
        "user": user_public(user, profile),
        "state": mobile_status_payload(user),
    }


def run_json_command(cmd: list[str]) -> dict:
    code, out = run(cmd)
    if code != 0:
        raise RuntimeError(out)
    return json.loads(out)




def run(cmd: list[str]) -> tuple[int, str]:
    p = subprocess.run(cmd, text=True, capture_output=True)
    return p.returncode, (p.stdout or "") + (p.stderr or "")


def friction_json() -> dict:
    code, out = run([FRICTION_BIN, "json"])
    if code != 0:
        raise RuntimeError(out)
    return json.loads(out)


def pass_request_command(body: dict) -> tuple[list[str] | None, tuple[int, dict] | None]:
    if not isinstance(body, dict):
        return None, (400, {"ok": False, "error_code": "invalid_pass_request", "error": "JSON object required"})
    reason = str(body.get("reason", "")).strip()
    allowed = ["social", "nsfw", "streaming", "gaming", "shopping"]
    categories = body.get("categories")
    if not isinstance(categories, list) or not categories or any(not isinstance(item, str) for item in categories):
        return None, (400, {"ok": False, "error_code": "invalid_pass_categories", "error": "Selecciona al menos una categoría válida."})
    if len(categories) != len(set(categories)) or any(item not in allowed for item in categories):
        return None, (400, {"ok": False, "error_code": "invalid_pass_categories", "error": "Las categorías deben ser válidas y no repetirse."})
    cmd = [FRICTION_BIN, "pass", "multi", "--categories", ",".join(categories)]
    duration = body.get("duration_minutes")
    until_cutoff = body.get("until_cutoff", False)
    if not isinstance(until_cutoff, bool):
        return None, (422, {"ok": False, "error_code": "invalid_until_cutoff", "error": "until_cutoff must be boolean"})

    if duration is not None and until_cutoff:
        return None, (422, {"ok": False, "error_code": "conflicting_duration", "error": "Elige una duración o el sello hasta el cierre automático, no ambos."})

    if duration is not None:
        if isinstance(duration, bool) or not isinstance(duration, int):
            return None, (422, {"ok": False, "error_code": "invalid_duration", "error": "La duración debe ser un número entero de minutos."})
        cmd.extend(["--duration-minutes", str(duration)])

    if until_cutoff:
        cmd.append("--until-cutoff")

    request_id = str(body.get("request_id", "")).strip() or secrets.token_hex(12)
    request_id = re.sub(r"[^A-Za-z0-9._:-]", "", request_id)[:80]
    cmd.extend(["--request-id", request_id])
    if reason:
        cmd.append(reason)
    return cmd, None


def pass_request_payload(body: dict, include_state: bool = False, user: dict | None = None) -> tuple[int, dict]:
    cmd, validation_error = pass_request_command(body)
    if validation_error:
        return validation_error

    code, out = run(cmd or [])
    payload = {"ok": code == 0, "output": out}
    if include_state:
        payload["state"] = mobile_status_payload(user)

    if code == 0:
        return 200, payload

    error_code = "pass_request_denied"
    error = out.strip() or "El servidor rechazó el pass."
    match = re.search(r"FocusGateError:([a-z0-9_]+):(.+)", out)
    if match:
        error_code = match.group(1)
        error = match.group(2).strip()
    elif "already active" in out:
        error_code = "pass_already_active"
        error = "Ya existe un pass activo o en negociación."
    elif "daily pass limit" in out:
        error_code = "credits_exhausted"
        error = "Ya utilizaste todas tus llaves disponibles hoy."
    elif "cutoff" in out:
        error_code = "cutoff_reached"
        error = "El corte diario ya no permite abrir este pass."

    payload.update({"error_code": error_code, "error": error})
    return (422 if error_code.startswith("invalid_") or error_code in {"duration_too_short", "duration_above_budget"} else 409), payload




def read_profile() -> dict:
    return json.loads(PROFILE.read_text())

def is_safe_remote_url(url: str) -> bool:
    parsed = urllib.parse.urlparse(url)

    if parsed.scheme not in ("http", "https"):
        return False

    if not parsed.hostname:
        return False

    host = parsed.hostname

    try:
        infos = socket.getaddrinfo(host, None)
        for info in infos:
            ip = ipaddress.ip_address(info[4][0])
            if ip.is_private or ip.is_loopback or ip.is_link_local or ip.is_multicast or ip.is_reserved:
                return False
    except Exception:
        return False

    return True


def add_avatar_blob(current: dict, blob: bytes, ext: str, source: str = "upload") -> dict:
    max_size = 3 * 1024 * 1024
    if len(blob) > max_size:
        raise ValueError("Avatar is too large. Max size is 3 MB.")

    from datetime import datetime
    stamp = datetime.now().strftime("%Y%m%d-%H%M%S")
    filename = f"avatar-{source}-{stamp}.{ext}"
    target = AVATARS / filename
    target.write_bytes(blob)

    avatar_url = f"/uploads/avatars/{filename}"

    history = current.get("avatar_history", [])
    if not isinstance(history, list):
        history = []

    history.insert(0, {
        "url": avatar_url,
        "filename": filename,
        "created_at": stamp,
        "source": source,
    })

    current["avatar"] = avatar_url
    current["avatar_history"] = history[:12]
    PROFILE.write_text(json.dumps(current, ensure_ascii=False, indent=2) + "\n")
    return current


def save_avatar_from_url(url: str, current: dict | None = None) -> dict:
    url = str(url or "").strip()

    if not is_safe_remote_url(url):
        raise ValueError("Avatar URL must be a safe public http(s) image URL.")

    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": "FocusGate/0.1",
            "Accept": "image/png,image/jpeg,image/webp,image/svg+xml",
        },
    )

    with urllib.request.urlopen(req, timeout=8) as res:
        content_type = (res.headers.get("Content-Type") or "").split(";")[0].strip().lower()
        blob = res.read(3 * 1024 * 1024 + 1)

    mime_to_ext = {
        "image/png": "png",
        "image/jpeg": "jpg",
        "image/jpg": "jpg",
        "image/webp": "webp",
        "image/svg+xml": "svg",
    }

    if content_type not in mime_to_ext:
        raise ValueError(f"Unsupported image type: {content_type or 'unknown'}")

    current = current or read_profile()
    return add_avatar_blob(current, blob, mime_to_ext[content_type], source="url")



def save_avatar(data: dict) -> dict:
    current = read_profile()

    raw = str(data.get("data_url", ""))
    if not raw.startswith("data:"):
        raise ValueError("Invalid avatar data.")

    match = re.match(r"^data:(image/(png|jpeg|jpg|webp|svg\+xml));base64,(.+)$", raw, re.DOTALL)
    if not match:
        raise ValueError("Avatar must be PNG, JPG, WEBP or SVG.")

    ext = match.group(2).replace("jpeg", "jpg").replace("svg+xml", "svg")
    b64 = match.group(3)
    blob = base64.b64decode(b64, validate=True)

    return add_avatar_blob(current, blob, ext, source="upload")





def focusgate_dev_payload() -> dict:
    env = {}

    try:
        with open(CONFIG_ENV, "r", encoding="utf-8") as f:
            for raw in f:
                line = raw.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue

                key, value = line.split("=", 1)
                env[key.strip()] = value.strip().strip('"').strip("'")
    except Exception:
        env = {}

    enabled = env.get("FOCUSGATE_DEV_MODE", "0") == "1"

    return {
        "enabled": enabled,
        "delay_seconds": int(env.get("FOCUSGATE_DEV_DELAY_SECONDS", "0") or "0"),
        "duration_minutes": int(env.get("FOCUSGATE_DEV_DURATION_MINUTES", "0") or "0"),
    }



def profile_file_for_user(user: dict | None = None) -> Path:
    if not user:
        return PROFILE

    profile_path = str(user.get("profile_path", "profile.json")).strip() or "profile.json"
    profile_path = profile_path.lstrip("/")

    if ".." in Path(profile_path).parts:
        raise ValueError("invalid profile path")

    return BASE / "data" / profile_path


def save_profile_for_user(user: dict | None, profile: dict) -> dict:
    target = profile_file_for_user(user)
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(profile, ensure_ascii=False, indent=2) + "\n")
    os.chmod(target, 0o644)
    return profile


def clean_profile_text(value, max_len: int = 1200) -> str:
    text = str(value).replace("\x00", "").strip()
    return text[:max_len]




def avatar_file_response(path_value: str) -> tuple[int, bytes, str]:
    avatar = str(path_value or "").strip()

    if not avatar.startswith("/uploads/"):
        return 400, b"invalid avatar", "text/plain; charset=utf-8"

    rel = avatar.lstrip("/")
    target = WEB / rel

    try:
        target = target.resolve()
        uploads_root = UPLOADS.resolve()
    except Exception:
        return 400, b"invalid avatar", "text/plain; charset=utf-8"

    if not str(target).startswith(str(uploads_root)):
        return 403, b"forbidden", "text/plain; charset=utf-8"

    if not target.exists() or not target.is_file():
        return 404, b"not found", "text/plain; charset=utf-8"

    ext = target.suffix.lower()
    content_type = {
        ".jpg": "image/jpeg",
        ".jpeg": "image/jpeg",
        ".png": "image/png",
        ".webp": "image/webp",
    }.get(ext, "application/octet-stream")

    return 200, target.read_bytes(), content_type


def mobile_upload_avatar_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    image_b64 = str(body.get("image_base64", "")).strip()
    ext = str(body.get("ext", "jpg")).lower().strip().lstrip(".")

    if ext not in {"jpg", "jpeg", "png", "webp"}:
        return 400, {"ok": False, "error": "invalid image type"}

    if not image_b64:
        return 400, {"ok": False, "error": "missing image"}

    try:
        blob = base64.b64decode(image_b64, validate=True)
    except Exception:
        return 400, {"ok": False, "error": "invalid image"}

    # 5 MiB máximo para evitar subir monstruos.
    if len(blob) > 5 * 1024 * 1024:
        return 400, {"ok": False, "error": "image too large"}

    profile = read_profile_for_user(user)

    # Reusa el sistema existente de avatar_history.
    profile = add_avatar_blob(profile, blob, ext, source="android")

    # Mantén máximo 3 avatars recientes.
    history = profile.get("avatar_history", [])
    if isinstance(history, list):
        profile["avatar_history"] = history[:3]

    save_profile_for_user(user, profile)

    return 200, {
        "ok": True,
        "profile": profile,
        "state": mobile_status_payload(user),
    }


def mobile_update_profile_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    profile = read_profile_for_user(user)

    allowed = {
        "display_name": 80,
        "preferred_name": 80,
        "pronouns": 80,
        "subtitle": 220,
        "description": 1200,
        "note": 500,
        "identity_phrase": 280,
        "theme": 80,
        "accent": 80,
    }

    changed = False

    for field, max_len in allowed.items():
        if field in body:
            profile[field] = clean_profile_text(body.get(field, ""), max_len)
            changed = True

    if not changed:
        return 400, {"ok": False, "error": "nothing to update"}

    save_profile_for_user(user, profile)

    return 200, {
        "ok": True,
        "profile": profile,
        "state": mobile_status_payload(user),
    }


def mobile_select_avatar_payload(user: dict | None, body: dict) -> tuple[int, dict]:
    if not user:
        return 401, {"ok": False, "error": "login required"}

    avatar = clean_profile_text(body.get("avatar", body.get("url", "")), 500)

    if not avatar.startswith("/uploads/"):
        return 400, {"ok": False, "error": "invalid avatar"}

    profile = read_profile_for_user(user)
    current = profile.get("avatar", "")

    allowed_urls = set()
    if isinstance(current, str) and current.startswith("/uploads/"):
        allowed_urls.add(current)

    history = profile.get("avatar_history", [])
    if isinstance(history, list):
        for item in history:
            if isinstance(item, dict):
                url = str(item.get("url", ""))
                if url.startswith("/uploads/"):
                    allowed_urls.add(url)

    if avatar not in allowed_urls:
        return 400, {"ok": False, "error": "avatar not in history"}

    profile["avatar"] = avatar

    if isinstance(history, list):
        selected = []
        rest = []

        for item in history:
            if isinstance(item, dict) and item.get("url") == avatar:
                selected.append(item)
            else:
                rest.append(item)

        if selected:
            profile["avatar_history"] = selected + rest

    save_profile_for_user(user, profile)

    return 200, {
        "ok": True,
        "profile": profile,
        "state": mobile_status_payload(user),
    }


def mobile_status_payload(user: dict | None = None) -> dict:
    status = friction_json()
    status["profile"] = read_profile_for_user(user)

    score = {}
    quests = {}

    try:
        score = run_json_command([FRICTION_BIN, "score-json"])
    except Exception as e:
        score = {"ok": False, "error": str(e)}

    try:
        quests = run_json_command([FRICTION_BIN, "quests-json"])
    except Exception as e:
        quests = {"ok": False, "error": str(e)}

    return {
        "ok": True,
        "api_contract_version": 2,
        "status": status,
        "score": score,
        "quests": quests,
        "dev": focusgate_dev_payload(),
    }


def save_profile(data: dict) -> dict:
    current = read_profile()

    allowed = {
        "display_name",
        "preferred_name",
        "pronouns",
        "subtitle",
        "description",
        "note",
        "avatar",
        "theme",
        "accent",
        "identity_phrase",
    }

    clean = {}
    for key in allowed:
        if key in data:
            value = str(data.get(key, "")).strip()
            clean[key] = value[:1200]

    current.update(clean)

    avatar = str(current.get("avatar", "")).strip()
    if avatar.startswith("http://") or avatar.startswith("https://"):
        current = save_avatar_from_url(avatar, current)
    else:
        PROFILE.write_text(json.dumps(current, ensure_ascii=False, indent=2) + "\n")

    return current


class Handler(BaseHTTPRequestHandler):
    server_version = "FocusGate/0.1"

    def send_json(self, data, status=200):
        body = json.dumps(data, ensure_ascii=False, indent=2).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        try:
            self.end_headers()
            self.wfile.write(body)
        except (BrokenPipeError, ConnectionResetError):
            # The client already left. Do not attempt a second HTTP response
            # or turn a completed operation into a misleading 500.
            self.close_connection = True

    def require_mobile_auth(self) -> bool:
        self.current_user = None
        self.current_session = None

        identity = identity_from_bearer(self.headers)
        if identity:
            self.current_user, self.current_session = identity
            return True

        expected = read_mobile_key()
        provided = self.headers.get("X-FocusGate-Mobile-Key", "").strip()

        if expected and provided and hmac.compare_digest(expected, provided):
            return True

        self.send_json({"ok": False, "error": "unauthorized"}, 401)
        return False

    def require_client(self, client_app: str) -> bool:
        """Authenticate first; authorize using persisted session provenance, never a header/body claim.

        Legacy bearers and shared mobile keys cannot satisfy an app-specific requirement.
        This labels authenticated sessions, not trusted binaries or a full scopes system.
        """
        if not isinstance(client_app, str) or client_app not in CLIENT_APPS:
            raise ValueError("unsupported required client")
        if not self.require_mobile_auth():
            return False
        session = self.current_session
        if session is not None and session.get("client_app") == client_app:
            return True
        self.send_json({"ok": False, "error_code": "client_app_forbidden", "error": "client session required"}, 403)
        return False

    def read_body(self):
        length = int(self.headers.get("Content-Length", "0") or "0")
        if length <= 0:
            return {}
        raw = self.rfile.read(length).decode()
        return json.loads(raw) if raw.strip() else {}

    def do_GET(self):
        path = urlparse(self.path).path

        try:
            if path == "/api/mobile/avatar":
                parsed_avatar_url = urllib.parse.urlparse(self.path)
                query = urllib.parse.parse_qs(parsed_avatar_url.query)
                avatar_path = query.get("path", [""])[0]
                status, blob, content_type = avatar_file_response(avatar_path)

                self.send_response(status)
                self.send_header("Content-Type", content_type)
                self.send_header("Cache-Control", "no-store")
                self.send_header("Content-Length", str(len(blob)))
                self.end_headers()
                self.wfile.write(blob)
                return

            if path == "/api/mobile/status":
                if not self.require_mobile_auth():
                    return
                return self.send_json(mobile_status_payload(getattr(self, "current_user", None)))

            if path == "/api/mobile/me":
                if not self.require_mobile_auth():
                    return
                return self.send_json(mobile_me_payload(self.current_user, self.current_session))

            if path == "/api/mobile/account":
                if not self.require_mobile_auth():
                    return
                status, payload = mobile_account_payload(getattr(self, "current_user", None))
                return self.send_json(payload, status)

            if path == "/api/mobile/security/sessions":
                if not self.require_mobile_auth():
                    return
                status, payload = mobile_security_sessions_payload(getattr(self, "current_user", None), self.headers)
                return self.send_json(payload, status)

            if path == "/api/mobile/security/2fa/status":
                if not self.require_mobile_auth():
                    return
                status, payload = mobile_2fa_status_payload(getattr(self, "current_user", None))
                return self.send_json(payload, status)


            if path == "/api/status":
                data = friction_json()
                data["profile"] = read_profile()
                return self.send_json(data)

            if path == "/api/profile":
                return self.send_json(read_profile())

            if path == "/api/today":
                code, out = run([FRICTION_BIN, "today"])
                return self.send_json({"ok": code == 0, "output": out}, 200 if code == 0 else 500)

            if path == "/api/rewards":
                code, out = run([FRICTION_BIN, "rewards"])
                return self.send_json({"ok": code == 0, "output": out}, 200 if code == 0 else 500)

            if path == "/api/quests":
                code, out = run([FRICTION_BIN, "quests-json"])
                if code != 0:
                    return self.send_json({"ok": False, "output": out}, 500)
                return self.send_json(json.loads(out))

            if path == "/api/score":
                code, out = run([FRICTION_BIN, "score-json"])
                if code != 0:
                    return self.send_json({"ok": False, "output": out}, 500)
                return self.send_json(json.loads(out))

            if path == "/api/history":
                code, out = run([FRICTION_BIN, "history", "20"])
                return self.send_json({"ok": code == 0, "output": out}, 200 if code == 0 else 500)

            if path == "/" or path == "/index.html":
                return self.serve_file(WEB / "index.html", "text/html; charset=utf-8")

            if path.startswith("/assets/"):
                return self.serve_file(WEB / path.lstrip("/"), guess_type(path))

            if path.startswith("/uploads/"):
                return self.serve_file(WEB / path.lstrip("/"), guess_type(path))

            if path == "/manifest.webmanifest":
                return self.serve_file(WEB / "manifest.webmanifest", "application/manifest+json; charset=utf-8")

            if path == "/sw.js":
                return self.serve_file(WEB / "sw.js", "application/javascript; charset=utf-8")

            if path in ["/style.css", "/app.js"]:
                return self.serve_file(WEB / path.lstrip("/"), guess_type(path))

            return self.send_json({"ok": False, "error": "not found"}, 404)

        except AccountDataError as e:
            self.log_error("account storage unavailable: %s", str(e))
            return self.send_json({"ok": False, "error": "account storage unavailable"}, 503)
        except Exception as e:
            return self.send_json({"ok": False, "error": str(e)}, 500)

    def do_POST(self):
        path = urlparse(self.path).path

        try:
            body = self.read_body()

            if path == "/api/mobile/login":
                status, payload = mobile_login_payload(body)
                return self.send_json(payload, status)

            if path.startswith("/api/mobile/"):
                if not self.require_mobile_auth():
                    return

                if path == "/api/mobile/profile":
                    status, payload = mobile_update_profile_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/profile/avatar/select":
                    status, payload = mobile_select_avatar_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/profile/avatar/upload":
                    status, payload = mobile_upload_avatar_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/status":
                    return self.send_json(mobile_status_payload(getattr(self, "current_user", None)))

                if path in {"/api/mobile/schedule", "/api/mobile/schedule/bootstrap"}:
                    command = "schedule-bootstrap" if path.endswith("/bootstrap") else "schedule-set"
                    code, out = run([FRICTION_BIN, command, json.dumps(body)])
                    error = next((line.split(":", 2) for line in out.splitlines()
                                  if line.startswith("FocusGateError:")), None)
                    payload = {"ok": code == 0}
                    if error:
                        payload.update(error_code=error[1], error=error[2])
                    elif code:
                        payload["error"] = "No se pudo aplicar el horario en Pi-hole; se reintentará la reconciliación."
                    if code == 0:
                        payload["state"] = mobile_status_payload(getattr(self, "current_user", None))
                    return self.send_json(payload, 200 if code == 0 else (403 if error and error[1] == "schedule_pass_required" else 400 if error else 503))

                if path == "/api/mobile/security/password":
                    status, payload = mobile_change_password_payload(getattr(self, "current_user", None), self.headers, body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/account/email/begin":
                    status, payload = mobile_email_begin_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/account/email/confirm":
                    status, payload = mobile_email_confirm_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/account/username":
                    status, payload = mobile_username_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/security/2fa/begin":
                    status, payload = mobile_2fa_begin_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/security/2fa/confirm":
                    status, payload = mobile_2fa_confirm_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/security/2fa/disable":
                    status, payload = mobile_2fa_disable_payload(getattr(self, "current_user", None), body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/security/sessions/revoke":
                    status, payload = mobile_revoke_session_payload(getattr(self, "current_user", None), self.headers, body)
                    return self.send_json(payload, status)

                if path == "/api/mobile/logout":
                    status, payload = mobile_logout_payload(getattr(self, "current_user", None), self.headers)
                    return self.send_json(payload, status)


                if path == "/api/mobile/seal":
                    code, out = run([FRICTION_BIN, "seal"])
                    return self.send_json({"ok": code == 0, "output": out, "state": mobile_status_payload(getattr(self, "current_user", None))}, 200 if code == 0 else 500)

                if path == "/api/mobile/cancel":
                    code, out = run([FRICTION_BIN, "cancel"])
                    return self.send_json({"ok": code == 0, "output": out, "state": mobile_status_payload(getattr(self, "current_user", None))}, 200 if code == 0 else 500)

                if path == "/api/mobile/pass":
                    status, payload = pass_request_payload(
                        body,
                        include_state=True,
                        user=getattr(self, "current_user", None),
                    )
                    return self.send_json(payload, status)

                if path == "/api/mobile/review":
                    outcome = str(body.get("outcome", "")).strip()
                    note = str(body.get("note", "")).strip()
                    if outcome not in {"yes", "mixed", "auto"}:
                        return self.send_json({"ok": False, "error": "outcome must be yes, mixed or auto"}, 400)

                    cmd = [FRICTION_BIN, "review", outcome]
                    if note:
                        cmd.append(note)

                    code, out = run(cmd)
                    return self.send_json({"ok": code == 0, "output": out, "state": mobile_status_payload(getattr(self, "current_user", None))}, 200 if code == 0 else 500)

                return self.send_json({"ok": False, "error": "not found"}, 404)

            if path == "/api/profile":
                updated = save_profile(body)
                return self.send_json({"ok": True, "profile": updated})

            if path == "/api/profile/avatar":
                updated = save_avatar(body)
                return self.send_json({"ok": True, "profile": updated})

            if path == "/api/profile/avatar/url":
                updated = save_avatar_from_url(str(body.get("url", "")))
                return self.send_json({"ok": True, "profile": updated})

            if path == "/api/profile/avatar/select":
                avatar = str(body.get("avatar", "")).strip()
                current = read_profile()
                allowed = [item.get("url") for item in current.get("avatar_history", []) if isinstance(item, dict)]
                allowed.append("/assets/avatar.svg")
                if avatar not in allowed:
                    return self.send_json({"ok": False, "error": "avatar not in history"}, 400)
                current["avatar"] = avatar
                PROFILE.write_text(json.dumps(current, ensure_ascii=False, indent=2) + "\n")
                return self.send_json({"ok": True, "profile": current})

            if path == "/api/seal":
                code, out = run([FRICTION_BIN, "seal"])
                return self.send_json({"ok": code == 0, "output": out}, 200 if code == 0 else 500)

            if path == "/api/cancel":
                code, out = run([FRICTION_BIN, "cancel"])
                return self.send_json({"ok": code == 0, "output": out}, 200 if code == 0 else 500)

            if path == "/api/review":
                outcome = str(body.get("outcome", "")).strip()
                note = str(body.get("note", "")).strip()
                if outcome not in {"yes", "mixed", "auto"}:
                    return self.send_json({"ok": False, "error": "outcome must be yes, mixed or auto"}, 400)

                cmd = [FRICTION_BIN, "review", outcome]
                if note:
                    cmd.append(note)

                code, out = run(cmd)
                return self.send_json({"ok": code == 0, "output": out}, 200 if code == 0 else 500)

            if path == "/api/pass":
                status, payload = pass_request_payload(body)
                return self.send_json(payload, status)

            return self.send_json({"ok": False, "error": "not found"}, 404)

        except AccountDataError as e:
            self.log_error("account storage unavailable: %s", str(e))
            return self.send_json({"ok": False, "error": "account storage unavailable"}, 503)
        except Exception as e:
            return self.send_json({"ok": False, "error": str(e)}, 500)

    def serve_file(self, path: Path, content_type: str):
        if not path.exists() or not path.is_file():
            return self.send_json({"ok": False, "error": "file not found"}, 404)
        body = path.read_bytes()
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Cache-Control", "no-store")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, fmt, *args):
        print(f"[FocusGate] {self.address_string()} {fmt % args}")


def guess_type(path: str) -> str:
    if path.endswith(".css"):
        return "text/css; charset=utf-8"
    if path.endswith(".js"):
        return "application/javascript; charset=utf-8"
    if path.endswith(".svg"):
        return "image/svg+xml"
    if path.endswith(".png"):
        return "image/png"
    if path.endswith(".jpg") or path.endswith(".jpeg"):
        return "image/jpeg"
    if path.endswith(".webp"):
        return "image/webp"
    return "application/octet-stream"


if __name__ == "__main__":
    bind = os.environ.get("FOCUSGATE_BIND", "127.0.0.1")
    port = int(os.environ.get("FOCUSGATE_PORT", "8765"))
    server = ThreadingHTTPServer((bind, port), Handler)
    print(f"FocusGate API listening on http://{bind}:{port}")
    server.serve_forever()
