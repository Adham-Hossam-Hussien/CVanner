import sys
from pathlib import Path

import pytest

ROOT = Path(__file__).resolve().parent.parent
sys.path[:0] = [str(ROOT), str(ROOT / "scripts")]


@pytest.fixture(scope="session")
def finder():
    from app.finder import SkillFinder

    return SkillFinder()
