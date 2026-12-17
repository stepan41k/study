"""Record an existing PPO policy with the new pixel-art game view."""
import argparse
import math
import shutil
import subprocess
import sys
from contextlib import ExitStack
from pathlib import Path

import numpy as np
from PIL import Image
import pygame
from stable_baselines3 import PPO

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from arena.config import load_config
from arena.env import GladiatorArenaEnv
from arena.game_view import (GameView, GOLD, PAPER, RESULT_DELAY,
                             advance_effects, combat_snapshot, damage_effects)


def snapshot(world):
    return {"player": world.pos.copy(), "facing": world.facing,
            **{id(enemy): enemy.pos.copy() for enemy in world.enemies}}


def capture(screen):
    pixels = np.transpose(pygame.surfarray.array3d(screen), (1, 0, 2))
    return Image.fromarray(pixels).resize((720, 540), Image.Resampling.NEAREST)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--config", required=True)
    parser.add_argument("--model", required=True)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--seed", type=int, default=10000)
    parser.add_argument("--seconds", type=float, default=8)
    collision = parser.add_mutually_exclusive_group()
    collision.add_argument("--arcade-collision", dest="arcade_collision", action="store_true", default=None,
                           help="separate fighters as in the human game")
    collision.add_argument("--legacy-dynamics", dest="arcade_collision", action="store_false",
                           help="use the dynamics that allow body overlap")
    args = parser.parse_args()
    cfg = load_config(args.config)
    if not np.isfinite(args.seconds) or args.seconds < cfg["dt"]:
        parser.error("--seconds must cover at least one simulation step")
    suffix = args.output.suffix.lower()
    if suffix not in (".gif", ".mp4"):
        parser.error("--output must end in .gif or .mp4")
    if suffix == ".mp4" and not shutil.which("ffmpeg"):
        parser.error("install FFmpeg to record MP4")
    if args.arcade_collision is not None:
        cfg["arcade_collision"] = args.arcade_collision
    pygame.display.init()
    pygame.font.init()
    screen = pygame.display.set_mode(GameView.SIZE, pygame.HIDDEN)
    view = GameView(screen)
    env = GladiatorArenaEnv(cfg)
    model = PPO.load(args.model, device="cpu")
    obs, _ = env.reset(seed=args.seed)
    frames = []
    frame_count = 0
    max_steps = min(int(args.seconds / cfg["dt"]), cfg["max_steps"])
    args.output.parent.mkdir(parents=True, exist_ok=True)
    try:
        with ExitStack() as stack:
            if suffix == ".mp4":
                encoder = stack.enter_context(subprocess.Popen(
                    ["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pixel_format", "rgb24",
                     "-video_size", "720x540", "-framerate", str(3 / cfg["dt"]), "-i", "pipe:0",
                     "-c:v", "libx264", "-pix_fmt", "yuv420p", "-movflags", "+faststart", str(args.output)],
                    stdin=subprocess.PIPE,
                ))
            else:
                encoder = None

            def write_frame(image, repeat=1):
                nonlocal frame_count
                frame_count += repeat
                if encoder is None:
                    frames.extend([image.convert("P", palette=Image.Palette.ADAPTIVE)] * repeat)
                else:
                    pixels = image.tobytes()
                    for _ in range(repeat):
                        encoder.stdin.write(pixels)

            result = record_episode(cfg, env, model, obs, max_steps, view, screen,
                                    write_frame, stride=1 if encoder else 5)
            if encoder:
                encoder.stdin.close()
                if encoder.wait():
                    raise RuntimeError(f"FFmpeg failed while writing {args.output}")
            else:
                frames[0].save(args.output, save_all=True, append_images=frames[1:],
                               duration=round(5 * cfg["dt"] * 1000 / 3),
                               loop=0, optimize=True, disposal=2)
        print(f"Saved {frame_count} frames: {args.output}")
        if result:
            print(f"Success: {result['success']}; metrics: {result['metrics']}")
    finally:
        env.close()
        pygame.quit()


def record_episode(cfg, env, model, obs, max_steps, view, screen, write_frame, stride):
    effects = []
    for step in range(max_steps):
        previous = snapshot(env.world)
        previous_uses = (env.world.spear_uses, env.world.kick_uses, env.world.dashes)
        before_damage = combat_snapshot(env.world)
        action, _ = model.predict(obs, deterministic=True)
        obs, _, terminated, truncated, info = env.step(action)
        for visual in env.world.visual_events:
            effects.append({**visual, "age": 0.0})
        for kind, before, after in zip(("spear", "kick", "dash"), previous_uses,
                                       (env.world.spear_uses, env.world.kick_uses, env.world.dashes)):
            if after > before:
                effects.append({"kind": kind, "pos": previous["player"],
                                "angle": previous["facing"], "age": 0.0})
        effects.extend(damage_effects(env.world, before_damage))
        for subframe in range(3):
            view.draw_world(env.world, previous, (subframe + 1) / 3, effects, env.last_events,
                            cfg["task"], "AGENT", False)
            effects = advance_effects(effects, cfg["dt"] / 3)
            if (step * 3 + subframe) % stride == 0:
                write_frame(capture(screen))
        if terminated or truncated:
            for frame in range(math.ceil(RESULT_DELAY / (cfg["dt"] / 3))):
                view.draw_world(env.world, previous, 1.0, effects, env.last_events,
                                cfg["task"], "AGENT", False)
                effects = advance_effects(effects, cfg["dt"] / 3)
                if ((step + 1) * 3 + frame) % stride == 0:
                    write_frame(capture(screen))
            label = "ЛИМИТ ВРЕМЕНИ" if truncated else ("ПОБЕДА" if info["success"] else "ПОРАЖЕНИЕ")
            view.text(label, 320, 265, 38, GOLD, center=True)
            view.text(f"Время: {info['metrics']['survival_time']:.1f} с", 320, 320, 22, PAPER, center=True)
            write_frame(capture(screen), repeat=max(1, round(3 / (stride * cfg["dt"]))))
            return info
    return None


if __name__ == "__main__":
    main()
