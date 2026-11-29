"""Thin adapter for an existing authorized Iris service; no device/credential setup."""
import argparse
import json
import logging
from pathlib import Path
from urllib.parse import urlsplit
from core import Core

def load_config(path):
    cfg = json.loads(Path(path).read_text(encoding="utf-8"))
    endpoint = urlsplit("//"+cfg["endpoint"])
    if (endpoint.scheme or endpoint.path or endpoint.port is None or endpoint.hostname not in ("127.0.0.1", "::1", "localhost")
        or endpoint.username or endpoint.password or endpoint.query or endpoint.fragment):
        raise ValueError("Only an existing authorized loopback Iris service is supported.")
    if not cfg.get("rooms"):
        raise ValueError("Explicit room and consenting user allowlists required.")
    for rid, room in cfg["rooms"].items():
        if not rid or rid.startswith("REPLACE_") or not room.get("members"):
            raise ValueError("Configure real room/user IDs; empty allowlists are rejected.")
        if not all(isinstance(u,str) and u and not u.startswith("REPLACE_") for u in room["members"]):
            raise ValueError("Invalid member allowlist.")
        if not set(room.get("admins",[])).issubset(room["members"]):
            raise ValueError("Admins must be explicitly allowed members.")
    return cfg

def bind(bot, core):
    @bot.on_event("message")
    def on_message(chat):
        try:
            rid, uid = str(chat.room.id), str(chat.sender.id)
            if not core.allowed(rid, uid):
                return
            body = chat.message.msg
            if not isinstance(body,str):
                return
            mid = getattr(chat.message,"id",None)
            if mid is None:
                return  # fail closed if a stable event identifier is absent
            reply = core.handle(rid, uid, str(mid), body)
            if reply is not None:
                chat.reply(reply)
        except Exception:
            logging.warning("Message handling failed (message contents omitted).")

def main():
    p=argparse.ArgumentParser()
    p.add_argument("--config",default="config.json")
    args=p.parse_args()
    cfg=load_config(args.config)
    from iris import Bot
    core=Core(cfg["database"],cfg["rooms"])
    bot=Bot(cfg["endpoint"], max_workers=1)
    bind(bot,core)
    try:
        bot.run()
    finally:
        core.close()

if __name__=="__main__":
    main()
