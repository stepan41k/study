from .env import GladiatorArenaEnv
from gymnasium.envs.registration import register

register(id="GladiatorArena-v0", entry_point="arena.env:GladiatorArenaEnv")

__all__ = ["GladiatorArenaEnv"]
