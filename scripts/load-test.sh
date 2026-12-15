#!/usr/bin/env bash
# ============================================================
# 并发压测（用于 K8s HPA 弹性演示）
# 用法：bash scripts/load-test.sh [并发数] [每并发请求数] [BASE_URL]
# 示例：bash scripts/load-test.sh 30 20 http://localhost:18081
# ============================================================
set -euo pipefail

CONCURRENCY="${1:-20}"
PER_WORKER="${2:-10}"
BASE_URL="${3:-http://localhost:18081}"
API="$BASE_URL/api"

TOKEN=$(curl -s -X POST "$API/auth/login" -H 'Content-Type: application/json' \
  -d '{"username":"stu_lisiyuan","password":"123456"}' | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')
[ -n "$TOKEN" ] || { echo "登录失败"; exit 1; }

echo "==> 压测目标 $API/products  （并发 $CONCURRENCY × $PER_WORKER 次）"

worker() {
  for _ in $(seq 1 "$PER_WORKER"); do
    curl -s -o /dev/null -w "%{http_code}\n" "$API/products?pageNum=1&pageSize=10" \
      -H "Authorization: Bearer $TOKEN"
  done
}

start=$(date +%s)
for _ in $(seq 1 "$CONCURRENCY"); do
  worker &
done
wait
end=$(date +%s)

echo ""
echo "总耗时: $((end - start))s"
echo "提示：压测期间另开终端执行 kubectl -n agri-order get hpa -w 观察副本扩容"
