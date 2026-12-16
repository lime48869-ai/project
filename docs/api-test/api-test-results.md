# 接口测试集合与实测结果

- 测试集合文件：`agri-order.postman_collection.json`（共 17 项用例，兼容 Apifox 与 Postman v2.1 导入）
- 实测环境：本地 Docker Compose 统一前端 Nginx 入口（`http://localhost:8081/api` → `order-api:8080`）
- 覆盖范围：健康检查、4 角色登录、多条件分页查询、溯源脱敏预览、**8 状态主流程全链路（下单 → 支付 → 备货 → 抢单 → 签收）**、**异常分支（重复支付 409）**、**水平越权（学生查他人订单 403）**、**角色越权（学生访问统计 403）**、**管理员多维度聚合统计**。

```text
=== 实测时间: 2026-12-16 22:12:16 | 入口: http://localhost:8081 (Nginx /api 反代 -> order-api) ===
01. GET /api/health -> code=200, status=UP, service=order-server
02-05. POST /api/auth/login（学生/商户/骑手/管理员）-> 4 角色均返回 code=200 并签发 JWT（令牌已脱敏）
06. GET /api/products?pageNum=1&pageSize=3 -> code=200, total=12
07. GET /api/source/preview/GZ202609180001231 -> code=200, available=True, productName=修文贵长猕猴桃
08. POST /api/orders -> code=200, id=22, orderNo=SO202612162212178628, status=CREATED, totalAmount=12.80
09. POST /api/orders/22/pay -> code=200, message=支付成功
10. 异常分支-重复支付 POST /api/orders/22/pay -> code=409, message=当前状态（待备货）不允许该操作，目标状态：待备货
11. POST /api/orders/22/stock?deliveryMode=PLATFORM -> code=200, message=备货完成
12. GET /api/delivery/tasks?status=PENDING -> code=200, matchedTaskId=22, status=PENDING
13. POST /api/delivery/tasks/22/claim -> code=200, message=接单成功
14. POST /api/orders/22/sign -> code=200, message=已签收
15. 水平越权-学生查他人订单 GET /api/orders/2 -> code=403, message=无权查看该订单
16. 角色越权-学生访问看板 GET /api/stats/overview -> code=403, message=当前角色无权执行该操作，需要：ADMIN/MERCHANT
17. 管理员统计聚合 GET /api/stats/overview -> code=200, totalOrders=21, signedOrders=9, totalSales=1386.60
```

> 说明：测试完成后已将临时测试单据（`id=22`）从验证库回滚清理，基线演示库保持 20 笔标准演示订单。
