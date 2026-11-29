"""Persistent paths for source runs and packaged Windows builds."""
from pathlib import Path
import os
import sys

def application_root():
    if getattr(sys, "frozen", False):
        local=os.environ.get("LOCALAPPDATA")
        if not local:raise RuntimeError("LOCALAPPDATA is required for the packaged application")
        return Path(local)/"AtlasKid"
    return Path(__file__).resolve().parents[1]
