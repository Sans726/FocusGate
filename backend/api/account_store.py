from __future__ import annotations

import json
import os
import tempfile
import uuid
from dataclasses import dataclass
from pathlib import Path


SCHEMA_VERSION = 2
CLIENT_APPS = frozenset({"focusgate", "compass"})


class AccountDataError(RuntimeError):
    """Raised when account persistence is missing, corrupt, or inconsistent."""


@dataclass(frozen=True)
class UserStore:
    data: dict
    username_index: dict[str, str]


def _read_json(path: Path) -> dict:
    try:
        raw = path.read_text(encoding="utf-8")
    except OSError as exc:
        raise AccountDataError(f"cannot read {path.name}") from exc
    try:
        data = json.loads(raw, object_pairs_hook=_reject_duplicate_keys)
    except (TypeError, json.JSONDecodeError) as exc:
        raise AccountDataError(f"invalid JSON in {path.name}") from exc
    if not isinstance(data, dict):
        raise AccountDataError(f"invalid root in {path.name}")
    return data


def _reject_duplicate_keys(pairs: list[tuple[str, object]]) -> dict:
    result = {}
    for key, value in pairs:
        if key in result:
            raise AccountDataError("duplicate JSON key")
        result[key] = value
    return result


def canonical_uuid(value: object) -> str:
    text = str(value or "").strip()
    try:
        parsed = uuid.UUID(text)
    except (ValueError, AttributeError, TypeError) as exc:
        raise AccountDataError("invalid account_id") from exc
    if str(parsed) != text:
        raise AccountDataError("account_id must be a canonical UUID")
    return text


def validate_users(data: dict) -> UserStore:
    if data.get("schema_version") != SCHEMA_VERSION:
        raise AccountDataError("unsupported users schema")
    users = data.get("users")
    if not isinstance(users, dict):
        raise AccountDataError("users must be an object")

    index: dict[str, str] = {}
    for key, user in users.items():
        account_id = canonical_uuid(key)
        if not isinstance(user, dict) or canonical_uuid(user.get("account_id")) != account_id:
            raise AccountDataError("user account_id does not match its key")
        username = str(user.get("username", "")).strip()
        if (
            len(username) < 2 or len(username) > 40 or
            username != str(user.get("username", "")) or
            any(ord(char) < 32 or ord(char) == 127 or char in {"/", "\\", "\x00"} for char in username)
        ):
            raise AccountDataError("invalid username")
        folded = username.casefold()
        if folded in index:
            raise AccountDataError("duplicate case-insensitive username")
        index[folded] = account_id
    return UserStore(data=data, username_index=index)


def load_users(path: Path) -> UserStore:
    return validate_users(_read_json(path))


def validate_sessions(data: dict, valid_account_ids: set[str] | None = None) -> dict:
    if data.get("schema_version") != SCHEMA_VERSION:
        raise AccountDataError("unsupported sessions schema")
    sessions = data.get("sessions")
    if not isinstance(sessions, dict):
        raise AccountDataError("sessions must be an object")
    for token, session in sessions.items():
        if not isinstance(token, str) or not token or not isinstance(session, dict):
            raise AccountDataError("invalid session entry")
        account_id = canonical_uuid(session.get("account_id"))
        if valid_account_ids is not None and account_id not in valid_account_ids:
            raise AccountDataError("session references an unknown account")
        # Missing provenance is tolerated only for existing legacy sessions. Never guess an app.
        if "client_app" in session:
            client = session["client_app"]
            if not isinstance(client, str) or client not in CLIENT_APPS:
                raise AccountDataError("invalid session client_app")
        for field in ("created_at", "expires_at"):
            value = session.get(field)
            if isinstance(value, bool) or not isinstance(value, int):
                raise AccountDataError(f"session {field} must be an integer")
    return data


def load_sessions(path: Path, valid_account_ids: set[str] | None = None) -> dict:
    return validate_sessions(_read_json(path), valid_account_ids)


def atomic_write_json(path: Path, data: dict, mode: int | None = None) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    previous = path.stat() if path.exists() else None
    final_mode = mode if mode is not None else (previous.st_mode & 0o777 if previous else 0o600)
    fd, temp_name = tempfile.mkstemp(prefix=f".{path.name}.", suffix=".tmp", dir=path.parent)
    temp = Path(temp_name)
    try:
        if previous is not None:
            os.fchown(fd, previous.st_uid, previous.st_gid)
        os.fchmod(fd, final_mode)
        with os.fdopen(fd, "w", encoding="utf-8") as handle:
            json.dump(data, handle, ensure_ascii=False, indent=2)
            handle.write("\n")
            handle.flush()
            os.fsync(handle.fileno())
        os.replace(temp, path)
        directory_fd = os.open(path.parent, os.O_RDONLY | getattr(os, "O_DIRECTORY", 0))
        try:
            os.fsync(directory_fd)
        finally:
            os.close(directory_fd)
    except Exception:
        try:
            os.close(fd)
        except OSError:
            pass
        temp.unlink(missing_ok=True)
        raise


def migrate_documents(users_data: dict, sessions_data: dict) -> tuple[dict, dict, dict[str, str]]:
    if users_data.get("schema_version") == SCHEMA_VERSION:
        store = validate_users(users_data)
        validate_sessions(sessions_data, set(store.data["users"]))
        return users_data, sessions_data, {}

    legacy_users = users_data.get("users")
    legacy_sessions = sessions_data.get("sessions")
    if not isinstance(legacy_users, dict) or not isinstance(legacy_sessions, dict):
        raise AccountDataError("invalid legacy account documents")

    migrated_users: dict[str, dict] = {}
    legacy_to_account: dict[str, str] = {}
    seen_usernames: set[str] = set()
    for legacy_key, raw_user in legacy_users.items():
        if not isinstance(raw_user, dict):
            raise AccountDataError("invalid legacy user")
        username = str(raw_user.get("username") or raw_user.get("id") or legacy_key).strip()
        if not username or username.casefold() in seen_usernames:
            raise AccountDataError("duplicate or empty legacy username")
        seen_usernames.add(username.casefold())
        account_id = str(uuid.uuid4())
        migrated = dict(raw_user)
        migrated.pop("id", None)
        migrated["account_id"] = account_id
        migrated["username"] = username
        migrated["display_name"] = str(migrated.get("display_name") or username)
        migrated["profile_path"] = f"profiles/{account_id}.json"
        migrated_users[account_id] = migrated
        legacy_to_account[str(legacy_key)] = account_id
        legacy_id = str(raw_user.get("id", "")).strip()
        if legacy_id:
            legacy_to_account[legacy_id] = account_id

    migrated_sessions: dict[str, dict] = {}
    for token, raw_session in legacy_sessions.items():
        if not isinstance(raw_session, dict):
            raise AccountDataError("invalid legacy session")
        legacy_id = str(raw_session.get("user_id", ""))
        account_id = legacy_to_account.get(legacy_id)
        if not account_id:
            raise AccountDataError("legacy session references an unknown user")
        migrated = dict(raw_session)
        migrated.pop("user_id", None)
        migrated["account_id"] = account_id
        migrated_sessions[token] = migrated

    users_v2 = {"schema_version": SCHEMA_VERSION, "users": migrated_users}
    sessions_v2 = {"schema_version": SCHEMA_VERSION, "sessions": migrated_sessions}
    validate_users(users_v2)
    validate_sessions(sessions_v2, set(migrated_users))
    return users_v2, sessions_v2, legacy_to_account
