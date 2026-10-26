#!/usr/bin/env python3
"""Compatibility entrypoint for the maintained Stage 02 asset pipeline."""
from pathlib import Path
from runpy import run_path
run_path(str(Path(__file__).parent / "assets" / "generate_assets.py"), run_name="__main__")
