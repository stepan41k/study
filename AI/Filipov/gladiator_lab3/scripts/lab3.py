"""Train or score one of the three student scenarios."""
import argparse
import os
from pathlib import Path
import re
import subprocess
import sys

import yaml

from common import ROOT, load_config


CONFIGS = ROOT / "configs/lab3"
SCENARIOS = ("duel", "pairs", "waves")
BONUS = "versus"
SPLITS = {"development": 15000, "assessment": 16000}
EPISODES = 100
PAIR_TRANSFER_STEPS = 125_000


def training_config(scenario, settings_path, *, transfer=False):
    config = load_config(CONFIGS / f"{scenario}.yaml")
    if transfer:
        if scenario not in ("pairs", BONUS):
            raise ValueError("Transfer from duel is available only for pairs and versus")
        if scenario == "pairs":
            config["train_steps"] = PAIR_TRANSFER_STEPS
    with open(settings_path, encoding="utf-8") as handle:
        settings = yaml.safe_load(handle)
    if not isinstance(settings, dict) or settings.keys() != {"reward", "ppo"}:
        raise ValueError("Settings must contain only reward and ppo mappings")
    for group, values in settings.items():
        if not isinstance(values, dict) or values.keys() != config[group].keys():
            raise ValueError(f"Keep the keys in {group} from configs/lab3/settings.yaml")
        for key, value in values.items():
            if type(value) not in (float, int) or not float("-inf") < value < float("inf"):
                raise ValueError(f"{group}.{key} must be a finite number")
        config[group].update(values)
    ppo = config["ppo"]
    if not 0 < ppo["gamma"] <= 1 or ppo["ent_coef"] < 0 or ppo["learning_rate"] <= 0:
        raise ValueError("Require 0 < gamma <= 1, ent_coef >= 0 and learning_rate > 0")
    if any(type(ppo[key]) is not int or ppo[key] < 1 for key in ("n_steps", "batch_size", "n_epochs")):
        raise ValueError("n_steps, batch_size and n_epochs must be positive integers")
    if ppo["batch_size"] < 2 or ppo["n_steps"] % ppo["batch_size"]:
        raise ValueError("batch_size must be at least 2 and divide n_steps")
    budget = config["train_steps"]
    if (-budget) % ppo["n_steps"] > 2048:
        raise ValueError("The final rollout must not exceed the budget by more than 2048 steps")
    return config


def run(script, *args):
    env = dict(os.environ, OMP_NUM_THREADS="1", MKL_NUM_THREADS="1", OPENBLAS_NUM_THREADS="1")
    return subprocess.call(
        [sys.executable, str(ROOT / "scripts" / script), *map(str, args)], env=env
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=("train", "score"))
    parser.add_argument("scenario", choices=(*SCENARIOS, BONUS))
    parser.add_argument("--name", required=True)
    parser.add_argument("--settings", type=Path, default=CONFIGS / "settings.yaml")
    parser.add_argument("--seed", type=int, choices=range(123, 126), default=123)
    parser.add_argument("--model", type=Path)
    parser.add_argument("--from-duel", type=Path, help="Start pairs or versus from your own trained duel policy")
    parser.add_argument("--policy", choices=("random", "stay", "circle"), default="random")
    parser.add_argument("--split", choices=SPLITS, default="development")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-zA-Z0-9_-]+", args.name):
        parser.error("--name must contain only letters, digits, hyphens or underscores")
    if args.command == "score":
        if args.from_duel is not None:
            parser.error("--from-duel is a training option")
        output = ROOT / "results" / f"{args.name}_{args.split}_eval.json"
        if output.exists():
            parser.error(f"Evaluation already exists: {output.name}")
        model = ["--model", args.model] if args.model is not None else ["--policy", args.policy]
        return run("evaluate.py", "--config", CONFIGS / f"{args.scenario}.yaml",
                   "--seed-start", SPLITS[args.split], "--episodes", EPISODES,
                   "--reward-settings", CONFIGS / "settings.yaml",
                   "--name", f"{args.name}_{args.split}", *model)

    try:
        config = training_config(args.scenario, args.settings, transfer=args.from_duel is not None)
    except (ValueError, OSError, yaml.YAMLError) as exc:
        parser.error(str(exc))
    if args.from_duel is not None and not args.from_duel.is_file():
        parser.error("--from-duel must point to a saved PPO model")
    results = ROOT / "results"
    results.mkdir(exist_ok=True)
    config_path = results / f"{args.name}_input.yaml"
    try:
        with config_path.open("x", encoding="utf-8") as handle:
            yaml.safe_dump(config, handle, sort_keys=False)
    except FileExistsError:
        parser.error(f"Run already exists: {args.name}")
    resume = ["--resume", args.from_duel.resolve()] if args.from_duel is not None else []
    return run("train.py", "--config", config_path, "--seed", args.seed, "--name", args.name, *resume)


if __name__ == "__main__":
    sys.exit(main())
