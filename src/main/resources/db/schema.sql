PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
  user_id       INTEGER PRIMARY KEY AUTOINCREMENT,
  name          TEXT NOT NULL,
  email         TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  role          TEXT NOT NULL DEFAULT 'user' CHECK(role IN ('user','admin')),
  status        TEXT NOT NULL DEFAULT 'active' CHECK(status IN ('active','inactive')),
  last_login    TEXT NULL,
  created_at    TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS categories (
  category_id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id     INTEGER NULL,
  name        TEXT NOT NULL,
  type        TEXT NOT NULL DEFAULT 'expense' CHECK(type IN ('expense','income')),
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS transactions (
  txn_id         INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id        INTEGER NOT NULL,
  category_id    INTEGER NULL,
  type           TEXT NOT NULL CHECK(type IN ('expense','income')),
  amount         NUMERIC NOT NULL,
  txn_date       TEXT NOT NULL,
  note           TEXT NULL,
  payment_method TEXT NOT NULL DEFAULT 'Cash',
  is_recurring   INTEGER NOT NULL DEFAULT 0,
  parent_id      INTEGER NULL,
  created_at     TEXT NOT NULL DEFAULT (datetime('now')),
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
  FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_user_date ON transactions(user_id, txn_date);

CREATE TABLE IF NOT EXISTS budgets (
  budget_id    INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id      INTEGER NOT NULL,
  category_id  INTEGER NOT NULL,
  month        TEXT NOT NULL,
  limit_amount NUMERIC NOT NULL,
  UNIQUE(user_id, category_id, month),
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE,
  FOREIGN KEY (category_id) REFERENCES categories(category_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS goals (
  goal_id       INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id       INTEGER NOT NULL,
  title         TEXT NOT NULL,
  target_amount NUMERIC NOT NULL,
  saved_amount  NUMERIC NOT NULL DEFAULT 0,
  target_date   TEXT NULL,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);
