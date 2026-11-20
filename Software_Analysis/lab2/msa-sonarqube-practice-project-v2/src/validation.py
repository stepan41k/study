import re


EMAIL_PATTERN = re.compile(r"^[^@\s]+@[^@\s\.]+(?:\.[^@\s\.]+)+$")


def validate_email(value):
    if value is None:
        return False
    return EMAIL_PATTERN.match(value) is not None


def validate_phone(value):
    if value is None:
        return False

    cleaned = value.replace(" ", "").replace("-", "")
    if cleaned.startswith("+"):
        cleaned = cleaned[1:]

    if not cleaned.isdigit():
        return False

    return 10 <= len(cleaned) <= 15


def validate_order_payload(payload, strict=False):
    if payload is None:
        return ["payload is required"]

    errors = []

    price = payload.get("price")
    if price is None:
        errors.append("price is required")
    elif price <= 0:
        errors.append("price should be positive")

    quantity = payload.get("quantity")
    if quantity is None:
        errors.append("quantity is required")
    elif quantity <= 0:
        errors.append("quantity should be positive")

    if payload.get("customer_type") not in ("regular", "premium", "vip", "partner"):
        errors.append("unsupported customer type")

    country = payload.get("country")
    if country is None:
        errors.append("country is required")
    elif len(country) != 2:
        errors.append("country should contain two letters")

    if strict:
        email = payload.get("email")
        if email is None:
            errors.append("email is required")
        elif not validate_email(email):
            errors.append("email is invalid")

        phone = payload.get("phone")
        if phone is not None and not validate_phone(phone):
            errors.append("phone is invalid")

        age = payload.get("age")
        if age is not None and age < 18:
            if payload.get("parent_approved"):
                # Устранена пустая ветка `if ... pass else`
                if country != "NL":
                    errors.append("parent approval is not supported")
            else:
                errors.append("minor customer is not allowed")

    return errors


def compare_codes(left, right):
    # Устранён Unreachable code и избыточные проверки:
    return left == right


def validate_mode(mode):
    # Исправлена грубая ошибка использования оператора `is` с литералом
    return mode in ("strict", "normal")


def ignored_argument(value, _context=None):
    # Неиспользуемый аргумент помечен подчёркиванием (_context)
    return value is not None