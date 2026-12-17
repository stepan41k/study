"""Headless PPO training with unique run names and machine-readable summary."""
import argparse
import json
import time
from pathlib import Path
from stable_baselines3 import PPO
from stable_baselines3.common.callbacks import BaseCallback, CheckpointCallback, CallbackList
from stable_baselines3.common.monitor import Monitor
from stable_baselines3.common.vec_env import DummyVecEnv
from common import ROOT, make_env, load_config


class MetricsCallback(BaseCallback):
    def _on_step(self):
        for info in self.locals.get("infos", []):
            if "episode" in info:
                for name, value in info.get("metrics", {}).items():
                    if isinstance(value, (int, float)):
                        self.logger.record_mean(f"arena/{name}", value)
                self.logger.record_mean("arena/success", int(info.get("success", False)))
        return True


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--task", type=int, choices=range(1, 6))
    ap.add_argument("--config", required=True)
    ap.add_argument("--seed", type=int)
    ap.add_argument("--steps", type=int)
    ap.add_argument("--name")
    ap.add_argument("--n-envs", type=int, default=1)
    ap.add_argument("--resume", help="Continue PPO training from this checkpoint")
    args = ap.parse_args()
    cfg = load_config(args.config)
    if args.task and args.task != cfg["task"]:
        raise ValueError("--task disagrees with config")
    seed = cfg["seed"] if args.seed is None else args.seed
    steps = cfg["train_steps"] if args.steps is None else args.steps
    if steps <= 0 or args.n_envs <= 0:
        raise ValueError("steps and n-envs must be positive")
    name = args.name or f"task{cfg['task']}_seed{seed}_{int(time.time())}"
    model_path = ROOT / "models" / name
    if model_path.with_suffix(".zip").exists():
        raise FileExistsError(model_path.with_suffix(".zip"))
    (ROOT / "logs").mkdir(exist_ok=True)
    (ROOT / "results").mkdir(exist_ok=True)
    model_path.parent.mkdir(exist_ok=True)
    env = DummyVecEnv([lambda i=i: Monitor(make_env(cfg, seed+i)) for i in range(args.n_envs)])
    ppo = cfg["ppo"]
    resume = args.resume or (str(ROOT / cfg["resume_template"].format(seed=seed))
                              if cfg["resume_template"] else None)
    model = (PPO.load(resume, env=env, device="cpu", tensorboard_log=str(ROOT / "logs"), **ppo)
             if resume else PPO(cfg["policy"], env, seed=seed, device="cpu", verbose=0,
                                     tensorboard_log=str(ROOT / "logs"), **ppo))
    if resume:
        model.set_random_seed(seed)
    initial_steps = model.num_timesteps
    callbacks = CallbackList([MetricsCallback(), CheckpointCallback(
        save_freq=max(1, 25000 // args.n_envs), save_path=str(ROOT / "models" / f"{name}_checkpoints"))])
    cpu_start = time.process_time()
    start = time.perf_counter()
    model.learn(total_timesteps=steps, tb_log_name=name, callback=callbacks,
                reset_num_timesteps=not bool(resume))
    wall = time.perf_counter() - start
    cpu = time.process_time() - cpu_start
    trained_steps = model.num_timesteps - initial_steps
    model.save(model_path)
    summary = {"task": cfg["task"], "seed": seed, "steps_requested": steps,
               "steps_actual": trained_steps, "steps_total": model.num_timesteps,
               "wall_seconds": wall, "steps_per_second": trained_steps / wall,
               "cpu_seconds": cpu, "cpu_percent_one_core": 100 * cpu / wall, "n_envs": args.n_envs,
               "config": str(Path(args.config).resolve()), "model": str(model_path.with_suffix(".zip")),
               "resume": resume}
    (ROOT / "results" / f"{name}_train.json").write_text(json.dumps(summary, indent=2))
    (ROOT / "results" / f"{name}_resolved_config.json").write_text(json.dumps(cfg, indent=2))
    print(json.dumps(summary, indent=2))
    env.close()


if __name__ == "__main__":
    main()
