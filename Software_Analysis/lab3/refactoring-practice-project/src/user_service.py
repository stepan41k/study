from .notification_service import NotificationService


class UserService:
    def __init__(self, notifier=None):
        self.users = []
        self.notifier = notifier or NotificationService()

    def register_user(self, name, email, role, active=True):
        if name is None or name.strip() == "":
            raise ValueError("Name is required")
        if email is None or "@" not in email:
            raise ValueError("Email is invalid")
        if role not in ("user", "admin", "manager"):
            raise ValueError("Role is invalid")

        user = {
            "name": name.strip(),
            "email": email.strip().lower(),
            "role": role,
            "active": active,
        }
        self.users.append(user)

        subject = "Welcome, " + user["name"]
        body = "Account " + user["email"] + " was created with role " + user["role"]
        self.notifier.send(user["email"], subject, body)
        return user

    def deactivate_user(self, email):
        for user in self.users:
            if user["email"] == email.lower():
                user["active"] = False
                self.notifier.send(
                    user["email"],
                    "Account deactivated",
                    "Account " + user["email"] + " was deactivated",
                )
                return True
        return False

    def get_active_admin_emails(self):
        return [
            user["email"]
            for user in self.users
            if user["active"] and user["role"] == "admin"
        ]