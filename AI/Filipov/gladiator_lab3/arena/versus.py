"""Symmetric two-gladiator combat and a Gymnasium adapter for a frozen opponent."""
from math import pi

import gymnasium as gym
import numpy as np

from .env import COMPOUND, GladiatorArenaEnv
from .world import Enemy, World, clamp_position, wrap_angle


class Fighter(World):
    def spawn_initial(self):
        self.stun = 0.0
        self.knockback = np.zeros(2)


class Match:
    def __init__(self, cfg, seed):
        self.cfg = cfg
        rng = np.random.default_rng(seed)
        angle = rng.uniform(-pi, pi)
        offset = rng.uniform(1.65, 2.2) * np.array([np.cos(angle), np.sin(angle)])
        self.fighters = [Fighter(cfg, seed), Fighter(cfg, seed)]
        for side, fighter in enumerate(self.fighters):
            fighter.pos[:] = offset * (2 * side - 1)
            fighter.facing = wrap_angle(angle + side * pi + rng.uniform(-0.40, 0.40))
        self.steps = 0
        self.winner = None

    def _opponent_view(self, other):
        state = "stunned" if other.stun else "recover" if max(other.spear_cd, other.kick_cd) else "approach"
        hp = other.hp / self.cfg["player"]["hp"] * self.cfg["enemies"]["spearman"]["hp"]
        return Enemy("spearman", other.pos, hp, state, max(other.stun, other.spear_cd, other.kick_cd))

    def observe(self, side):
        fighter, other = self.fighters[side], self.fighters[1 - side]
        fighter.enemies = [self._opponent_view(other)]
        return GladiatorArenaEnv.observation(fighter)

    def _prepare(self, fighter, move):
        forward, strafe, turn, combat_id = move
        combat = ("none", "spear", "shield", "kick")[combat_id]
        cfg = self.cfg
        dt = cfg["dt"]
        fighter.steps = self.steps
        fighter.stun = max(0.0, fighter.stun - dt)
        fighter.spear_cd = max(0.0, fighter.spear_cd - dt)
        fighter.kick_cd = max(0.0, fighter.kick_cd - dt)
        fighter.stamina = min(1.0, fighter.stamina + cfg["player"]["stamina_regen"] * dt)
        fighter.pos += fighter.knockback * dt
        fighter.knockback *= 0.72
        fighter.shield = combat == "shield" and not fighter.stun and fighter.stamina > 0
        if fighter.shield:
            cost = min(fighter.stamina, cfg["shield"]["drain"] * dt)
            fighter.stamina -= cost
            fighter.stamina_spent += cost
        if fighter.stun:
            forward, strafe, turn = 0, 0, 0
        fighter._move(forward, strafe, turn, fighter.shield)
        attack = combat if not fighter.stun and combat != fighter.last_combat else "none"
        fighter.last_combat = combat
        events = {"survival_per_second": dt}
        if attack in ("spear", "kick"):
            spec = cfg[attack]
            if getattr(fighter, f"{attack}_cd") or fighter.stamina < spec["cost"]:
                events["stamina_waste"] = 1.0
                return "none", events
            setattr(fighter, f"{attack}_cd", spec["cooldown"])
            fighter.stamina -= spec["cost"]
            fighter.stamina_spent += spec["cost"]
            if attack == "spear":
                fighter.spear_uses += 1
            else:
                fighter.kick_uses += 1
        return attack, events

    def step(self, moves):
        self.steps += 1
        prepared = [self._prepare(fighter, move) for fighter, move in zip(self.fighters, moves)]
        first, second = self.fighters
        first.enemies = [self._opponent_view(second)]
        first._separate_bodies()
        events = [entry[1] for entry in prepared]
        for side, (attack, attack_events) in enumerate(prepared):
            if attack not in ("spear", "kick"):
                continue
            attacker, target = self.fighters[side], self.fighters[1 - side]
            spec = self.cfg[attack]
            shield = self.cfg["shield"]
            if not attacker._arc(target.pos, spec["arc"], spec["range"]):
                if attack == "spear":
                    attack_events["spear_miss"] = 1.0
                continue
            if target.shield and target.stamina >= shield["block_cost"] and target._arc(attacker.pos, shield["arc"], spec["range"]):
                target.stamina -= shield["block_cost"]
                target.stamina_spent += shield["block_cost"]
                target.blocks += 1
                target.parries += 1
                attacker.stun = max(attacker.stun, shield["parry_stun"])
                events[1 - side].update(successful_block=1.0, parry_stun=1.0)
                continue
            damage = min(target.hp, spec["damage"])
            target.hp -= damage
            attacker.damage_dealt += damage
            target.damage_taken += damage
            attack_events["damage_dealt"] = damage
            events[1 - side]["damage_taken"] = damage
            if attack == "kick":
                attacker.kicks += 1
                attack_events["kick_stun"] = 1.0
                target.stun = max(target.stun, spec["stun"])
                delta = target.pos - attacker.pos
                target.knockback = delta / max(np.linalg.norm(delta), 1e-9) * (spec["knockback"] * 5)
            else:
                attacker.spear_hits += 1

        knocked_out = [fighter.hp <= 0 for fighter in self.fighters]
        if any(knocked_out):
            self.winner = None if all(knocked_out) else int(knocked_out[0])
            if self.winner is not None:
                self.fighters[self.winner].kills += 1
                events[self.winner].update(kill=1.0, task_complete=1.0)
            for side, dead in enumerate(knocked_out):
                if dead:
                    events[side]["death"] = 1.0
        rewards = []
        for fighter, fighter_events in zip(self.fighters, events):
            for key, value in fighter_events.items():
                fighter.reward_components[key] += self.cfg["reward"][key] * value
            reward = sum(self.cfg["reward"][key] * value for key, value in fighter_events.items())
            fighter.reward_total += reward
            rewards.append(reward)
        terminated = any(knocked_out)
        truncated = not terminated and self.steps >= self.cfg["max_steps"]
        return rewards, terminated, truncated


class VersusEnv(gym.Env):
    """The learner plays side 0 against a deterministic, read-only PPO model."""

    def __init__(self, config, opponent):
        from stable_baselines3 import PPO

        self.cfg = config
        self.opponent = PPO.load(opponent, device="cpu")
        self.action_space = gym.spaces.Discrete(len(COMPOUND))
        self.observation_space = gym.spaces.Box(-1, 1, shape=(77,), dtype=np.float32)

    def reset(self, *, seed=None, options=None):
        super().reset(seed=seed)
        self.match = Match(self.cfg, self.np_random.integers(0, 2**32))
        return self.match.observe(0), {}

    def step(self, action):
        if not self.action_space.contains(action):
            raise ValueError(f"Invalid action: {action}")
        response, _ = self.opponent.predict(self.match.observe(1), deterministic=True)
        rewards, terminated, truncated = self.match.step((COMPOUND[int(action)], COMPOUND[int(response)]))
        player = self.match.fighters[0]
        info = {"success": self.match.winner == 0, "initial_enemies": ("ppo",),
                "remaining_enemies": ("ppo",) if self.match.fighters[1].hp > 0 else (),
                "metrics": {**player.metrics(), "opponent_hp": self.match.fighters[1].hp,
                            "draw": int((terminated or truncated) and self.match.winner is None)}}
        return self.match.observe(0), rewards[0], terminated, truncated, info
