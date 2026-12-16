# 部署与运维实操记录（operation-record）

> 组号：第 3 组（G03）｜ 记录时间：2026-12-15

## 1. 镜像与 Compose 容器实测记录（本机已执行）

```text
=== Docker & Compose Version ===
Docker version 29.10.1, build c48360f
Docker Compose version v5.8.1

=== Project Images ===
REPOSITORY                                                     TAG                  IMAGE ID       CREATED        SIZE
agritrace/web                                                  1.0.0                0172bbc66d2b   5 days ago     93.9MB
agritrace/server                                               1.0.0                f53915636ca5   5 days ago     366MB
agriorder/api                                                  v1                   715e8463a151   5 days ago     342MB
agriorder/web                                                  v1                   d08c3835acc9   5 days ago     93.9MB
redis                                                          7-alpine             8da19c7399dc   7 weeks ago    57.8MB
mysql                                                          8.0                  7dcddc01f13b   7 months ago   1.1GB
mysql                                                          8.0.46               7dcddc01f13b   7 months ago   1.1GB
goharbor/redis-photon                                          v2.11.0              a7fad8c1072a   2 years ago    232MB

=== Image Inspect Summary ===
Image=[agritrace/server:1.0.0] User=app ExposedPorts=map[8080/tcp:{}] Size=366109756 WorkDir=/app
Image=[agritrace/web:1.0.0] User= ExposedPorts=map[80/tcp:{}] Size=93848705 WorkDir=
Image=[agriorder/api:v1] User=app ExposedPorts=map[8080/tcp:{}] Size=342384630 WorkDir=/app
Image=[agriorder/web:v1] User= ExposedPorts=map[80/tcp:{}] Size=93854711 WorkDir=

=== Running Project Containers ===

NAMES               IMAGE                                 STATUS                          PORTS
agri-nginx          agritrace/web:1.0.0                   Up 21 minutes (healthy)         0.0.0.0:80->80/tcp, [::]:80->
80/tcp
agri-app            agritrace/server:1.0.0                Up 21 minutes (healthy)         0.0.0.0:18080->8080/tcp
agri-redis          redis:7-alpine                        Up 21 minutes (healthy)         127.0.0.1:6379->6379/tcp
agri-mysql          mysql:8.0                             Up 21 minutes (healthy)         127.0.0.1:3307->3306/tcp
order-web           agriorder/web:v1                      Up 21 minutes (healthy)         0.0.0.0:8081->80/tcp, [::]:80
81->80/tcp
order-api           agriorder/api:v1                      Up 21 minutes (healthy)         127.0.0.1:18081->8080/tcp
order-mysql         mysql:8.0                             Up 21 minutes (healthy)         127.0.0.1:3308->3306/tcp

=== Docker Networks ===
NETWORK ID     NAME                     DRIVER    SCOPE
47c25b23b978   agri-net                 bridge    local
438091e1b935   agri-order-net           bridge    local

=== Docker Volumes ===
DRIVER    VOLUME NAME
local     agri-mysql-data
local     agri-order-mysql-data
local     agri-order-upload-data
local     agri-redis-data
local     agri-upload-data
```

## 2. 接口与跨系统联动实测记录（本机已执行）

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

## 3. Kubernetes 集群部署、滚动更新与 HPA 实操记录

> 说明：以下为团队成员（李向阳、成仁靖）在 Docker Desktop Kubernetes（客户端 `v1.36.1`，节点 `desktop-control-plane`）实测留档摘要，完整观测时间线、HPA 事件与 `rollout undo` 记录见 [`docs/incident-record.md`](incident-record.md)。本机（组长环境）侧重采集容器镜像构建、Compose 三服务运行、OpenAPI、业务/权限 API 与容器日志。

| 操作项 | 执行命令 | 实测结果摘要 |
| --- | --- | --- |
| 集群初始化部署 | `bash scripts/deploy-k8s.sh`（`deploy/k8s/00~05`） | MySQL 1 副本、API 2 副本（HPA 2→4）、Web 2 副本与 Ingress `order.course.local` 部署就绪 |
| 滚动升级与回滚（F3） | `kubectl -n agri-order set image deploy/api api=agriorder/api:v2` → `rollout undo` | `v2` 不存在导致新 Pod 卡在 `ContainerCreating`，`maxUnavailable: 0` 保障 4 个 `v1` 副本无中断；`rollout undo` 后 `/api/health` 恢复 `UP` |
| HPA 弹性压测（2→4） | 集群内 `xargs -P 60` 请求 `/api/products?pageNum=1&pageSize=50` | CPU 由 `0%` 升至 `363% / 60%`，约 36 秒从 2 副本扩至 4 副本；停压后按 300 秒稳定窗口回收到 2 副本 |

- `evidence/01-image/image-build-and-inspect.txt`：本地构建产物镜像清单及交付包独立上下文字段构建验证；
- `evidence/02-compose/mysql-persistence-and-config.txt`：删除重建 `order-mysql` 容器后数据持久保留实测与 `compose.yaml` 校验。

## 4. MySQL 容器删除重建数据持久化实测（2026-12-16 组长环境）

```text
1) 删除前检查：agri_order.sale_order = 20，sys_user = 12
2) 执行删除（不加 -v，保留命名数据卷 agri-order-mysql-data）：
   $ docker rm -f order-mysql
3) 执行重建：
   $ docker compose -f deploy/docker/docker-compose.yml up -d mysql
4) 等待健康检查变为 healthy 后复核：
   agri_order.sale_order = 20，sys_user = 12（数据零丢失）
   GET http://localhost:8081/api/health -> {"code":200,"message":"success","data":{"status":"UP"}}
```

