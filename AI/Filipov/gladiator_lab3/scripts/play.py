"""Watch a saved PPO policy in the pixel-art game view."""
import argparse
import sys
from pathlib import Path

import pygame
from stable_baselines3 import PPO

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from arena.config import load_config
from arena.env import GladiatorArenaEnv
from arena.game_view import GameView, GOLD, PAPER


def snapshot(world):
    return {"player": world.pos.copy(), "facing": world.facing,
            **{id(enemy): enemy.pos.copy() for enemy in world.enemies}}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--task", type=int, choices=range(1, 6))
    parser.add_argument("--config", required=True)
    parser.add_argument("--model", required=True)
    parser.add_argument("--seed", type=int, default=10000)
    parser.add_argument("--episodes", type=int, default=0, help="0 repeats until the window is closed")
    collision = parser.add_mutually_exclusive_group()
    collision.add_argument("--arcade-collision", dest="arcade_collision", action="store_true", default=None,
                           help="separate fighters as in the human game")
    collision.add_argument("--legacy-dynamics", dest="arcade_collision", action="store_false",
                           help="use the dynamics that allow body overlap")
    parser.add_argument("--smoke", action="store_true", help=argparse.SUPPRESS)
    args = parser.parse_args()
    cfg = load_config(args.config)
    if args.arcade_collision is not None:
        cfg["arcade_collision"] = args.arcade_collision
    if args.task and args.task != cfg["task"]:
        raise ValueError("--task disagrees with config")

    pygame.display.init()
    pygame.font.init()
    screen = pygame.display.set_mode(GameView.SIZE, pygame.HIDDEN if args.smoke else 0)
    pygame.display.set_caption("GLADIATOR RL ARENA — AGENT")
    view = GameView(screen)
    clock = pygame.time.Clock()
    env = GladiatorArenaEnv(cfg)
    model = PPO.load(args.model, device="cpu")
    episodes = 0
    running = True
    try:
        while running and (args.episodes == 0 or episodes < args.episodes):
            obs, _ = env.reset(seed=args.seed + episodes)
            ended = False
            info = {}
            while running and not ended:
                for event in pygame.event.get():
                    if event.type == pygame.QUIT or (event.type == pygame.KEYDOWN and event.key == pygame.K_ESCAPE):
                        running = False
                if not running:
                    break
                previous = snapshot(env.world)
                action, _ = model.predict(obs, deterministic=True)
                obs, _, terminated, truncated, info = env.step(action)
                for subframe in range(3):
                    view.draw_world(env.world, previous, (subframe + 1) / 3, [], env.last_events,
                                    cfg["task"], "AGENT", False)
                    pygame.display.flip()
                    if not args.smoke:
                        clock.tick(60)
                ended = terminated or truncated
            if ended:
                episodes += 1
                print(f"Episode {episodes}: success={info['success']}; metrics={info['metrics']}")
                title = "ЛИМИТ ВРЕМЕНИ" if truncated else ("ПОБЕДА" if info["success"] else "ПОРАЖЕНИЕ")
                view.text(title, 480, 335, 38, GOLD, center=True)
                view.text("Следующий раунд...", 480, 390, 22, PAPER, center=True)
                pygame.display.flip()
                if not args.smoke:
                    pygame.time.wait(750)
    except KeyboardInterrupt:
        pass
    finally:
        env.close()
        pygame.quit()


if __name__ == "__main__":
    main()
