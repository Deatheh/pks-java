# Testing accounts

Seeded by Flyway migrations (`V1__.sql` seeds the admin, `V3__.sql` re-asserts it and adds moder/user). All accounts are `enabled = true`.

Login endpoint: `POST /api/v1/auth/login` with `{"email", "password"}`.

| Email               | Password    | Role   | First name | Last name |
|---------------------|-------------|--------|------------|-----------|
| admin@example.com   | `admin123`  | ADMIN  | Admin      | User      |
| moder@example.com   | `Moder123`  | MODER  | Moderator  | User      |
| user@example.com    | `User1234`  | USER   | Basic      | User      |

Notes:
- Passwords are BCrypt-hashed in the migrations; the plaintexts above were recovered from the hashes.
- `V3__.sql` is `ON CONFLICT (email) DO NOTHING`, so re-running migrations keeps these accounts.
