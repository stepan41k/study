"""Deterministic fixed-step arena mechanics. Rendering never runs here."""
from dataclasses import dataclass, field
from math import atan2, cos, pi, sin, hypot
import numpy as np


def wrap_angle(a):
    return (a + pi) % (2 * pi) - pi


def clamp_position(pos, radius):
    length = float(np.linalg.norm(pos))
    if length > radius:
        pos *= radius / length


@dataclass
class Enemy:
    kind: str
    pos: np.ndarray
    hp: float
    state: str = "approach"
    timer: float = 0.0
    attack_id: int = 0
    rewarded_attack_id: int = -1
    velocity: np.ndarray = field(default_factory=lambda: np.zeros(2, dtype=np.float64))
    knockback_velocity: np.ndarray = field(default_factory=lambda: np.zeros(2, dtype=np.float64))
    knockback_time: float = 0.0
    launched_by_kick: bool = False
    launch_hit_ids: set[int] = field(default_factory=set)
    combo_left: int = 0


class World:
    def __init__(self, cfg, seed=None):
        self.cfg = cfg
        self.rng = np.random.default_rng(seed)
        self.arcade_collision = cfg.get("arcade_collision", False)
        self.reset()

    def reset(self):
        self.pos = np.zeros(2, dtype=np.float64)
        self.velocity = np.zeros(2, dtype=np.float64)
        self.facing = float(self.rng.uniform(-pi, pi))
        self.hp = float(self.cfg["player"]["hp"])
        self.stamina = 1.0
        self.spear_cd = 0.0
        self.kick_cd = 0.0
        self.dash_cd = 0.0
        self.dodge_time = 0.0
        self.dash_time = 0.0
        self.dash_direction = np.zeros(2, dtype=np.float64)
        self.dashes = 0
        self.shield = False
        self.last_combat = "none"
        self.enemies = []
        self.steps = 0
        self.kills = self.damage_dealt = self.damage_taken = 0.0
        self.parries = self.blocks = self.kicks = self.kick_uses = self.spear_hits = self.spear_uses = 0
        self.chain_hits = 0
        self.stamina_spent = 0.0
        self.max_enemies = 0
        self.wave = 1
        self.reward_total = 0.0
        self.reward_components = {name: 0.0 for name in self.cfg["reward"]}
        self.visual_events = []
        self.brute_pending = False
        self.spawn_initial()
        self.initial_enemies = self.remaining_enemies()

    def remaining_enemies(self):
        live = tuple(enemy.kind for enemy in self.enemies)
        return live + ("brute",) if self.brute_pending else live

    def spawn(self, kind):
        angle = float(self.rng.uniform(-pi, pi))
        distance = float(self.rng.uniform(3.3, 4.4))
        origin = self.pos + distance * np.array([cos(angle), sin(angle)])
        clamp_position(origin, self.cfg["arena_radius"] - 0.3)
        self.enemies.append(Enemy(kind, origin, self.cfg["enemies"][kind]["hp"]))
        self.max_enemies = max(self.max_enemies, len(self.enemies))

    def spawn_initial(self):
        task = self.cfg["task"]
        if task == 1:
            kinds = ["swordsman"]
        elif task == 2:
            kinds = [self.rng.choice(["swordsman", "spearman"])]
        elif task == 3:
            kinds = ["swordsman", self.rng.choice(["swordsman", "spearman"])]
        elif task == 4:
            kinds = ["swordsman", "spearman", "brute"]
            if self.cfg.get("task4_brute_delay_seconds", 0) > 0:
                kinds.pop()
                self.brute_pending = True
        else:
            kinds = ["swordsman"]
        for kind in kinds:
            self.spawn(kind)

    def _arc(self, target, arc, range_):
        delta = target - self.pos
        dist = float(np.linalg.norm(delta))
        return dist <= range_ and abs(wrap_angle(atan2(delta[1], delta[0]) - self.facing)) <= arc / 2

    def _event(self, events, name, value=1.0):
        events[name] = events.get(name, 0.0) + float(value)

    def _move(self, forward, strafe, turn, shield):
        dt = self.cfg["dt"]
        self.facing = wrap_angle(self.facing + turn * self.cfg["player"]["turn_speed"] * dt)
        speed = self.cfg["player"]["speed"] * (self.cfg["shield"]["move_factor"] if shield else 1.0)
        direction = np.array([cos(self.facing), sin(self.facing)]) * forward
        direction += np.array([-sin(self.facing), cos(self.facing)]) * strafe
        norm = np.linalg.norm(direction)
        if norm > 1.0:
            direction /= norm
        if self.arcade_collision:
            target = direction * speed
            change = target - self.velocity
            length = float(np.linalg.norm(change))
            acceleration = 22.0 if np.linalg.norm(direction) > 0.01 else 30.0
            limit = acceleration * dt
            self.velocity += change * min(1.0, limit / max(length, 1e-9))
            self.pos += self.velocity * dt
        else:
            self.pos += direction * speed * dt
        clamp_position(self.pos, self.cfg["arena_radius"] - 0.2)
        if self.arcade_collision and np.linalg.norm(self.pos) >= self.cfg["arena_radius"] - 0.201:
            normal = self.pos / max(float(np.linalg.norm(self.pos)), 1e-9)
            self.velocity -= normal * max(float(np.dot(self.velocity, normal)), 0.0)

    def _steer_enemy(self, enemy, target):
        """Accelerate arcade enemies toward their AI target velocity."""
        dt = self.cfg["dt"]
        change = target - enemy.velocity
        length = float(np.linalg.norm(change))
        limit = (18.0 if np.linalg.norm(target) > 0 else 25.0) * dt
        enemy.velocity += change * min(1.0, limit / max(length, 1e-9))
        enemy.pos += enemy.velocity * dt
        clamp_position(enemy.pos, self.cfg["arena_radius"] - 0.2)
        if np.linalg.norm(enemy.pos) >= self.cfg["arena_radius"] - 0.201:
            normal = enemy.pos / max(float(np.linalg.norm(enemy.pos)), 1e-9)
            enemy.velocity -= normal * max(float(np.dot(enemy.velocity, normal)), 0.0)

    def _launch_enemy(self, enemy, direction, distance, stun, *, chain):
        """Start a short knockback arc; contact is checked during each physics step."""
        duration = self.cfg["kick"]["knockback_duration"]
        previous_stun = enemy.timer if enemy.state == "stunned" else 0.0
        enemy.state = "stunned"
        enemy.timer = max(previous_stun, stun)
        enemy.velocity[:] = 0.0
        enemy.knockback_velocity = direction * distance / (duration * 0.6)
        enemy.knockback_time = duration
        enemy.launched_by_kick = chain
        enemy.launch_hit_ids.clear()

    def _advance_knockback(self, events):
        """Resolve kicked-body collisions without teleporting through another enemy."""
        kick = self.cfg["kick"]
        moving = [enemy for enemy in self.enemies if enemy.knockback_time > 0 and enemy.hp > 0]
        for enemy in moving:
            old = enemy.pos.copy()
            fraction = min(enemy.knockback_time / kick["knockback_duration"], 1.0)
            enemy.pos += enemy.knockback_velocity * self.cfg["dt"] * fraction
            enemy.knockback_time = max(0.0, enemy.knockback_time - self.cfg["dt"])
            if enemy.knockback_time < 1e-9:
                enemy.knockback_time = 0.0
            clamp_position(enemy.pos, self.cfg["arena_radius"] - 0.2)
            if not enemy.launched_by_kick:
                continue
            segment = enemy.pos - old
            length_sq = float(np.dot(segment, segment))
            for other in self.enemies:
                if other is enemy or other.hp <= 0 or id(other) in enemy.launch_hit_ids:
                    continue
                fraction_to_other = float(np.clip(np.dot(other.pos - old, segment) /
                                                   max(length_sq, 1e-9), 0.0, 1.0))
                closest = old + segment * fraction_to_other
                radius = (0.59 if enemy.kind == "brute" else 0.45) + (0.59 if other.kind == "brute" else 0.45)
                if np.linalg.norm(other.pos - closest) > radius:
                    continue
                enemy.launch_hit_ids.add(id(other))
                direction = segment / max(float(np.linalg.norm(segment)), 1e-9)
                self._launch_enemy(other, direction, kick["collision_knockback"] *
                                   self.cfg["enemies"][other.kind]["stun_factor"],
                                   kick["collision_stun"] * self.cfg["enemies"][other.kind]["stun_factor"],
                                   chain=False)
                self.chain_hits += 1
                self._event(events, "kick_stun")
                self._event(events, "enemy_collision")
                self.visual_events.append({"kind": "body_collision", "pos": closest.copy(),
                                           "angle": atan2(direction[1], direction[0])})

    def _combat(self, combat, events):
        spear = self.cfg["spear"]
        kick = self.cfg["kick"]
        if combat == "spear":
            if self.spear_cd > 0 or self.stamina < spear["cost"]:
                self._event(events, "stamina_waste")
                return
            self.stamina -= spear["cost"]
            self.stamina_spent += spear["cost"]
            self.spear_cd = spear["cooldown"]
            self.spear_uses += 1
            targets = [enemy for enemy in self.enemies if enemy.hp > 0
                       and self._arc(enemy.pos, spear["arc"], spear["range"])]
            if targets:
                enemy = min(targets, key=lambda e: float(np.linalg.norm(e.pos - self.pos)))
                damage = min(enemy.hp, spear["damage"])
                enemy.hp -= damage
                self.damage_dealt += damage
                self._event(events, "damage_dealt", damage)
                self.spear_hits += 1
            else:
                self._event(events, "spear_miss")
        elif combat == "kick":
            if self.kick_cd > 0 or self.stamina < kick["cost"]:
                self._event(events, "stamina_waste")
                return
            self.stamina -= kick["cost"]
            self.stamina_spent += kick["cost"]
            self.kick_cd = kick["cooldown"]
            self.kick_uses += 1
            for enemy in self.enemies:
                if enemy.hp > 0 and self._arc(enemy.pos, kick["arc"], kick["range"]):
                    damage = min(enemy.hp, kick["damage"])
                    enemy.hp -= damage
                    self.damage_dealt += damage
                    self._event(events, "damage_dealt", damage)
                    delta = enemy.pos - self.pos
                    direction = delta / max(float(np.linalg.norm(delta)), 1e-6)
                    factor = self.cfg["enemies"][enemy.kind]["stun_factor"]
                    self._launch_enemy(enemy, direction, kick["knockback"] * factor,
                                       kick["stun"] * factor, chain=True)
                    self.kicks += 1
                    self._event(events, "kick_stun")

    def _enemy_step(self, enemy, events):
        dt = self.cfg["dt"]
        spec = self.cfg["enemies"][enemy.kind]
        if enemy.hp <= 0:
            return
        if enemy.knockback_time > 0:
            enemy.timer = max(0.0, enemy.timer - dt)
            return
        delta = self.pos - enemy.pos
        distance = max(float(np.linalg.norm(delta)), 1e-6)
        if enemy.timer > 0:
            enemy.timer = max(0.0, enemy.timer - dt)
            if enemy.timer > 0:
                if self.arcade_collision:
                    self._steer_enemy(enemy, np.zeros(2))
                return
            if enemy.state in ("windup", "slam_windup"):
                slam = enemy.state == "slam_windup"
                enemy.state = "recover"
                enemy.timer = spec["recovery"]
                if enemy.kind == "spearman":
                    enemy.pos += delta / distance * min(spec["lunge_distance"], max(distance - 0.65, 0.0))
                    clamp_position(enemy.pos, self.cfg["arena_radius"] - 0.2)
                    distance = max(float(np.linalg.norm(self.pos - enemy.pos)), 1e-6)
                    self.visual_events.append({"kind": "spear_lunge", "pos": enemy.pos.copy(),
                                               "angle": atan2(delta[1], delta[0])})
                if slam:
                    self.visual_events.append({"kind": "brute_slam", "pos": enemy.pos.copy(),
                                               "angle": 0.0})
                if distance <= (spec["slam_radius"] if slam else spec["range"]):
                    if self.arcade_collision:
                        self.visual_events.append({"kind": "enemy_attack", "enemy": enemy.kind,
                                                   "pos": enemy.pos.copy(),
                                                   "angle": atan2(delta[1], delta[0])})
                    # Whether the player blocks depends on the enemy's bearing relative to player.
                    bearing = abs(wrap_angle(atan2(-delta[1], -delta[0]) - self.facing))
                    block = self.shield and self.stamina >= self.cfg["shield"]["block_cost"] and bearing <= self.cfg["shield"]["arc"] / 2
                    if block:
                        self.stamina -= self.cfg["shield"]["block_cost"]
                        self.stamina_spent += self.cfg["shield"]["block_cost"]
                        self.blocks += 1
                        self._event(events, "successful_block")
                        if enemy.rewarded_attack_id != enemy.attack_id:
                            enemy.rewarded_attack_id = enemy.attack_id
                            self.parries += 1
                            self._event(events, "parry_stun")
                        enemy.state = "stunned"
                        enemy.timer = self.cfg["shield"]["parry_stun"] * spec["stun_factor"]
                    elif self.dodge_time <= 0:
                        damage = min(self.hp, spec["damage"])
                        self.hp -= damage
                        self.damage_taken += damage
                        self._event(events, "damage_taken", damage)
                        if self.arcade_collision and enemy.kind == "brute":
                            self.pos += delta / distance * 0.65
                            clamp_position(self.pos, self.cfg["arena_radius"] - 0.2)
                    if enemy.kind == "swordsman" and enemy.combo_left and enemy.state != "stunned":
                        enemy.combo_left = 0
                        enemy.state = "combo_pause"
                        enemy.timer = spec["combo_pause"]
                return
            if enemy.state == "combo_pause":
                if distance <= spec["range"] + 0.7:
                    enemy.state = "windup"
                    enemy.timer = spec["combo_windup"]
                    enemy.attack_id += 1
                else:
                    enemy.state = "recover"
                    enemy.timer = spec["recovery"]
                return
            enemy.state = "approach"
        desired = spec["range"] * (0.85 if enemy.kind != "spearman" else 0.95)
        if enemy.kind == "spearman" and distance < spec["min_range"]:
            enemy.state = "retreat"
            if self.arcade_collision:
                self._steer_enemy(enemy, -delta / distance * spec["speed"])
            else:
                enemy.pos -= delta / distance * spec["speed"] * dt
                clamp_position(enemy.pos, self.cfg["arena_radius"] - 0.2)
        elif distance <= spec["range"]:
            slam = enemy.kind == "brute" and enemy.attack_id % 2 == 1
            enemy.state = "slam_windup" if slam else "windup"
            enemy.timer = spec["windup"] * (spec["slam_windup_factor"] if slam else 1.0) * float(self.rng.uniform(0.9, 1.1))
            enemy.attack_id += 1
            if enemy.kind == "swordsman":
                enemy.combo_left = int(self.rng.random() < spec["combo_chance"])
            if self.arcade_collision:
                self._steer_enemy(enemy, np.zeros(2))
        elif distance > desired:
            enemy.state = "approach"
            if self.arcade_collision:
                self._steer_enemy(enemy, delta / distance * spec["speed"])
            else:
                enemy.pos += delta / distance * spec["speed"] * dt
                clamp_position(enemy.pos, self.cfg["arena_radius"] - 0.2)

    def _separate_bodies(self):
        """Resolve body contact, including groups pressed against the arena wall."""
        radius = {"gladiator": 0.46, "swordsman": 0.45,
                  "spearman": 0.45, "brute": 0.59}
        bodies = [(self.pos, radius["gladiator"])] + [
            (enemy.pos, radius[enemy.kind]) for enemy in self.enemies if enemy.hp > 0]
        boundary = self.cfg["arena_radius"] - 0.2
        for _ in range(32):
            max_overlap = 0.0
            for i, (first, first_radius) in enumerate(bodies):
                for j in range(i + 1, len(bodies)):
                    second, second_radius = bodies[j]
                    delta = second - first
                    distance = float(np.linalg.norm(delta))
                    overlap = first_radius + second_radius - distance
                    if overlap <= 0:
                        continue
                    max_overlap = max(max_overlap, overlap)
                    if distance < 1e-8:
                        angle = (i * 7 + j * 11) * 2.399963229728653
                        direction = np.array([cos(angle), sin(angle)])
                    else:
                        direction = delta / distance
                    # Move both bodies so an enemy trapped at the wall can still separate.
                    first -= direction * overlap * 0.5
                    second += direction * overlap * 0.5
            for position, body_radius in bodies:
                clamp_position(position, boundary - body_radius)
            if max_overlap < 1e-4:
                break

    def step(self, forward, strafe, turn, combat, dash=False):
        self.steps += 1
        self.visual_events = []
        dt = self.cfg["dt"]
        events = {"survival_per_second": dt}
        self.spear_cd = max(0.0, self.spear_cd - dt)
        self.kick_cd = max(0.0, self.kick_cd - dt)
        self.dash_cd = max(0.0, self.dash_cd - dt)
        self.dodge_time = max(0.0, self.dodge_time - dt)
        self.shield = combat == "shield" and self.stamina > 0
        self.stamina = min(1.0, self.stamina + self.cfg["player"]["stamina_regen"] * dt)
        if self.shield:
            shield_cost = min(self.stamina, self.cfg["shield"]["drain"] * dt)
            self.stamina -= shield_cost
            self.stamina_spent += shield_cost
        self._move(forward, strafe, turn, self.shield)
        # Optional human-game maneuver. Existing Gymnasium actions never request it.
        if dash and self.dash_cd <= 0 and self.stamina >= 0.32:
            direction = np.array([cos(self.facing), sin(self.facing)]) * forward
            direction += np.array([-sin(self.facing), cos(self.facing)]) * strafe
            length = float(np.linalg.norm(direction))
            if length <= 1e-6:
                direction = np.array([cos(self.facing), sin(self.facing)])
            else:
                direction /= length
            self.dash_direction = direction.copy()
            self.dash_time = 0.20
            self.stamina -= 0.32
            self.stamina_spent += 0.32
            self.dash_cd = 1.8
            self.dodge_time = 0.20
            self.dashes += 1
        if self.dash_time > 0:
            self.pos += self.dash_direction * 8.0 * min(dt, self.dash_time)
            self.dash_time = max(0.0, self.dash_time - dt)
            if self.dash_time < 1e-9:
                self.dash_time = 0.0
            clamp_position(self.pos, self.cfg["arena_radius"] - 0.2)
        # Attacks trigger on a button press. Holding spear/kick is not auto-fire.
        if combat in ("spear", "kick") and combat != self.last_combat:
            self._combat(combat, events)
        self.last_combat = combat
        for enemy in self.enemies:
            self._enemy_step(enemy, events)
        self._advance_knockback(events)
        if self.arcade_collision:
            self._separate_bodies()
        dead = [e for e in self.enemies if e.hp <= 0]
        if dead:
            self.kills += len(dead)
            self._event(events, "kill", len(dead))
            self.enemies = [e for e in self.enemies if e.hp > 0]
        if (self.brute_pending and self.hp > 0
                and self.steps * dt >= self.cfg["task4_brute_delay_seconds"]):
            self.spawn("brute")
            self.brute_pending = False
            if self.arcade_collision:
                self._separate_bodies()
        complete = False
        if not self.enemies and not self.brute_pending and self.hp > 0:
            if self.cfg["task"] < 5:
                complete = True
                self._event(events, "task_complete")
            else:
                self._next_wave()
        if self.cfg["task"] == 5 and self.hp > 0 and self.steps * dt >= self.wave * 8:
            self._next_wave()
        if self.hp <= 0:
            self._event(events, "death")
        reward = sum(self.cfg["reward"][name] * value for name, value in events.items())
        for name, value in events.items():
            self.reward_components[name] += self.cfg["reward"][name] * value
        self.reward_total += reward
        return reward, events, complete, self.hp <= 0

    def _next_wave(self):
        self.wave += 1
        count = min(1 + (self.wave - 1) // 2, 4)
        roster = ["swordsman", "spearman", "brute"] if self.wave >= 4 else ["swordsman", "spearman"]
        for _ in range(count):
            if len(self.enemies) < 8:
                self.spawn(str(self.rng.choice(roster)))
        if self.arcade_collision:
            self._separate_bodies()

    def metrics(self):
        return {"survival_time": self.steps * self.cfg["dt"], "kills": self.kills,
                "damage_dealt": self.damage_dealt, "damage_taken": self.damage_taken,
                "parries": self.parries, "blocks": self.blocks, "kicks": self.kicks,
                "chain_hits": self.chain_hits,
                "spear_hit_rate": self.spear_hits / max(self.spear_uses, 1),
                "spear_uses": self.spear_uses, "kick_uses": self.kick_uses,
                "kick_hits_per_use": self.kicks / max(self.kick_uses, 1),
                "stamina_spent": self.stamina_spent,
                "dashes": self.dashes,
                "max_simultaneous_enemies": self.max_enemies,
                "stamina": self.stamina, "wave": self.wave,
                "enemies_alive": len(self.enemies), "reward_total": self.reward_total,
                **{f"reward_{name}": value for name, value in self.reward_components.items()}}
