#!/usr/bin/env bash
# ============================================================
# 初始化数据库（本机 MySQL 8）
# 用法：bash scripts/init-db.sh [用户名] [主机] [端口]
# 注意：schema.sql 必须早于 seed.sql 执行（字母序天然满足）
# ============================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DB_USER="${1:-root}"
DB_HOST="${2:-127.0.0.1}"
DB_PORT="${3:-3306}"

echo "==> 即将重建数据库 agri_order（会清空已有数据），按 Ctrl+C 取消"
sleep 2

mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p < "$ROOT_DIR/database/schema.sql"
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p < "$ROOT_DIR/database/seed.sql"

echo "==> 初始化完成，演示账号密码均为 123456"
mysql -h "$DB_HOST" -P "$DB_PORT" -u "$DB_USER" -p -e \
  "SELECT id, username, role FROM agri_order.sys_user; SELECT status, COUNT(*) FROM agri_order.sale_order GROUP BY status;"
