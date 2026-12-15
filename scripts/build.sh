#!/usr/bin/env bash
# ============================================================
# 本地构建：后端 jar + 前端 dist
# 用法：bash scripts/build.sh
# ============================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "==> [1/2] 构建后端 order-server"
if command -v mvn >/dev/null 2>&1; then
  (cd order-server && mvn -B clean package -DskipTests)
else
  echo "未找到 mvn，可使用 Docker 构建："
  echo "  docker build -f deploy/docker/Dockerfile.api -t agriorder/api:v1 ."
  exit 1
fi

echo "==> [2/2] 构建前端 order-web"
(cd order-web && npm install --no-audit --no-fund && npm run build)

echo ""
echo "构建完成："
echo "  后端 jar : order-server/target/app.jar"
echo "  前端静态 : order-web/dist/"
