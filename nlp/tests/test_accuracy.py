"""Fails when a change makes the service worse on the hand-marked texts.

The limits sit just under the results measured when matching by meaning was added:
tune 100% found and 93% right, held_out 84% and 88%, fresh 72% and 80%.
"""
import pytest
from measure import CASES, measure, read_case


@pytest.mark.parametrize("group, recall, precision", [("tune", 0.95, 0.91), ("held_out", 0.83, 0.86), ("fresh", 0.68, 0.77)])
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
