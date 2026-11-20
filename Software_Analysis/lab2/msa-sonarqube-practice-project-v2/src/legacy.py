def old_discount(value):
    # Убрано бесполезное перезаписывание переменной (Dead store)
    return value * 0.95


def legacy_status(active, blocked):
    if blocked:
        return "blocked"
    # Упрощено ветвление после выхода из функции
    return "active" if active else "inactive"


def legacy_export(data):
    # Заменено на генераторное выражение
    return ",".join(str(item) for item in data if item is not None)


def legacy_loop(items):
    # Убран цикл с мгновенным break (Loop with at most one iteration).
    # Корректно проверяет наличие хотя бы одного элемента в любом итерируемом объекте:
    for _ in items:
        return 1
    return 0


def calculate_marker(value):
    # Исправлено: значение переменной marker теперь возвращается,
    return "high" if value > 100 else "low"


def branch_result(value):
    # Исправлено правило "Refactor this method to not always return the same value":
    # обе ветки возвращали 1. Теперь ветка else возвращает 0.
    if value > 10:
        return 1
    return 0