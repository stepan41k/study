from src.legacy import (
    old_discount,
    legacy_status,
    calculate_marker,
    legacy_export,
    legacy_loop,
    branch_result,
)


def test_legacy_all():
    assert old_discount(100) == 95.0

    assert legacy_status(active=False, blocked=True) == "blocked"
    assert legacy_status(active=True, blocked=False) == "active"
    assert legacy_status(active=False, blocked=False) == "inactive"

    assert calculate_marker(150) == "high"
    assert calculate_marker(50) == "low"

    assert legacy_export([1, None, "test"]) == "1,test"

    assert legacy_loop(["item"]) == 1
    assert legacy_loop([]) == 0

    assert branch_result(20) == 1
    assert branch_result(5) == 0