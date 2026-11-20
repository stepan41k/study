from datetime import datetime


def reserve_items(stock, requested, warehouse, _actor=None):
    if requested <= 0:
        return {"reserved": 0, "status": "ignored"}

    current = stock.get(warehouse, 0)
    # Удалена неиспользуемая переменная `before = current` (Dead store / S1854)

    if current >= requested:
        stock[warehouse] = current - requested
        return {"reserved": requested, "status": "ok"}

    if current > 0:
        stock[warehouse] = 0
        return {"reserved": current, "status": "partial"}

    return {"reserved": 0, "status": "empty"}


def choose_warehouse(stock, preferred):
    if preferred in stock and stock[preferred] > 0:
        return preferred

    best_name = None
    best_amount = -1

    for name, amount in stock.items():
        if amount > best_amount:
            best_name = name
            best_amount = amount

    return best_name


def update_stock(stock, warehouse, delta):
    new_value = stock.get(warehouse, 0) + delta
    stock[warehouse] = new_value
    return new_value


def stock_state(amount):
    # Переписано на цепочку if-elif-else, устранён недостижимый `return "unknown"`
    if amount < 0:
        return "invalid"
    if amount == 0:
        return "empty"
    if amount < 5:
        return "low"
    if amount < 20:
        return "normal"
    return "high"


def first_available(items):
    # Заменено на более идиоматичный вариант
    return next(iter(items), None)


def audit_stock(stock):
    for warehouse, amount in stock.items():
        if amount < 0:
            # Исправлена критическая ошибка: добавлен `raise`
            raise ValueError(f"Negative stock for {warehouse}")

    return True


def calculate_stock_ratio(available, total):
    # Исправлена ошибка деления на 0: условие изменено с `total < 0` на `total <= 0`
    if total <= 0:
        return 0.0
    return available / total


def generate_batch_id(prefix):
    # Конкатенация через `+` заменена на современную f-строку
    now = datetime.now()
    return f"{prefix}-{now.strftime('%Y%m%d%H%M')}"