"""Use the same deterministic level seeds for all compared policies."""
import argparse
import csv
import json
from importlib.util import find_spec
import time
from pathlib import Path
import numpy as np
import yaml
from stable_baselines3 import PPO
from common import ROOT, make_env, load_config
from arena.env import COMPOUND


def suppress_combat_action(action, combat_name):
    """Keep movement, but replace one chosen combat input by no combat."""
    if combat_name is None:
        return action
    combat_id = {"spear": 1, "shield": 2, "kick": 3}[combat_name]
    movement = COMPOUND[int(action)]
    if movement[3] != combat_id:
        return action
    return COMPOUND.index((*movement[:3], 0))


def primitive_action(name, env, step):
    if name == "random":
        return env.action_space.sample()
    if env.cfg["action_mode"] != "compound":
        raise ValueError("Primitive controls require compound action mode")
    if name == "stay": return 0
    if name == "spear": return 7
    if name == "shield": return 8
    if name == "kick": return 9
    if name == "kick_pulse": return 9 if step % 2 == 0 else 0
    if name == "spear_pulse": return 7 if step % 2 == 0 else 0
    if name == "circle": return 5 if step % 10 < 5 else 1
    if name == "shield_backpedal": return 14
    if name == "spear_backpedal": return 13
    if name == "heuristic":
        from reference_policy import heuristic_action

        return heuristic_action(env)
    raise ValueError(name)


def evaluate(config, model=None, policy="random", episodes=100, seed_start=10000,
             csv_path=None, disable_combat=None, reward_settings=None):
    if episodes < 1 or seed_start < 0:
        raise ValueError("Evaluation requires positive episodes and a nonnegative seed")
    cfg = load_config(config)
    if reward_settings is not None:
        with open(reward_settings, encoding="utf-8") as handle:
            cfg["reward"] = yaml.safe_load(handle)["reward"]
    if disable_combat and cfg["action_mode"] != "compound":
        raise ValueError("Combat suppression requires compound action mode")
    env = make_env(cfg)
    agent = PPO.load(model, env=env, device="cpu") if model else None
    rows = []
    start = time.perf_counter()
    for episode in range(episodes):
        seed = seed_start + episode
        obs, _ = env.reset(seed=seed)
        env.action_space.seed(seed)
        done = False
        steps = 0
        total_reward = 0.0
        while not done:
            action = agent.predict(obs, deterministic=True)[0] if agent else primitive_action(policy, env, steps)
            action = suppress_combat_action(action, disable_combat)
            obs, reward, terminated, truncated, info = env.step(action)
            total_reward += reward
            steps += 1
            done = terminated or truncated
        rows.append({"seed": seed, "reward": total_reward, "success": int(info["success"]),
                     "timeout": int(truncated),
                     "steps": steps, "initial_enemies": "+".join(info["initial_enemies"]),
                     "remaining_enemies": "+".join(info["remaining_enemies"]),
                     **info["metrics"]})
    env.close()
    wall = time.perf_counter() - start
    summary = {"task": cfg["task"], "policy": str(model or policy), "disabled_combat": disable_combat,
               "episodes": episodes,
               "seed_start": seed_start, "wall_seconds": wall,
               "steps_per_second": sum(r["steps"] for r in rows) / wall,
               "success_rate": float(np.mean([r["success"] for r in rows])),
               "timeout_rate": float(np.mean([r["timeout"] for r in rows])),
               "mean_reward": float(np.mean([r["reward"] for r in rows])),
               "median_reward": float(np.median([r["reward"] for r in rows])),
               "mean_survival_time": float(np.mean([r["survival_time"] for r in rows])),
               "median_survival_time": float(np.median([r["survival_time"] for r in rows])),
               "mean_kills": float(np.mean([r["kills"] for r in rows])),
               "median_kills": float(np.median([r["kills"] for r in rows])),
               "mean_wave": float(np.mean([r["wave"] for r in rows])),
               "median_wave": float(np.median([r["wave"] for r in rows])),
               "mean_parries": float(np.mean([r["parries"] for r in rows])),
               "mean_kicks": float(np.mean([r["kicks"] for r in rows]))}
    for metric in ("damage_dealt", "damage_taken", "blocks", "spear_hit_rate",
                   "spear_uses", "kick_uses", "chain_hits", "kick_hits_per_use", "stamina_spent",
                   "max_simultaneous_enemies"):
        if metric in rows[0]:
            summary[f"mean_{metric}"] = float(np.mean([r[metric] for r in rows]))
    if cfg["opponent_model"]:
        summary["draw_rate"] = float(np.mean([r["draw"] for r in rows]))
        summary["loss_rate"] = float(np.mean([not r["draw"] and not r["success"] for r in rows]))
    if cfg["task"] in (2, 3):
        by_roster = {}
        for roster in sorted({row["initial_enemies"] for row in rows}):
            encounters = [row for row in rows if row["initial_enemies"] == roster]
            by_roster[roster] = {"episodes": len(encounters)}
            for metric in ("success", "survival_time", "damage_taken", "stamina_spent",
                           "parries", "kicks", "chain_hits"):
                by_roster[roster][metric] = float(np.mean([row[metric] for row in encounters]))
        summary["metrics_by_roster"] = by_roster
        summary["success_by_roster"] = {roster: metrics["success"] for roster, metrics in by_roster.items()}
    if cfg["task"] == 4:
        failures = [row for row in rows if not row["success"]]
        summary["remaining_enemy_rate_on_failure"] = {
            kind: sum(kind in row["remaining_enemies"].split("+") for row in failures) / len(failures)
            for kind in cfg["enemies"]
        } if failures else {}
    if csv_path:
        with open(csv_path, "w", newline="") as handle:
            writer = csv.DictWriter(handle, fieldnames=rows[0].keys())
            writer.writeheader()
            writer.writerows(rows)
    return summary


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--task", type=int, choices=range(1, 6))
    ap.add_argument("--config", required=True)
    ap.add_argument("--model")
    controls = ["random", "stay", "spear", "shield", "kick", "kick_pulse", "spear_pulse",
                "circle", "shield_backpedal", "spear_backpedal"]
    if find_spec("reference_policy") is not None:
        controls.append("heuristic")
    ap.add_argument("--policy", default="random", choices=controls)
    ap.add_argument("--episodes", type=int, default=100)
    ap.add_argument("--seed-start", type=int, default=10000)
    ap.add_argument("--name")
    ap.add_argument("--reward-settings", type=Path, help="Use fixed reward weights for evaluation")
    ap.add_argument("--disable-combat", choices=["spear", "shield", "kick"],
                    help="Diagnostic action ablation; movement is preserved")
    args = ap.parse_args()
    if args.episodes < 1 or args.seed_start < 0:
        ap.error("evaluation requires positive --episodes and a nonnegative --seed-start")
    if args.task and args.task != load_config(args.config)["task"]:
        raise ValueError("--task disagrees with config")
    name = args.name or f"task{load_config(args.config)['task']}_{Path(args.model).stem if args.model else args.policy}_{args.seed_start}{'_' + args.disable_combat + '_off' if args.disable_combat else ''}"
    (ROOT / "results").mkdir(exist_ok=True)
    summary = evaluate(args.config, args.model, args.policy, args.episodes, args.seed_start,
                       ROOT / "results" / f"{name}_episodes.csv", args.disable_combat, args.reward_settings)
    (ROOT / "results" / f"{name}_eval.json").write_text(json.dumps(summary, indent=2))
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
