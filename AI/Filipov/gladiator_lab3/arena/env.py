"""Gymnasium adapter with a fixed-size, visible-state vector."""
import gymnasium as gym
import numpy as np
from .config import load_config
from .world import World, wrap_angle


KIND_INDEX = {"swordsman": 0, "spearman": 1, "brute": 2}
STATE_INDEX = {"approach": 0, "windup": 1, "recover": 2, "stunned": 3}
# Forward, strafe, turn, combat. Combat: none, spear, shield, kick.
COMPOUND = [
    (0, 0, 0, 0), (1, 0, 0, 0), (-1, 0, 0, 0),
    (0, 1, 0, 0), (0, -1, 0, 0), (0, 0, 1, 0), (0, 0, -1, 0),
    (0, 0, 0, 1), (0, 0, 0, 2), (0, 0, 0, 3),
    (1, 0, 0, 1), (1, 0, 0, 2), (1, 0, 0, 3),
    (-1, 0, 0, 1), (-1, 0, 0, 2),
    (0, 0, 1, 1), (0, 0, -1, 1), (0, 0, 1, 2), (0, 0, -1, 2),
    (0, 1, 0, 1), (0, -1, 0, 1), (0, 1, 0, 3), (0, -1, 0, 3),
]


class GladiatorArenaEnv(gym.Env):
    metadata = {"render_modes": ["human", "rgb_array"], "render_fps": 20}

    def __init__(self, config=None, render_mode=None):
        super().__init__()
        self.cfg = load_config(config) if not isinstance(config, dict) else config
        self.render_mode = render_mode
        if render_mode not in (None, "human", "rgb_array"):
            raise ValueError("Invalid render mode")
        self.world = World(self.cfg)
        self.renderer = None
        self.last_events = {}
        self.observation_space = gym.spaces.Box(-1.0, 1.0, shape=(77,), dtype=np.float32)
        self.action_space = (gym.spaces.Discrete(len(COMPOUND)) if self.cfg["action_mode"] == "compound"
                             else gym.spaces.MultiDiscrete([3, 3, 3, 4]))

    def _obs(self):
        return self.observation(self.world)

    @staticmethod
    def observation(w):
        c = w.cfg
        r = c["arena_radius"]
        player = [w.pos[0] / r, w.pos[1] / r, np.cos(w.facing), np.sin(w.facing),
                  w.hp / c["player"]["hp"], w.stamina,
                  w.spear_cd / c["spear"]["cooldown"], w.kick_cd / c["kick"]["cooldown"],
                  float(w.shield), float(w.last_combat == "spear"), float(w.last_combat == "kick"),
                  min(w.steps / c["max_steps"], 1.0), min(w.wave / 10, 1.0)]
        slots = []
        nearest = sorted(w.enemies, key=lambda e: float(np.linalg.norm(e.pos - w.pos)))[:4]
        for e in nearest:
            d = e.pos - w.pos
            angle = wrap_angle(np.arctan2(d[1], d[0]) - w.facing)
            kind = [float(KIND_INDEX[e.kind] == i) for i in range(3)]
            visible_state = {"slam_windup": "windup", "combo_pause": "recover"}.get(e.state, e.state)
            state = [float(STATE_INDEX.get(visible_state, 0) == i) for i in range(4)]
            # A visible tell distinguishes the brute's red ground-slam ring and
            # the swordsman's short combo pause from ordinary recovery/windup.
            special_tell = float(e.state in ("slam_windup", "combo_pause"))
            slots.extend([1.0, d[0] / (2*r), d[1] / (2*r), min(np.linalg.norm(d) / (2*r), 1.0),
                          np.sin(angle), np.cos(angle), e.hp / c["enemies"][e.kind]["hp"],
                          min(e.timer / 1.0, 1.0), *kind, *state, special_tell])
        slots.extend([0.0] * (4 - len(nearest)) * 16)
        vector = np.asarray(player + slots, dtype=np.float32)
        assert vector.shape == (77,)
        return np.clip(vector, -1, 1)

    def reset(self, *, seed=None, options=None):
        super().reset(seed=seed)
        # Gymnasium keeps np_random alive across reset(None). Derive each episode's
        # world seed from it so a seeded training run reproduces every reset.
        world_seed = (int(seed) if seed is not None
                      else int(self.np_random.integers(0, np.iinfo(np.int32).max)))
        self.world = World(self.cfg, seed=world_seed)
        if self.world.arcade_collision:
            self.world._separate_bodies()
        self.last_events = {}
        return self._obs(), {"metrics": self.world.metrics()}

    def step(self, action):
        if not self.action_space.contains(action):
            raise ValueError(f"Invalid action: {action}")
        if self.cfg["action_mode"] == "compound":
            forward, strafe, turn, combat_id = COMPOUND[int(action)]
        else:
            forward, strafe, turn, combat_id = map(int, action)
            forward -= 1
            strafe -= 1
            turn -= 1
        combat = ("none", "spear", "shield", "kick")[combat_id]
        reward, events, complete, dead = self.world.step(forward, strafe, turn, combat)
        self.last_events = events
        terminated = bool(dead or complete)
        truncated = bool(self.world.steps >= self.cfg["max_steps"] and not terminated)
        info = {"events": events, "metrics": self.world.metrics(), "success": bool(complete),
                "initial_enemies": self.world.initial_enemies}
        if terminated or truncated:
            info["remaining_enemies"] = self.world.remaining_enemies()
        return self._obs(), float(reward), terminated, truncated, info

    def render(self):
        if self.render_mode is None:
            return None
        if self.renderer is None:
            from .renderer import Renderer
            self.renderer = Renderer(self.render_mode)
        return self.renderer.draw(self.world, self.last_events)

    def close(self):
        if self.renderer is not None:
            self.renderer.close()
            self.renderer = None
