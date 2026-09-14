from dataclasses import dataclass
from datetime import datetime, timezone


@dataclass(frozen=True)
class Event:
    timestamp: str
    message: str

    @classmethod
    def create(cls, message):
        return cls(datetime.now(timezone.utc).isoformat(timespec="seconds"), message)
