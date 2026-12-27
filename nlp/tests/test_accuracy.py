"""Fails when a change makes the service worse on the hand-marked texts.

The held-out limits sit just under the first measured result (66% found, 85% right).
"""
import pytest
from measure import CASES, measure, read_case


@pytest.mark.parametrize("group, recall, precision", [("tune", 0.95, 0.95), ("held_out", 0.64, 0.83)])
def test_accuracy(finder, group, recall, precision):
    totals, _ = measure(finder, group)
    assert totals["recall"] >= recall
    assert totals["precision"] >= precision


@pytest.mark.parametrize("path", sorted(CASES.glob("*/*.txt")), ids=lambda path: path.stem)
def test_denied_skills_are_not_found(finder, path):
    text, _, denied = read_case(path)
    for found in finder.find(text):
        for start, end, _ in found.mentions:
            assert not any(start < stop and begin < end for begin, stop in denied)
