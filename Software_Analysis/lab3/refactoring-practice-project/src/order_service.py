VIP_LIMIT = 10000
FREE_DELIVERY_THRESHOLD = 15000
BASE_DELIVERY = 300
EXPRESS_DELIVERY = 700
COUNTRY_SURCHARGES = {"NL": 250, "DE": 220, "FR": 230}

def calculate_items_total(items):
    total = 0
    for item in items:
        line_total = item["price"] * item["quantity"]
        total += line_total
    return total


def calculate_discount(total, customer_type):
    if customer_type == "vip":
        return 0.20 if total > VIP_LIMIT else 0.10
    if customer_type == "premium":
        return 0.05
    return 0


def calculate_delivery(total, express):
    delivery_fee = EXPRESS_DELIVERY if express else BASE_DELIVERY
    if total >= FREE_DELIVERY_THRESHOLD:
        delivery_fee = 0
    return delivery_fee


def calculate_country_surcharge(country):
    return COUNTRY_SURCHARGES.get(country, 0)

def _error(message: str) -> dict:
    return {'ok': False, 'total': 0, 'message': message}

def process_order(order, customer, express=False):
    if order is None:
        return _error("Order is required")
    if customer is None:
        return _error("Customer is required")
    if not order.get("items"):
        return _error("Order has no items")

    items_total = calculate_items_total(order["items"])
    discount = calculate_discount(items_total, customer["type"])
    total = items_total - items_total * discount
    total += calculate_delivery(total, express)
    total += calculate_country_surcharge(customer.get("country"))

    rounded_total = round(total, 2)
    message = "Order for " + customer["name"] + ": " + str(rounded_total)
    print(message)
    return {"ok": True, "total": rounded_total, "message": message}