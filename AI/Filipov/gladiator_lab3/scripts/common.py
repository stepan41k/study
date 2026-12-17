from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from arena import GladiatorArenaEnv  # noqa: E402
from arena.config import load_config  # noqa: E402


def make_env(config, seed=None, render_mode=None):
    if config["opponent_model"]:
        from arena.versus import VersusEnv

        env = VersusEnv(config, ROOT / config["opponent_model"])
    else:
        env = GladiatorArenaEnv(config, render_mode=render_mode)
    env.reset(seed=seed)
    return env
