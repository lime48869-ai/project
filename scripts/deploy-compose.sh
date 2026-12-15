#!/usr/bin/env bash
# ============================================================
# Docker Compose 一键部署（web + api + mysql）
# 用法：bash scripts/deploy-compose.sh
# ============================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR/deploy/docker"

if [ ! -f .env ]; then
  echo "==> 未找到 .env，从 .env.example 复制"
  cp .env.example .env
fi

# shellcheck disable=SC1091
set -a; . ./.env; set +a

echo "==> 构建并启动三服务"
docker compose up -d --build

echo ""
echo "==> 等待 api 健康检查通过"
for i in $(seq 1 40); do
  status=$(docker inspect --format='{{.State.Health.Status}}' order-api 2>/dev/null || echo "starting")
  echo "  api 状态: $status"
  if [ "$status" = "healthy" ]; then break; fi
  sleep 5
done

echo ""
docker compose ps
echo ""
echo "前端入口 : http://localhost:${WEB_PORT:-8081}"
echo "接口文档 : http://localhost:${WEB_PORT:-8081}/doc.html"
echo "后端直连 : http://localhost:${APP_PORT:-18081}/api"
echo ""
echo "提示：溯源对接地址由 .env 的 TRACE_BASE_URL 控制，默认指向宿主机溯源平台 18080。"
