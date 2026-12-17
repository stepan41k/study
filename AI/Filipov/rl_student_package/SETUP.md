# Установка и запуск

## Проверенное окружение

Локальный целевой вариант — Python 3.12, CPU и JupyterLab. Версии учебных библиотек зафиксированы в `requirements.txt`. GPU, игровой движок и графическое окно для этих работ не нужны: результаты показываются графиками внутри notebooks.

Первичная установка требует интернета и места для Python, PyTorch и Jupyter. Команды выполняйте из распакованного каталога комплекта. Не загружайте ZIP целиком в Colab: загрузите нужный `.ipynb`.

## Windows: PowerShell

Установите Python 3.12, затем выполните:

```powershell
py -3.12 -m venv .venv
.\.venv\Scripts\python.exe -m pip install --upgrade pip
.\.venv\Scripts\python.exe -m pip install torch==2.2.2 --index-url https://download.pytorch.org/whl/cpu
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m pip check
.\.venv\Scripts\python.exe check_setup.py
.\.venv\Scripts\python.exe -m ipykernel install --user --name rl-course --display-name "RL course (CPU)"
.\.venv\Scripts\python.exe -m jupyterlab
```

Активация окружения не требуется: все команды используют его Python напрямую.

## Ubuntu / WSL2

Нужны Python 3.12 и модуль `venv`. В Ubuntu 24.04 при отсутствии последнего установите его через `sudo apt install python3.12-venv`.

```bash
python3.12 -m venv .venv
.venv/bin/python -m pip install --upgrade pip
.venv/bin/python -m pip install torch==2.2.2 --index-url https://download.pytorch.org/whl/cpu
.venv/bin/python -m pip install -r requirements.txt
.venv/bin/python -m pip check
.venv/bin/python check_setup.py
.venv/bin/python -m ipykernel install --user --name rl-course --display-name "RL course (CPU)"
.venv/bin/python -m jupyterlab
```

Первая установка PyTorch отдельной командой выбирает сборку для CPU. После неё установка `requirements.txt` использует уже установленный PyTorch.

## Работа в JupyterLab

1. Откройте адрес, который Jupyter выведет в терминале.
2. Откройте `01_intelligent_agents.ipynb`, затем `02_reinforcement_learning.ipynb`.
3. Выберите ядро **RL course (CPU)**.
4. Выполняйте ячейки сверху вниз (`Shift+Enter`). Для проверки воспроизводимости используйте перезапуск ядра и выполнение всех ячеек.
5. Сохраняйте notebook после выполнения, чтобы в нём остались графики и результаты.

## Частые проблемы

| Симптом | Действие |
|---|---|
| `NameError` при запуске ячейки | Перезапустите ядро и выполните предыдущие ячейки по порядку |
| Пакет установлен, но импорт не работает | Проверьте выбранное ядро; в ячейке `import sys; print(sys.executable)` должен показывать Python вашего окружения |
| `pip check` сообщает конфликт | Создайте новое окружение по инструкции, не устанавливайте зависимости поверх случайного рабочего окружения |
| Установка не может скачать библиотеку | Проверьте интернет и доступ к PyPI / серверу CPU-сборок PyTorch |
| Colab просит перезапустить среду после установки | Перезапустите среду и снова выполните ячейки сверху вниз |
| SAC считает медленно | Оставьте `device="cpu"`; сначала выполните исходный пример, затем запускайте эксперименты последовательно |
| Награда в Pendulum отрицательная | Это штатное устройство среды; сравнивайте значения и физическое поведение |
| Параметры Q-learning дают одинаковый итог | Сравните скорость обучения и разброс по seed; одинаковый результат допустим и требует объяснения |

Инструкции для Windows и Colab включены для запуска студентами; фактическая проверка сборки выполнена на Linux/WSL. Состояние текущей сборки описывается преподавателю отдельно.
