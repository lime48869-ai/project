# 接口测试集合与实测结果

- 测试集合文件：`agri-order.postman_collection.json`（兼容 Apifox 与 Postman v2.1 导入）
- 实测环境：本地 Docker Compose（`http://localhost:18081` 与 Nginx 入口 `http://localhost:8081/api`）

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
