"""Pixel-art presentation for the human game. No rendering runs during RL training."""
from __future__ import annotations

import math
from pathlib import Path

import pygame

from .topdown_sprites import FRAMES, build_sprite


ROOT = Path(__file__).resolve().parents[1]
INK = (12, 20, 29)
PAPER = (244, 224, 180)
GOLD = (242, 186, 85)
TEAL = (94, 217, 204)
RED = (226, 91, 84)
HIT_DURATION = .26
FALL_DURATION = .82
RESULT_DELAY = 1.0


def combat_snapshot(world):
    return world.hp, {id(enemy): (enemy.hp, enemy.kind, enemy.pos.copy()) for enemy in world.enemies}


def damage_effects(world, snapshot):
    player_hp, enemies = snapshot
    effects = []
    remaining = {id(enemy): enemy for enemy in world.enemies}
    for actor, (hp, kind, old_pos) in enemies.items():
        enemy = remaining.get(actor)
        if enemy is not None and enemy.hp >= hp:
            continue
        pos = old_pos if enemy is None else enemy.pos.copy()
        angle = math.atan2(pos[1] - world.pos[1], pos[0] - world.pos[0])
        effects.append({"kind": "fall" if enemy is None else "hit", "actor": actor,
                        "fighter": kind, "pos": pos, "angle": angle, "age": 0.0})
    if world.hp < player_hp:
        attack = next((event for event in reversed(world.visual_events)
                       if event["kind"] in ("enemy_attack", "brute_slam", "spear_lunge")), None)
        angle = world.facing + math.pi if attack is None else attack["angle"]
        effects.append({"kind": "fall" if world.hp <= 0 else "hit", "actor": "player",
                        "fighter": "gladiator", "pos": world.pos.copy(), "angle": angle, "age": 0.0})
    return effects


def advance_effects(effects, dt):
    for effect in effects:
        effect["age"] += dt
    return [effect for effect in effects if effect["age"] <
            (RESULT_DELAY + .1 if effect["kind"] == "fall" else .34)]


def world_xy(pos):
    return (320 + pos[0] * 40, 320 - pos[1] * 40)


def combat_camera(pos):
    zoom = 1.5
    x, y = (coord * zoom for coord in world_xy(pos))
    crop_x = max(0, min(320, round(x - 320)))
    crop_y = max(0, min(320, round(y - 320)))
    return crop_x, crop_y, x - crop_x, y - crop_y


def combat_arc(surface, position, facing, radius, aperture, color, width):
    x, y = position
    points = [(round(x + radius * math.cos(facing + aperture * i / 12)),
               round(y - radius * math.sin(facing + aperture * i / 12)))
              for i in range(-12, 13)]
    pygame.draw.lines(surface, color, False, points, width)


class GameView:
    SIZE = (960, 720)

    def __init__(self, screen):
        self.screen = screen
        self.floor = pygame.image.load(str(ROOT / "assets/arena_floor.png")).convert()
        # Keep the stone rim, but quiet the detailed sand under the fighters.
        self.combat_floor = self.floor.copy()
        sand = pygame.Surface((640, 640), pygame.SRCALPHA)
        pygame.draw.circle(sand, (195, 157, 101, 164), (320, 320), 279)
        self.combat_floor.blit(sand, (0, 0))
        self.base_sprites = {}
        self.sprite_cache = {}
        self.text_cache = {}
        self.fonts = {size: pygame.font.SysFont("dejavusans", size, bold=True)
                      for size in (15, 18, 22, 28, 38, 54)}
        self.time = 0.0
        self.action_started = {"spear": -10.0, "kick": -10.0, "dash": -10.0}
        self.action_counts = {"spear": 0, "kick": 0, "dash": 0}
        self.last_world_steps = -1

    def text(self, content, x, y, size=18, color=PAPER, center=False):
        key = (str(content), size, color)
        surface = self.text_cache.get(key)
        if surface is None:
            surface = self.fonts[size].render(key[0], True, color)
            if len(self.text_cache) > 512:
                self.text_cache.clear()
            self.text_cache[key] = surface
        rect = surface.get_rect()
        rect.midtop = (x, y) if center else rect.topleft
        if not center:
            rect.topleft = (x, y)
        self.screen.blit(surface, rect)
        return rect

    def panel(self, rect, fill=(20, 29, 38), border=GOLD):
        pygame.draw.rect(self.screen, INK, rect.move(4, 4))
        pygame.draw.rect(self.screen, fill, rect)
        pygame.draw.rect(self.screen, border, rect, 3)
        for x in (rect.left + 7, rect.right - 10):
            for y in (rect.top + 7, rect.bottom - 10):
                pygame.draw.rect(self.screen, border, (x, y, 4, 4))

    def button(self, label, rect, selected=False, hint=""):
        self.panel(rect, (47, 58, 65) if selected else (25, 36, 45), TEAL if selected else (92, 100, 102))
        self.text(label, rect.x + 18, rect.y + 11, 22, PAPER if selected else (192, 188, 170))
        if hint:
            self.text(hint, rect.right - 115, rect.y + 14, 15, TEAL if selected else (142, 149, 145))

    def backdrop(self):
        self.time += 1 / 60
        self.screen.fill((17, 24, 32))
        self.screen.blit(self.floor, (0, 0))
        shade = pygame.Surface((640, 640), pygame.SRCALPHA)
        shade.fill((7, 13, 23, 125))
        self.screen.blit(shade, (0, 0))
        pygame.draw.rect(self.screen, (23, 35, 43), (640, 0, 320, 720))
        pygame.draw.rect(self.screen, GOLD, (636, 0, 4, 720))

    def sprite(self, kind, position, facing, tick, stunned=False, pose="idle",
               speed=0.0, action_age=10.0, windup=0.0, impact=None):
        if impact is not None and pose != "knockback":
            pose = impact["kind"]
        elif stunned and pose != "knockback":
            pose = "stunned"
        elif pose == "idle" and windup > 0:
            pose = "windup"
        elif pose == "idle" and windup < -0.38:
            pose = "attack"
        elif pose == "idle" and windup < 0:
            pose = "recover"
        elif pose == "idle" and speed > 0.45:
            pose = "walk"
        if pose in ("hit", "fall"):
            duration = HIT_DURATION if pose == "hit" else FALL_DURATION * .56
            frame = min(FRAMES - 1, int(impact["age"] / duration * FRAMES))
        elif pose in ("spear", "kick"):
            frame = min(FRAMES - 1, int(max(0.0, action_age) / 0.34 * FRAMES))
        elif pose == "windup":
            frame = min(FRAMES - 1, int(max(0.0, windup) * FRAMES))
        elif pose == "attack":
            frame = min(FRAMES - 1, max(0, int((1.0 + windup) / .62 * FRAMES)))
        elif pose == "recover":
            frame = FRAMES - 1
        else:
            frame = int(tick * (20 if pose == "walk" else 12)) % FRAMES
        base_key = (kind, pose, frame)
        if base_key not in self.base_sprites:
            # Match the visual body diameter to the physics collision radius.
            # A full-size sprite made adjacent combatants read as one shape.
            self.base_sprites[base_key] = pygame.transform.scale(
                build_sprite(*base_key), (92, 92))
        angle = int(round((math.degrees(facing) - 90) / 5) * 5) % 360
        key = (*base_key, angle)
        if key not in self.sprite_cache:
            if len(self.sprite_cache) > 768:
                self.sprite_cache.clear()
            self.sprite_cache[key] = pygame.transform.rotate(self.base_sprites[base_key], angle)
        image = self.sprite_cache[key]
        x, y = world_xy(position)
        pygame.draw.ellipse(self.screen, (70, 49, 39), (x - 19, y + 11, 38, 13))
        ring = TEAL if kind == "gladiator" else (RED if kind == "brute" else GOLD)
        pygame.draw.ellipse(self.screen, ring, (x - 17, y + 8, 34, 17), 2)
        if speed > 0.5:
            side_x, side_y = -math.sin(facing), math.cos(facing)
            foot = 1 if frame < 2 else -1
            for index in range(2):
                dust_x = x - math.cos(facing) * (11 + index * 7) + side_x * foot * 7
                dust_y = y + math.sin(facing) * (11 + index * 7) - side_y * foot * 7 + 9
                pygame.draw.circle(self.screen, (197, 158, 101),
                                   (round(dust_x), round(dust_y)), max(1, 3 - index))
        if impact is not None and impact["age"] < .08:
            flash = image.copy()
            flash.fill((55, 43, 28, 0), special_flags=pygame.BLEND_RGBA_ADD)
            image = flash
        elif pose == "fall" and kind != "gladiator":
            image = image.copy()
            image.set_alpha(round(255 * min(1, max(0, (FALL_DURATION - impact["age"]) / .20))))
        if impact is not None and pose != "knockback":
            progress = min(1.0, impact["age"] / (HIT_DURATION if pose == "hit" else FALL_DURATION))
            offset = math.sin(math.pi * progress ** .55) * 7 if pose == "hit" else 12 * min(1, progress * 2.1)
            x += math.cos(impact["angle"]) * offset
            y -= math.sin(impact["angle"]) * offset
        rect = image.get_rect(center=(round(x), round(y)))
        self.screen.blit(image, rect)
        if stunned:
            for phase in (0, 2.1, 4.2):
                sx = x + math.cos(tick * 5 + phase) * 25
                sy = y - 28 + math.sin(tick * 5 + phase) * 7
                points = ((sx, sy - 4), (sx + 3, sy), (sx, sy + 4), (sx - 3, sy))
                pygame.draw.polygon(self.screen, PAPER, points)

    def draw_world(self, world, previous, alpha, effects, events, task, difficulty, tutorial=False):
        if world.steps < self.last_world_steps:
            self.action_counts = {"spear": 0, "kick": 0, "dash": 0}
            self.action_started = {"spear": -10.0, "kick": -10.0, "dash": -10.0}
        self.last_world_steps = world.steps
        self.time += 1 / 60
        for name, count in (("spear", world.spear_uses), ("kick", world.kick_uses),
                            ("dash", world.dashes)):
            if count != self.action_counts[name]:
                if count > self.action_counts[name]:
                    self.action_started[name] = self.time
                self.action_counts[name] = count
        self.screen.fill((17, 24, 32))
        self.screen.blit(self.combat_floor, (0, 0))
        pygame.draw.rect(self.screen, (23, 35, 43), (640, 0, 320, 720))
        pygame.draw.rect(self.screen, GOLD, (636, 0, 4, 720))
        player_old = previous.get("player", world.pos)
        player_pos = player_old * (1 - alpha) + world.pos * alpha
        facing = previous.get("facing", world.facing)
        delta = (world.facing - facing + math.pi) % (2 * math.pi) - math.pi
        facing += delta * alpha
        entities = [(world_xy(player_pos)[1], "gladiator", player_pos, facing, None)]
        for enemy in world.enemies:
            old = previous.get(id(enemy), enemy.pos)
            position = old * (1 - alpha) + enemy.pos * alpha
            target = player_pos - position
            direction = math.atan2(target[1], target[0])
            entities.append((world_xy(position)[1], enemy.kind, position, direction, enemy))
        impacts = {effect["actor"]: effect for effect in effects
                   if effect["kind"] == "fall" or (effect["kind"] == "hit" and effect["age"] < HIT_DURATION)}
        for effect in impacts.values():
            if effect["kind"] == "fall" and effect["actor"] != "player":
                self.sprite(effect["fighter"], effect["pos"], effect["angle"] + math.pi,
                            self.time, impact=effect)
        # Draw actors from the back of the arena to the front; a nearby fighter
        # must not be hidden simply because the gladiator is always drawn last.
        for _, kind, pos, angle, enemy in sorted(entities, key=lambda item: item[0]):
            windup = 0.0
            if enemy is not None and enemy.state in ("windup", "slam_windup"):
                x, y = world_xy(pos)
                spec = world.cfg["enemies"][kind]
                slam = enemy.state == "slam_windup"
                duration = spec["windup"] * (spec["slam_windup_factor"] if slam else 1.0)
                progress = 1 - enemy.timer / duration
                windup = max(0.0, min(progress, 1.0))
                radius = int(spec["slam_radius"] * 40) if slam else int(24 + progress * 18)
                pygame.draw.circle(self.screen, GOLD if kind != "brute" else RED, (round(x), round(y)), radius, 3)
                if slam:
                    pygame.draw.circle(self.screen, GOLD, (round(x), round(y)),
                                       max(5, round(radius * windup)), 2)
                else:
                    to_player = world.pos - enemy.pos
                    length = max(float((to_player ** 2).sum()) ** .5, 1e-5)
                    endpoint = (x + to_player[0] / length * spec["range"] * 40,
                                y - to_player[1] / length * spec["range"] * 40)
                    pygame.draw.line(self.screen, (249, 156, 91), (x, y), endpoint, 2)
            elif enemy is not None and enemy.state == "combo_pause":
                x, y = world_xy(pos)
                pygame.draw.circle(self.screen, RED, (round(x), round(y)), 31, 2)
            elif enemy is not None and enemy.state == "recover":
                recovery = world.cfg["enemies"][kind]["recovery"]
                windup = -max(0.0, min(enemy.timer / recovery, 1.0))
            pose = "idle"
            action_age = 10.0
            if enemy is None:
                if world.shield:
                    pose = "shield"
                elif self.time - self.action_started["spear"] < 0.34:
                    pose = "spear"
                    action_age = self.time - self.action_started["spear"]
                elif self.time - self.action_started["kick"] < 0.34:
                    pose = "kick"
                    action_age = self.time - self.action_started["kick"]
            elif enemy.knockback_time > 0:
                pose = "knockback"
            velocity = world.velocity if enemy is None else enemy.velocity
            if enemy is not None and enemy.knockback_time > 0:
                velocity = enemy.knockback_velocity
                x, y = world_xy(pos)
                travel = float((velocity[0] ** 2 + velocity[1] ** 2) ** .5)
                if travel > 0.1:
                    ux, uy = velocity / travel
                    for offset in (-8, 0, 8):
                        side_x, side_y = -uy * offset, -ux * offset
                        start = (x - ux * 20 + side_x, y + uy * 20 + side_y)
                        end = (x - ux * 38 + side_x, y + uy * 38 + side_y)
                        pygame.draw.line(self.screen, PAPER, start, end, 2)
            speed = float((velocity[0] ** 2 + velocity[1] ** 2) ** .5)
            impact = impacts.get("player" if enemy is None else id(enemy))
            if enemy is None and world.hp <= 0 and impact is None:
                impact = {"kind": "fall", "age": FALL_DURATION, "angle": angle + math.pi}
            if pose == "shield":
                combat_arc(self.screen, world_xy(pos), angle, 26, 0.78, (68, 132, 126), 3)
            self.sprite(kind, pos, angle, self.time, stunned=enemy is not None and enemy.state == "stunned",
                        pose=pose, speed=speed, action_age=action_age, windup=windup, impact=impact)
            if enemy is not None:
                x, y = world_xy(pos)
                max_hp = world.cfg["enemies"][kind]["hp"]
                pygame.draw.rect(self.screen, INK, (x - 22, y - 43, 44, 7))
                pygame.draw.rect(self.screen, RED, (x - 20, y - 41, 40 * max(enemy.hp / max_hp, 0), 3))
        for effect in effects:
            x, y = world_xy(effect["pos"])
            age = effect["age"]
            if effect["kind"] == "spear":
                length = 28 + math.sin(min(age / .24, 1) * math.pi) * 65
                theta = effect["angle"]
                target = (x + math.cos(theta) * length, y - math.sin(theta) * length)
                pygame.draw.line(self.screen, (111, 216, 209), (x, y), target, max(1, int(12 - age * 28)))
                pygame.draw.line(self.screen, (255, 241, 179), (x, y), target, max(1, int(5 - age * 11)))
                for side in (-1, 1):
                    end = (target[0] - math.cos(theta + side * .55) * 14,
                           target[1] + math.sin(theta + side * .55) * 14)
                    pygame.draw.line(self.screen, PAPER, target, end, 2)
            elif effect["kind"] == "kick":
                theta = effect["angle"]
                strength = max(0, 1 - age / .24)
                if strength:
                    center = (x + math.cos(theta) * (17 + age * 30), y - math.sin(theta) * (17 + age * 30))
                    combat_arc(self.screen, center, theta, 19 + age * 83, .68, GOLD, max(1, round(strength * 6)))
                    combat_arc(self.screen, center, theta, 22 + age * 84, .48, PAPER, max(1, round(strength * 3)))
            elif effect["kind"] in ("parry", "dash"):
                color = TEAL if effect["kind"] in ("parry", "dash") else GOLD
                pygame.draw.circle(self.screen, color, (round(x), round(y)), int(13 + age * 120), max(1, int(5 - age * 13)))
                if effect["kind"] == "dash":
                    for index in range(3):
                        trail = (x - math.cos(effect["angle"]) * (15 + index * 13 + age * 42),
                                 y + math.sin(effect["angle"]) * (15 + index * 13 + age * 42))
                        pygame.draw.circle(self.screen, (197, 176, 125),
                                           (round(trail[0]), round(trail[1])), max(1, 5 - index))
                elif effect["kind"] == "parry":
                    for index in range(6):
                        theta = effect["angle"] + (index - 2.5) * .23
                        reach = 25 + age * 80
                        pygame.draw.line(self.screen, PAPER,
                                         (x + math.cos(theta) * reach, y - math.sin(theta) * reach),
                                         (x + math.cos(theta) * (reach + 11), y - math.sin(theta) * (reach + 11)), 2)
            elif effect["kind"] in ("hit", "fall") and age < .28:
                for i in range(5):
                    theta = effect["angle"] + (i - 2) * .44
                    ux, uy = math.cos(theta), -math.sin(theta)
                    distance = 11 + age * (75 + i * 8)
                    length = max(2, 11 - age * 31)
                    pygame.draw.line(self.screen, PAPER if i % 2 else GOLD,
                                     (x + ux * distance, y + uy * distance),
                                     (x + ux * (distance + length), y + uy * (distance + length)), 2)
            elif effect["kind"] == "enemy_attack":
                direction = effect["angle"]
                reach = {"swordsman": 42, "spearman": 92, "brute": 56}[effect["enemy"]]
                color = RED if effect["enemy"] != "brute" else GOLD
                center = (x + math.cos(direction) * reach * 0.6,
                          y - math.sin(direction) * reach * 0.6)
                width = max(1, int(7 - age * 26))
                if effect["enemy"] == "swordsman":
                    combat_arc(self.screen, (x, y), direction, reach + age * 26, .82, color, width)
                elif effect["enemy"] == "spearman":
                    pygame.draw.line(self.screen, color, (x, y), center, width)
                else:
                    combat_arc(self.screen, center, direction, 12 + age * 55, 1.3, color, width)
            elif effect["kind"] == "body_collision":
                pygame.draw.circle(self.screen, TEAL, (round(x), round(y)),
                                   int(9 + age * 105), max(1, int(5 - age * 12)))
                for index in range(8):
                    theta = index * math.tau / 8 + effect["angle"]
                    reach = 10 + age * 105
                    tip = (x + math.cos(theta) * reach, y + math.sin(theta) * reach)
                    pygame.draw.line(self.screen, PAPER, (x, y), tip, 2)
            elif effect["kind"] == "brute_slam":
                pygame.draw.circle(self.screen, RED, (round(x), round(y)),
                                   int(18 + age * 190), max(1, int(6 - age * 16)))
                pygame.draw.circle(self.screen, GOLD, (round(x), round(y)),
                                   int(9 + age * 135), 2)
            elif effect["kind"] == "spear_lunge":
                theta = effect["angle"]
                start = (x - math.cos(theta) * 22, y + math.sin(theta) * 22)
                tip = (x + math.cos(theta) * (38 + age * 40),
                       y - math.sin(theta) * (38 + age * 40))
                pygame.draw.line(self.screen, RED, start, tip, max(1, int(5 - age * 12)))
        if world.shield:
            x, y = world_xy(player_pos)
            radius = 34
            start = -(world.facing + world.cfg["shield"]["arc"] / 2)
            end = -(world.facing - world.cfg["shield"]["arc"] / 2)
            pygame.draw.arc(self.screen, TEAL, (x-radius, y-radius, radius*2, radius*2), start, end, 5)
        # Magnify only the battlefield; the UI stays sharp and fixed. Nearest
        # neighbour keeps the larger character pixels crisp, and the crop follows
        # the gladiator so combat near the arena edge remains visible.
        enlarged = pygame.transform.scale(self.screen.subsurface((0, 0, 640, 640)),
                                          (960, 960))
        crop_x, crop_y, _, _ = combat_camera(player_pos)
        self.screen.blit(enlarged, (0, 0), pygame.Rect(crop_x, crop_y, 640, 640))
        self._hud(world, events, task, difficulty, tutorial)

    def _bar(self, label, value, maximum, y, color):
        self.text(label, 666, y, 15, (160, 180, 184))
        pygame.draw.rect(self.screen, INK, (666, y + 25, 265, 18))
        pygame.draw.rect(self.screen, color, (668, y + 27, 261 * max(0, min(value / maximum, 1)), 14))

    def _hud(self, world, events, task, difficulty, tutorial):
        agent_replay = difficulty == "AGENT"
        for top, height in ((94, 121), (231, 171), (412, 98)):
            rect = pygame.Rect(653, top, 293, height)
            pygame.draw.rect(self.screen, (12, 22, 29), rect.move(3, 3))
            pygame.draw.rect(self.screen, (29, 43, 49), rect)
            pygame.draw.rect(self.screen, (75, 95, 91), rect, 1)
            pygame.draw.line(self.screen, GOLD, (rect.left + 9, top + 1),
                             (rect.left + 56, top + 1), 2)
        self.text("GLADIATOR", 664, 22, 28, GOLD)
        self.text("RL ARENA", 664, 54, 22, TEAL)
        self._bar("ЗДОРОВЬЕ", world.hp, world.cfg["player"]["hp"], 101, RED)
        self._bar("ВЫНОСЛИВОСТЬ", world.stamina, 1, 163, TEAL)
        mode = "PPO" if agent_replay else difficulty.upper()
        self.text(f"АРЕНА {task}   •   {mode}", 665, 239, 18, PAPER)
        self.text(f"Время   {world.steps * world.cfg['dt']:.1f} с", 665, 278, 18)
        self.text(f"Волна   {world.wave}     Враги   {len(world.enemies)}", 665, 308, 18)
        self.text(f"Убийства {int(world.kills)}   Цепные {world.chain_hits}", 665, 338, 18)
        self.text(f"Награда   {world.reward_total:+.2f}", 665, 368, 18, GOLD)
        self.text("КОПЬЁ", 665, 423, 15, GOLD)
        self.text("ГОТОВО" if world.spear_cd <= 0 else f"{world.spear_cd:.1f} с", 816, 423, 15, TEAL)
        self.text("УДАР НОГОЙ", 665, 451, 15, GOLD)
        self.text("ГОТОВО" if world.kick_cd <= 0 else f"{world.kick_cd:.1f} с", 816, 451, 15, TEAL)
        if agent_replay:
            self.text("ЩИТ", 665, 479, 15, GOLD)
            self.text("ПОДНЯТ" if world.shield else "ОПУЩЕН", 816, 479, 15, TEAL)
        else:
            self.text("РЫВОК", 665, 479, 15, GOLD)
            self.text("ГОТОВО" if world.dash_cd <= 0 else f"{world.dash_cd:.1f} с", 816, 479, 15, TEAL)
        if tutorial:
            self.panel(pygame.Rect(653, 518, 293, 118), (31, 43, 49), TEAL)
            for i, line in enumerate(("WASD / стрелки — движение", "ЛКМ — копьё   ПКМ — щит", "SPACE — нога   SHIFT — рывок")):
                self.text(line, 668, 533 + i * 29, 15)
        else:
            if agent_replay:
                self.text("ПОВТОР ОБУЧЕННОЙ МОДЕЛИ", 665, 532, 15, (163, 179, 180))
            else:
                self.text("ЛКМ копьё  •  ПКМ щит", 665, 532, 15, (163, 179, 180))
                self.text("SPACE удар  •  ESC пауза", 665, 556, 15, (163, 179, 180))
            if world.brute_pending:
                remaining = world.cfg["task4_brute_delay_seconds"] - world.steps * world.cfg["dt"]
                self.text(f"ГРОМИЛА ЧЕРЕЗ {remaining:.1f} с", 665, 600, 18, GOLD)
        pygame.draw.rect(self.screen, (23, 35, 43), (0, 640, 640, 80))
        pygame.draw.rect(self.screen, GOLD, (0, 637, 640, 3))
        if events:
            names = {"damage_dealt": "Урон", "kill": "Убийство", "parry_stun": "Парирование",
                     "successful_block": "Блок", "kick_stun": "Оглушение", "damage_taken": "Получен урон",
                     "spear_miss": "Промах", "task_complete": "Победа",
                     "enemy_collision": "Столкновение"}
            visible = [(names[k], world.cfg["reward"][k] * v) for k, v in events.items() if k in names]
            for i, (label, amount) in enumerate(visible[:3]):
                self.text(f"{label}: {amount:+.2f}", 19 + i * 205, 655, 15, TEAL if amount >= 0 else RED)
        footer = "КОМПОНЕНТЫ НАГРАДЫ ЗА ТЕКУЩИЙ ШАГ" if agent_replay else "ПРОБЕЛ — удар ногой     SHIFT — рывок"
        self.text(footer, 18, 686, 15, (150, 165, 167))
