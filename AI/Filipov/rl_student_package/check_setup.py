"""Проверка зависимостей и CPU без обучения и скачивания данных."""
import importlib
import importlib.metadata
import sys


def main():
    print(f"Python: {sys.version.split()[0]} ({sys.executable})")
    if sys.version_info[:2] != (3, 12):
        print("WARNING: проверенное окружение использует Python 3.12; см. SETUP.md.")
    modules = {
        "numpy": "numpy", "matplotlib": "matplotlib", "gymnasium": "gymnasium",
        "stable-baselines3": "stable_baselines3", "torch": "torch",
        "jupyterlab": "jupyterlab", "ipykernel": "ipykernel",
    }
    failures = []
    for package, module in modules.items():
        try:
            importlib.import_module(module)
            print(f"OK {package}: {importlib.metadata.version(package)}")
        except Exception as error:
            failures.append(package)
            print(f"FAIL {package}: {error}")
    if failures:
        print("Установите зависимости по SETUP.md и повторите проверку.")
        return 1

    import gymnasium as gym
    import numpy as np
    import torch
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    env = gym.make("Pendulum-v1")
    try:
        obs, _ = env.reset(seed=42)
        assert env.observation_space.contains(obs)
        env.action_space.seed(42)
        obs, reward, terminated, truncated, _ = env.step(env.action_space.sample())
        assert env.observation_space.contains(obs) and np.isfinite(reward)
        assert isinstance(terminated, bool) and isinstance(truncated, bool)
        assert torch.isfinite(torch.ones(3, device="cpu").sum()).item()
        figure, axis = plt.subplots()
        axis.plot([0, 1], [0, 1])
        figure.canvas.draw()
        plt.close(figure)
    finally:
        env.close()
    print("PASS: Pendulum reset/step, NumPy, PyTorch CPU, matplotlib.")
    print("GPU для этих лабораторных не требуется. Далее запустите JupyterLab.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
