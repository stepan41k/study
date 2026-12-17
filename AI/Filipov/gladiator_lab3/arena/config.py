"""Validated, immutable-in-practice configuration for one experiment."""
from copy import deepcopy
from math import isfinite
from pathlib import Path
import yaml

ROOT = Path(__file__).resolve().parents[1]

with open(ROOT / "configs" / "balance" / "default.yaml", encoding="utf-8") as handle:
    DEFAULT = yaml.safe_load(handle)


def load_config(path=None):
    cfg = deepcopy(DEFAULT)
    if path:
        with open(path, encoding="utf-8") as handle:
            override = yaml.safe_load(handle) or {}
        def merge(dst, src):
            for key, value in src.items():
                if key not in dst:
                    raise ValueError(f"Unknown config key: {key}")
                if isinstance(dst[key], dict) and isinstance(value, dict):
                    merge(dst[key], value)
                else:
                    dst[key] = value
        merge(cfg, override)
    if cfg["task"] not in range(1, 6):
        raise ValueError("task must be 1..5")
    if cfg["algorithm"] != "PPO" or cfg["policy"] != "MlpPolicy":
        raise ValueError("Only PPO with MlpPolicy is implemented")
    if cfg["action_mode"] not in ("compound", "multidiscrete"):
        raise ValueError("action_mode must be compound or multidiscrete")
    if cfg["dt"] <= 0 or cfg["max_steps"] <= 0:
        raise ValueError("dt and max_steps must be positive")
    def validate_finite(value, path="config"):
        if isinstance(value, dict):
            for key, item in value.items():
                validate_finite(item, f"{path}.{key}")
        elif isinstance(value, (int, float)) and not isinstance(value, bool) and not isfinite(value):
            raise ValueError(f"Non-finite value: {path}")
    validate_finite(cfg)
    delay = cfg["task4_brute_delay_seconds"]
    if isinstance(delay, bool) or not isinstance(delay, (int, float)) or delay < 0:
        raise ValueError("task4_brute_delay_seconds must be a nonnegative duration")
    if cfg["task"] == 4 and delay >= cfg["dt"] * cfg["max_steps"]:
        raise ValueError("Task 4 brute must spawn before the time limit")
    return cfg
