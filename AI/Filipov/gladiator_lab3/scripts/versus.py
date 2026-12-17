"""Play a local two-player match, challenge the champion, or watch two policies."""
import argparse
from math import atan2
import os

import pygame

from common import ROOT, load_config
from arena.env import COMPOUND
from arena.game_view import GameView, GOLD, PAPER, RED, TEAL, RESULT_DELAY
from arena.versus import Match


PLAYER_KEYS = (
    (pygame.KSCAN_W, pygame.KSCAN_S, pygame.KSCAN_A, pygame.KSCAN_D, pygame.KSCAN_Q, pygame.KSCAN_E,
     pygame.KSCAN_F, pygame.KSCAN_G, pygame.KSCAN_H),
    (pygame.KSCAN_UP, pygame.KSCAN_DOWN, pygame.KSCAN_LEFT, pygame.KSCAN_RIGHT, pygame.KSCAN_O, pygame.KSCAN_P,
     pygame.KSCAN_J, pygame.KSCAN_K, pygame.KSCAN_L),
)


def human_move(keys, bindings):
    forward, back, left, right, turn_left, turn_right, spear, shield, kick = bindings
    combat = 3 if kick in keys else 2 if shield in keys else int(spear in keys)
    return (int(forward in keys) - int(back in keys), int(left in keys) - int(right in keys),
            int(turn_left in keys) - int(turn_right in keys), combat)


def draw(view, match, names, result, impacts):
    view.backdrop()
    view.screen.blit(view.combat_floor, (0, 0))
    for index, fighter in enumerate(match.fighters):
        attacks = [(match.cfg[weapon]["cooldown"] - getattr(fighter, f"{weapon}_cd"), weapon)
                   for weapon in ("spear", "kick") if getattr(fighter, f"{weapon}_cd") > 0]
        action_age, attack = min(attacks, default=(10.0, "idle"))
        pose = "shield" if fighter.shield else attack if action_age < .34 else "idle"
        view.sprite("gladiator" if index == 0 else "spearman", fighter.pos, fighter.facing,
                    view.time, stunned=fighter.stun > 0, pose=pose,
                    speed=float((fighter.velocity @ fighter.velocity) ** 0.5),
                    action_age=action_age, impact=impacts[index])
        color = TEAL if index == 0 else GOLD
        y = 126 + index * 175
        view.text(names[index], 670, y, 22, color)
        for label, fraction, bar_color, offset in (
            ("HP", fighter.hp / match.cfg["player"]["hp"], RED, 43),
            ("Выносливость", fighter.stamina, color, 88),
        ):
            view.text(label, 670, y + offset, 15)
            pygame.draw.rect(view.screen, (58, 63, 67), (670, y + offset + 22, 246, 8))
            pygame.draw.rect(view.screen, bar_color, (670, y + offset + 22, round(246 * fraction), 8))
    seconds_left = max(0, (match.cfg["max_steps"] - match.steps) * match.cfg["dt"])
    view.text(f"{seconds_left:04.1f} с", 670, 55, 38)
    view.text("Enter — новый раунд", 670, 590, 15)
    view.text("Esc — выход", 670, 616, 15)
    if result:
        view.panel(pygame.Rect(92, 275, 456, 100))
        view.text(result, 320, 304, 28, PAPER, center=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--champion", action="store_true", help="Side 2 is the bundled PPO champion")
    parser.add_argument("--model", help="Side 1 is a saved PPO model (requires --champion)")
    parser.add_argument("--seed", type=int, default=123)
    parser.add_argument("--smoke", action="store_true", help=argparse.SUPPRESS)
    args = parser.parse_args()
    if args.model and not args.champion:
        parser.error("--model requires --champion")
    cfg = load_config(ROOT / "configs/lab3/versus.yaml")
    models = [None, None]
    if args.champion:
        os.environ.setdefault("OMP_NUM_THREADS", "1")
        from stable_baselines3 import PPO

        models[1] = PPO.load(ROOT / cfg["opponent_model"], device="cpu")
        if args.model:
            models[0] = PPO.load(args.model, device="cpu")
    names = ["Агент" if args.model else "Игрок 1", "Чемпион PPO" if args.champion else "Игрок 2"]
    pygame.init()
    try:
        view = GameView(pygame.display.set_mode(GameView.SIZE))
        pygame.display.set_caption("Gladiator RL Arena — Versus")
        clock = pygame.time.Clock()
        seed = args.seed
        match = Match(cfg, seed)
        impacts = [None, None]
        elapsed = 0.0
        finished_at = None
        keys = set()
        while True:
            dt = clock.tick(60) / 1000
            for event in pygame.event.get():
                if event.type == pygame.QUIT or (event.type == pygame.KEYDOWN and event.key == pygame.K_ESCAPE):
                    return
                if event.type == pygame.KEYDOWN:
                    keys.add(event.scancode)
                elif event.type == pygame.KEYUP:
                    keys.discard(event.scancode)
                elif event.type == pygame.WINDOWFOCUSLOST:
                    keys.clear()
                if (event.type == pygame.KEYDOWN and event.key == pygame.K_RETURN
                        and finished_at is not None and view.time - finished_at >= RESULT_DELAY):
                    seed += 1
                    match = Match(cfg, seed)
                    finished_at, elapsed, impacts = None, 0.0, [None, None]
            for index, impact in enumerate(impacts):
                if impact is not None:
                    impact["age"] += dt
                    if impact["kind"] == "hit" and impact["age"] > .26:
                        impacts[index] = None
            elapsed += dt
            if finished_at is None and elapsed >= cfg["dt"]:
                elapsed -= cfg["dt"]
                moves = [human_move(keys, PLAYER_KEYS[index]) if model is None else
                         COMPOUND[int(model.predict(match.observe(index), deterministic=True)[0])]
                         for index, model in enumerate(models)]
                health = [fighter.hp for fighter in match.fighters]
                _, terminated, truncated = match.step(moves)
                for index, fighter in enumerate(match.fighters):
                    if fighter.hp < health[index]:
                        dx, dy = fighter.pos - match.fighters[1 - index].pos
                        impacts[index] = {"kind": "hit" if fighter.hp else "fall", "age": 0.0,
                                          "angle": atan2(dy, dx)}
                if terminated or truncated:
                    finished_at = view.time
                if args.smoke and match.steps >= 3:
                    return
            result = ""
            if finished_at is not None and view.time - finished_at >= RESULT_DELAY:
                result = "Ничья" if match.winner is None else f"{names[match.winner]} побеждает"
            draw(view, match, names, result, impacts)
            pygame.display.flip()
    finally:
        pygame.quit()


if __name__ == "__main__":
    main()
