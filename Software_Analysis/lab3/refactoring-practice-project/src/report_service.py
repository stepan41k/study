def build_report(person):
    lines = [
        "--------------------",
        "REPORT",
        "--------------------",
        "Name: " + str(person.get("name", "")),
        "Email: " + str(person.get("email", "")),
        "Role: " + str(person.get("role", "")),
        "Active: " + str(person.get("active", False)),
        "--------------------",
        "END",
        "--------------------",
    ]
    return "\n".join(lines)


def build_user_report(user):
    return build_report(user)


def build_admin_report(admin):
    return build_report(admin)
