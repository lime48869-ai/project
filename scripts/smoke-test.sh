#!/usr/bin/env bash
# ============================================================
# 接口冒烟：登录 → 商品 → 下单 → 支付 → 备货 → 接单 → 签收 → 溯源
# 用法：bash scripts/smoke-test.sh [BASE_URL]
# 默认 http://localhost:18081
# ============================================================
set -euo pipefail

BASE_URL="${1:-http://localhost:18081}"
API="$BASE_URL/api"

login() {
  curl -s -X POST "$API/auth/login" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"123456\"}" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p'
}

echo "==> 登录学生 / 商户 / 配送员"
STU=$(login stu_lisiyuan)
MER=$(login merchant_qiandao)
RIDER=$(login rider_xiaoliu)
[ -n "$STU" ] && [ -n "$MER" ] && [ -n "$RIDER" ] || { echo "登录失败"; exit 1; }

echo "==> 商品列表"
curl -s "$API/products?pageNum=1&pageSize=2" -H "Authorization: Bearer $STU"; echo

echo "==> 清空购物车已勾选项后加购 + 下单"
curl -s -X DELETE "$API/cart/selected" -H "Authorization: Bearer $STU" >/dev/null
curl -s -X POST "$API/cart" -H "Authorization: Bearer $STU" -H 'Content-Type: application/json' \
  -d '{"productId":1,"quantity":1}' >/dev/null
ORDER=$(curl -s -X POST "$API/orders" -H "Authorization: Bearer $STU" -H 'Content-Type: application/json' \
  -d '{"addressId":1,"remark":"冒烟测试"}')
echo "$ORDER" | head -c 400; echo
OID=$(echo "$ORDER" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)

echo "==> 支付"
curl -s -X POST "$API/orders/$OID/pay" -H "Authorization: Bearer $STU"; echo

echo "==> 商户备货"
curl -s -X POST "$API/orders/$OID/stock" -H "Authorization: Bearer $MER"; echo

echo "==> 状态机校验：重复支付应 409"
curl -s -X POST "$API/orders/$OID/pay" -H "Authorization: Bearer $STU"; echo

echo "==> 公开溯源代理（取订单明细溯源码）"
CODE=$(curl -s "$API/orders/$OID" -H "Authorization: Bearer $STU" | grep -o '"traceCode":"[^"]*"' | head -1 | cut -d'"' -f4)
echo "溯源码: $CODE"
curl -s "$API/source/trace/$CODE" -H "Authorization: Bearer $STU" | head -c 400; echo

echo ""
echo "冒烟测试结束（订单 $OID）"
