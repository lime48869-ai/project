# 业务流程记录（business-flow-record）

> 业务主题：贵州山地特色农产品全链路溯源与校园直配联动体系（黔源溯 × 黔鲜校园）

## 主流程（5 个状态）

| 步骤 | 状态 | 操作 | 操作人 | 事务内写入 |
| --- | --- | --- | --- | --- |
| 1 | CREATED | 下单，条件扣减库存 | STUDENT | sale_order、sale_order_item、product.stock |
| 2 | PAID | 模拟支付 | STUDENT | 订单状态、order_status_log |
| 3 | STOCKED | 备货确认 | MERCHANT | 订单状态、状态日志 |
| 4 | DELIVERING | 配送员接单 | RIDER | 订单状态、delivery_task、状态日志 |
| 5 | SIGNED | 签收 | RIDER/STUDENT | 订单状态、任务完成、状态日志 |

## 配送方式分支（备货时确定）

| 方式 | 流转 | 事务内写入 | 是否进入骑手端 |
| --- | --- | --- | --- |
| PLATFORM 平台配送（默认） | STOCKED →（骑手 claim）DELIVERING → SIGNED | 订单状态、`delivery_task(PENDING)`、状态日志 | 是 |
| MERCHANT 商家自配送 | STOCKED →（商户 deliver）DELIVERING →（商户 sign）SIGNED | 订单状态、`delivery_mode`、状态日志，**不建任务** | 否 |

## 异常分支

| 场景 | 触发条件 | 流转 | 处理 |
| --- | --- | --- | --- |
| 学生取消 | CREATED 未支付 | CREATED → CANCELLED | 回补库存 |
| 缺货取消 | PAID 后商户无货 | PAID → CANCELLED | 回补库存 + 模拟退款 |
| 自配送撤单 | STOCKED 且商家自配送、未发车 | STOCKED → CANCELLED | 回补库存 + 模拟退款（平台配送订单不允许撤单） |
| 拒收 | 送达时商品异常 | DELIVERING → REJECTED → REFUNDED | 回补库存 + 退款 |

## 个人信息可见范围（隐私保护）

| 视角 | 姓名 | 手机号 | 地址 | 状态日志操作人 |
| --- | --- | --- | --- | --- |
| 学生本人 | 完整 | 完整 | 完整 | 角色称谓 |
| 管理员 | 完整 | 完整 | 完整 | 真实姓名 |
| 骑手（已接单） | 完整 | 完整 | 完整 | 角色称谓 |
| 骑手（任务池） | 张* | 138****8934 | 贵州大学东区**** | — |
| 商户（平台配送） | 张* | 138****8934 | 不返回 | 角色称谓 |
| 商户（自配送进行中） | 完整 | 完整 | 完整 | 角色称谓 |
| 商户（订单已取消/退款） | 张* | 138****8934 | 不返回 | 角色称谓 |

## 非法流转校验记录（已实测，2026-11-02）

| 校验项 | 请求 | 实际返回 |
| --- | --- | --- |
| CREATED 直接跳 DELIVERING | 未支付时调用 `/orders/{id}/stock` | `409 当前状态（待支付）不允许该操作` |
| 重复支付 | 已支付订单再次 `/pay` | `409 当前状态（待备货）不允许该操作` |
| 终态冻结 | 已签收订单 `/cancel` | `409 当前状态（已签收）不允许取消` |
| 已召回/已退款订单 | `/sign`、`/reject` | `409` 状态不允许 |
| 越权：他商户备货 | 商户 B 调用商户 A 订单 `/stock` | `403 只能备货本商户的订单` |
| 越权：学生看他人订单 | 学生 B 查学生 A 订单详情 | `403 无权查看该订单` |
| 越权：学生访问商户接口 | 学生调用 `/product-batches` | `403 当前角色无权执行该操作，需要：MERCHANT/ADMIN` |
| 库存不足 | 下单数量 > 批次余量 | `409 商品「X」可用批次余量不足`，事务回滚不产生订单 |
| 重复评价 | 同订单同商品二次评价 | `409 该商品已评价` |
| 重复入库 | 同一溯源码再次入库 | `409 该溯源码已入库，请勿重复登记` |
| 溯源码不存在 | 入库 17 位但库里没有的码 | `400 溯源码不存在，请核对后重试` |

> 证据：`scripts/smoke-test.sh` 可复现主流程；接口回归脚本覆盖上述 39 项断言（详见 README「验证与测试」）。

## 统计指标口径与当前实测结果（2026-12-15 采集自本地容器）

- **订单完成率**：`SIGNED` 订单数 / 全部订单数 = `8 / 20 = 40.0%`
- **缺货次数**：`outOfStockCount = 1`
- **订单总额**：`totalSales = 1373.80` 元
- **平均履约时长**：`avgFulfillMinutes = 360` 分钟

```text
=== 1. Health Check & Frontend ===
GET http://localhost:18081/api/health -> {"code":200,"message":"success","data":{"status":"UP","service":"order-server","time":"2026-12-15T20:22:03.565695170"}}
GET http://localhost:8081/ -> HTTP 200
GET http://localhost:8081/orders (SPA history fallback) -> HTTP 200

=== 2. POST /api/auth/login ===
stu_lisiyuan -> code=200, role=STUDENT
admin -> code=200, role=ADMIN

=== 3. GET /api/products?pageNum=1&pageSize=3 (via Nginx :8081/api) ===
code=200, total=12, first=修文猕猴桃礼盒

=== 4. GET /api/orders?pageNum=1&pageSize=3 (student) ===
code=200, total=4, firstOrder=SO20261102105200016 (待支付)

=== 5. GET /api/stats/overview (admin) ===
{"code":200,"message":"success","data":{"totalOrders":20,"todayOrders":0,"signedOrders":8,"cancelledOrders":2,"outOfStockCount":1,"deliveringOrders":2,"pendingStockOrders":3,"totalSales":1373.80,"todaySales":0,"completionRate":40.0,"avgFulfillMinutes":360,"statusStats":[{"code":"CREATED","name":"待支付","count":2,"amount":14.90},{"code":"PAID","name":"待备货","count":3,"amount":228.80},{"code":"STOCKED","name":"待配送","count":2,"amount":34.90},{"code":"DELIVERING","name":"配送中","count":2,"amount":279.80},{"code":"SIGNED","name":"已签收","count":8,"amount":830.30},{"code":"CANCELLED","name":"已取消","count":2,"amount":44.80},{"code":"REJECTED","name":"已拒收","count":0,"amount":0},{"code":"REFUNDED","name":"已退款","count":1,"amount":176.00}],"salesTop":[{"code":"4","name":"修文番茄","count":9,"amount":40.50},{"code":"1","name":"修文贵长猕猴桃","count":4,"amount":51.20},{"code":"2","name":"盘州刺梨鲜果","count":3,"amount":29.70},{"code":"6","name":"威宁黄心土豆","count":3,"amount":8.40},{"code":"3","name":"麻江蓝莓","count":3,"amount":75.00}],"trend":[{"code":"12-09","name":"12-09","count":3,"amount":311.00},{"code":"12-10","name":"12-10","count":5,"amount":235.60},{"code":"12-11","name":"12-11","count":0,"amount":0},{"code":"12-12","name":"12-12","count":0,"amount":0},{"code":"12-13","name":"12-13","count":0,"amount":0},{"code":"12-14","name":"12-14","count":0,"amount":0},{"code":"12-15","name":"12-15","count":0,"amount":0}]}}

=== 6. Role Authorization Check (student calls /api/stats/overview) ===
{"code":403,"message":"当前角色无权执行该操作，需要：ADMIN/MERCHANT"}

=== 7. Cross-system Trace Preview Check ===
code=200, available=true, traceCodeMasked=GZ2026*******1231, productName=修文贵长猕猴桃
```
