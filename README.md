# 校园农产品订购与配送平台（agri-order）

> 业务主题：贵州山地特色农产品全链路溯源与校园直配联动体系（黔源溯 × 黔鲜校园）

> 选题编号：T44 ｜ 组号：第 3 组（G03：廖天龙 2400770061、成仁靖 2400770067、李向阳 2400770037）｜ 项目代号：**agri-order**
> 一个项目同时交付三门课程：《MVVM 前端框架开发技术》《Java Web 后端开发技术》《Docker 云容器与管理技术》。

| 课程 | 技术落点 |
| --- | --- |
| **MVVM 前端框架开发技术** | Vue 3（Composition API + `<script setup>`）+ Vite + Vue Router + **Pinia** + Axios + Element Plus；组件化、嵌套/动态路由、路由守卫与 meta 角色控制、8 个复用组件、插槽、Axios 拦截器 |
| **Java Web 后端开发技术** | Spring Boot 3 + **MyBatis-Plus** + MySQL 8 + JWT + BCrypt + Knife4j；三层架构、**订单状态机**、事务、条件更新防超卖、多表关联、动态分页、跨系统对接 |
| **Docker 云容器与管理技术** | 多阶段 Dockerfile、Compose 三服务编排、K8s（Deployment/Service/Ingress/ConfigMap/Secret/PVC/**HPA**）、发布回滚与压测脚本 |

核心业务：商户按**溯源批次**入库上架，学生在线下单（条件扣减库存）、模拟支付，商户备货，校内配送员接单配送，学生签收、评价；覆盖缺货取消、拒收退款等异常分支。订单按状态机驱动，非法流转一律拒绝，每次变更写状态日志。

---

## 与溯源平台的关系（两个独立系统）

本平台与《农产品质量安全溯源平台（agri-trace）》是**两套独立系统**：各自数据库、各自后端与前端、各自容器编排，**不共享表结构**，只通过 **17 位溯源码 + HTTP 接口**协作。

```
agri-trace（生产端信任）                    agri-order（消费端履约）
trace_batch.trace_code  ◀── HTTP ──  TraceClient（RestClient）
全链路 records/inspection              product_batch.trace_code
                                       sale_order_item.trace_code（快照）
```

- 商品按溯源批次入库：`product_batch.trace_code` 记录该批货对应的生产批次；
- 订单明细固化 `trace_code` 快照，历史订单长期可追溯；
- 对接具备 **超时（2s/5s）、失败降级、本地缓存 5 分钟、调用留痕**，溯源服务故障不影响下单主流程。

> 两套系统可同时运行：溯源平台占用 `80 / 18080 / 3307`，本平台占用 `8081 / 18081 / 3308`，互不冲突。

---

## 当前状态

- [x] 数据库脚本 `database/schema.sql`（15 表）+ `database/seed.sql`（12 用户 / 20 订单 / 8 种状态）
- [x] 后端 `order-server`：**130 个 Java 类**，55+ 接口，编译打包通过
- [x] 前端 `order-web`：**20 个页面 + 8 个复用组件**，`npm run build` 通过
- [x] Docker / Compose / K8s 全套清单 + 5 个脚本
- [x] 全流程接口回归（39 项）与浏览器巡检（无 console 报错）

---

## 快速开始

### 方式一：Docker Compose（推荐）

```bash
cd deploy/docker
cp .env.example .env          # 按需修改密码、端口、溯源地址
cd ../..
bash scripts/deploy-compose.sh
```

| 入口 | 地址 |
| --- | --- |
| 前端 | http://localhost:8081 |
| 接口文档（Knife4j） | http://localhost:8081/doc.html |
| 后端直连 | http://localhost:18081/api |
| 健康检查 | http://localhost:18081/api/health |

MySQL 首次启动按文件名顺序执行 `schema.sql` → `seed.sql`。重置数据：

```bash
cd deploy/docker && docker compose down -v && docker compose up -d
```

### 方式二：本地开发

```bash
# 1. 初始化数据库（本机 MySQL 8）
bash scripts/init-db.sh root 127.0.0.1 3306

# 2. 启动后端（默认连 localhost:3306/root/root，可用环境变量覆盖）
cd order-server
mvn spring-boot:run
# 或：java -jar target/app.jar --server.port=18081

# 3. 启动前端（Vite 代理 /api → localhost:18081）
cd order-web
npm install
npm run dev
```

前端开发地址：http://localhost:5174

> 溯源对接默认指向 `http://localhost:18080`（溯源平台后端）。溯源平台未启动时，商品详情仍可浏览，点击「查看溯源」会显示**降级提示**，不影响下单。

---

## 演示账号（密码统一 123456）

| 账号 | 角色 | 说明 |
| --- | --- | --- |
| `admin` | ADMIN | 用户、品类、全平台订单与统计 |
| `merchant_qiandao` | MERCHANT | 黔道校园生鲜（猕猴桃/刺梨/蓝莓/礼盒） |
| `merchant_qianbei` | MERCHANT | 黔北农家直供（番茄/辣椒/土豆/米/油） |
| `merchant_duyun` | MERCHANT | 都匀茶苑（毛尖/翠芽/遵义红） |
| `rider_xiaoliu` / `rider_xiaowang` / `rider_xiaozhang` | RIDER | 校园配送站骑手 |
| `stu_lisiyuan` / `stu_chenyuxin` / `stu_zhaoyiming` / `stu_sunyue` / `stu_zhouzihan` | STUDENT | 学生消费者 |

**演示数据规模**：12 用户 / 10 基地 / 14 品类 / 12 商品 / 15 溯源批次 / 20 订单（覆盖 8 种状态）/ 25 明细 / 19 支付退款流水 / 12 配送任务 / 73 状态日志 / 10 评价 / 43 通知 / 14 溯源调用日志。

---

## 界面预览

> 截图位于 `docs/screenshots/`，可直接用于三门课程报告与答辩 PPT。

| 学生看板 | 商品选购 |
|---|---|
| ![学生看板](docs/screenshots/02-student-dashboard.png) | ![商品选购](docs/screenshots/03-products.png) |

| 订单详情（状态机 + 时间线） | 溯源抽屉（跨系统调用） |
|---|---|
| ![订单详情](docs/screenshots/07-order-detail.png) | ![溯源抽屉](docs/screenshots/08-source-drawer.png) |

| 商户看板 | 配送任务（骑手，接单前脱敏） |
|---|---|
| ![商户看板](docs/screenshots/09-merchant-dashboard.png) | ![配送任务](docs/screenshots/12-delivery.png) |

| 备货选配送方式 | 商户订单详情（隐私脱敏） |
|---|---|
| ![备货](docs/screenshots/16-stock-delivery-mode.png) | ![商户订单详情](docs/screenshots/15-merchant-order-privacy.png) |

| 评价选实名 / 匿名 | 个人中心改昵称 |
|---|---|
| ![评价](docs/screenshots/17-review-anonymous.png) | ![昵称](docs/screenshots/18-profile-nickname.png) |

| 批次入库（按溯源码） | 管理员看板 |
|---|---|
| ![批次入库](docs/screenshots/10-batches.png) | ![管理员看板](docs/screenshots/13-admin-dashboard.png) |

---

## 订单状态机（后端核心）

```
CREATED ─pay─▶ PAID ─stock─▶ STOCKED ─claim─▶ DELIVERING ─sign─▶ SIGNED（终态）
   │            │              │                 │
 cancel       cancel(缺货)     │               reject
   ▼            ▼              │                 ▼
CANCELLED   CANCELLED          │      REJECTED ─refund─▶ REFUNDED（终态）
                               │
                               ├─deliver─▶ DELIVERING ─sign─▶ SIGNED
                               │           （商家自配送，不生成骑手任务）
                               └─cancel──▶ CANCELLED（仅自配送且未发车）
```

- 未列出的跳转一律拒绝，返回 `409` 与明确提示；终态冻结；
- 每次变更在 `@Transactional` 内更新订单状态 + 写 `order_status_log`；
- 取消/拒收时回补 `product.stock` 与 `product_batch.remain_quantity`，已支付的自动生成退款流水；
- 下单按商户**自动拆单**（一次结算多商户商品会生成多张订单）。

### 评价的实名 / 匿名

- 每次评价都必须选择「实名」或「匿名」，默认实名；
- 实名：展示**平台昵称**（个人中心可改，留空回落真实姓名）；
- 匿名：对外只显示「匿名用户」，接口连 `studentId` 都不返回，避免反查；
- 两种方式都**不会公开手机号**；
- 昵称存 `sys_user.nickname`，匿名标记存 `product_review.anonymous`。

### 配送方式与隐私保护

商户备货时必须确定配送方式，写入 `sale_order.delivery_mode`：

| 方式 | 行为 | 商户可见信息 |
| --- | --- | --- |
| `PLATFORM` 平台配送（默认） | 生成 `delivery_task`，进入骑手任务池 | 姓名脱敏、手机号脱敏、**地址不下发** |
| `MERCHANT` 商家自配送 | **不生成**骑手任务，订单不出现在骑手端；商户 `deliver` 发车 → `sign` 确认送达 | 完整（自己送货需要） |

收货信息可见范围：

| 视角 | 姓名 | 手机号 | 地址 |
| --- | --- | --- | --- |
| 学生本人 | 完整 | 完整 | 完整 |
| 管理员 | 完整 | 完整 | 完整 |
| 骑手（已接单） | 完整 | 完整 | 完整 |
| 骑手（任务池未接单） | 张* | 138****8934 | 贵州大学东区**** |
| 商户（平台配送 / 订单已取消退款） | 张* | 138****8934 | 不返回 |
| 商户（自配送进行中） | 完整 | 完整 | 完整 |

- 状态日志操作人：非管理员视角只显示「学生 / 商户 / 骑手 / 平台」，不出现真实姓名；
- 商户搜索只匹配订单号，避免用姓名反查学生；
- 骑手订单列表只返回自己已接单的订单，任务池详情需接单后才能查看；
- 脱敏规则集中在 `utils/PrivacyUtils`，可见范围判定集中在 `OrderServiceImpl#applyPrivacy`。

### 库存与并发

- 下单时按 **FIFO（入库时间最早）** 选择批次，`UPDATE ... WHERE remain_quantity >= ?` 条件更新，影响行数为 0 即判定超卖并整体回滚；
- 商品总库存与各批次余量在事务内同步扣减，始终保持 `product.stock = Σ remain_quantity`；
- 订单号唯一索引 + 前端防重复提交保证幂等。

---

## 目录结构

```
agri-order/
├── database/
│   ├── schema.sql               # 15 张表（用户/主数据/交易/单据/处理/日志/对接）
│   └── seed.sql                 # 演示数据（8 种订单状态全覆盖）
├── order-server/                # Spring Boot 3 后端
│   └── src/main/java/com/agriorder/
│       ├── common/              # Result、分页、OrderStatus 状态机、UserContext
│       ├── config/              # Web/MyBatis-Plus/OpenAPI/Jackson/密码
│       ├── controller/          # 17 个 REST 控制器
│       ├── dto/ vo/ entity/     # 三层对象分离
│       ├── exception/           # 业务异常 + 全局异常
│       ├── integration/         # TraceClient / TraceService（降级+缓存+留痕）
│       ├── interceptor/         # JWT + 角色授权
│       ├── mapper/              # MyBatis-Plus BaseMapper + 联表 @Select
│       ├── service/impl/        # 业务编排、状态机、事务
│       └── utils/               # JWT、单据号
├── order-web/                   # Vue 3 前端（Composition API）
│   └── src/
│       ├── api/                 # 15 个接口模块
│       ├── components/          # Pagination/SearchBar/StatusTag/OrderTimeline
│       │                        # StatCard/SourceDrawer/AddressDialog/ImageUpload
│       ├── layout/ router/ stores/ utils/
│       └── views/               # 20 个页面
├── deploy/
│   ├── docker/                  # Dockerfile.api / Dockerfile.web / compose / nginx / maven 镜像配置
│   └── k8s/                     # Namespace → Ingress + HPA
├── scripts/                     # build / init-db / deploy-compose / deploy-k8s / smoke-test / load-test
└── docs/                        # 设计、数据库、对接、流程、故障、贡献表、AI 说明、截图
```

---

## 接口概览（55+，基础路径 `/api`）

统一返回 `{ code, message, data }`，认证头 `Authorization: Bearer <token>`。

| 模块 | 典型接口 | 权限 |
| --- | --- | --- |
| 认证 | `POST /auth/register`、`/auth/login`、`GET /auth/me`、`POST /auth/logout` | 公开/登录 |
| 用户 | `GET /users`、`PUT /users/{id}/status`、`PUT /users/profile` | ADMIN / 登录 |
| 品类 | `GET /categories/tree`、CRUD | 登录 / ADMIN |
| 商品 | `GET /products`、`/{id}`、CRUD、`PUT /{id}/status` | 登录 / MERCHANT·ADMIN |
| 溯源批次 | `POST /product-batches`（按溯源码入库）、分页、`/product/{id}` | MERCHANT·ADMIN / 登录 |
| 购物车 | `GET/POST /cart`、改量、勾选、删除 | STUDENT |
| 地址 | `GET/POST/PUT/DELETE /addresses`、`/{id}/default` | STUDENT |
| 订单 | `POST /orders`、分页、详情、`pay`/`cancel`/`stock?deliveryMode=`/`deliver`/`sign`/`reject` | 按角色 |
| 配送 | `GET /delivery/tasks`、`claim`/`complete`/`reject` | RIDER·ADMIN |
| 支付 | `GET /payments`、`/order/{id}` | 按角色 |
| 评价 | `POST /reviews`（可选 `anonymous`）、`/product/{id}`、`/my` | STUDENT / 登录 |
| 通知 | `GET /notifications`、未读数、已读 | 登录 |
| 溯源对接 | `GET /source/trace/{code}`（仅本人订单中的码）、`/source/order/{id}` | 登录 |
| 统计 | `GET /stats/overview` | ADMIN·MERCHANT |
| 健康 | `GET /health` | 公开（探针） |

在线调试：启动后访问 `/doc.html`。

---

## 技术要点

### 1. 安全与数据权限
- BCrypt 加盐哈希；JWT 无状态认证，拦截器解析后写 ThreadLocal，请求结束清理；
- `@RequireRole` 注解 + 拦截器做角色授权；Service 层做**资源归属**校验（学生限本人订单/地址/评价，商户限本商户商品/批次/订单，骑手限自己接单的任务），防止水平越权；
- **最小可见原则**：商户在平台配送订单中看不到收货人电话与地址，骑手接单前只能看到脱敏信息，状态日志不暴露操作人真实姓名（详见上一节）；
- 全局异常区分 400/401/403/404/409/500，不泄露堆栈；MyBatis-Plus 全参数化查询。

### 2. 跨系统对接（平台特色）
- `TraceClient` 基于 Spring `RestClient`，连接超时 2s、读取超时 5s；
- `TraceServiceImpl`：本地缓存 5 分钟 → 调用失败返回 `available=false` 降级结果（不抛 500）→ 每次调用写 `trace_query_log`（溯源码/成功标志/耗时/错误）；
- 入库时校验溯源码：不存在 → 400；溯源服务不可用 → 降级放行并记录日志；重复入库 → 409。

### 3. 前端 MVVM
- `<script setup>` + `ref/reactive/computed`，`onMounted` 拉取数据；
- Pinia 两个 store（`user` 登录态持久化、`app` 侧边栏/未读数/购物车件数）；
- 路由守卫：公开页放行 → 无 Token 跳登录 → 拉取用户 → `meta.roles` 角色校验 → 403；
- 8 个复用组件通过 props/emits 通信，`SourceDrawer` 用插槽式布局展示跨系统履历；
- Axios 拦截器注入 Token、解包 Result、统一 401/403/500 处理，开发走 Vite proxy、生产走 Nginx 反代。

### 4. 容器化与云原生
- 多阶段构建：`maven` → `jre-alpine`（非 root 用户）、`node` → `nginx`；
- Compose 三服务 + 自定义网络 `agri-order-net` + 具名卷 + healthcheck/depends_on，仅暴露前端；
- K8s：ConfigMap/Secret 外置、PVC 持久化、`/api/health` 探针、双副本滚动更新、Ingress、**HPA 2→4（CPU 60%）**；
- `scripts/load-test.sh` 压测配合 `kubectl get hpa -w` 观察扩容；`rollout undo` 回滚。

---

## 验证与测试

```bash
# 全流程冒烟：登录 → 商品 → 加购 → 下单 → 支付 → 备货 → 状态机校验 → 溯源
bash scripts/smoke-test.sh http://localhost:18081

# 压测（HPA 演示）
bash scripts/load-test.sh 30 20 http://localhost:18081
```

**已实测（本机）**

| 验证项 | 结果 |
| --- | --- |
| `mvn test package` / `npm run build` | 通过（134 个主类 / 4 个测试类 10 项单元测试通过 / 20 页面） |
| 四角色登录与数据权限 | 学生 403 访问他人订单、商户 403 备货他商户订单、学生 403 访问批次管理 |
| 下单 → 支付 → 备货 → 接单 → 签收 | 全链路通过，状态与日志正确 |
| 异常分支 | 未支付取消、缺货取消（退款）、拒收（自动退款 + 回补库存） |
| 状态机约束 | 重复支付 409、终态取消 409 |
| 库存一致性 | `product.stock = Σ product_batch.remain_quantity` 校验通过 |
| 跨系统溯源 | 订单明细溯源码 → 溯源平台返回 7 条环节 + 质检 + 物流 |
| 溯源降级 | 溯源码不存在返回 400；服务不可用降级不阻断下单 |
| 浏览器巡检 | 4 角色 15 个页面，无 console 报错 |

---

## 常见问题

**1. 后端启动报 `Communications link failure`**  
MySQL 未启动或密码不对，检查 `MYSQL_HOST/MYSQL_USER/MYSQL_PASSWORD`。

**2. 前端能登录但溯源抽屉提示"服务暂不可用"**  
溯源平台未启动或 `TRACE_BASE_URL` 不对。Compose 中默认 `http://host.docker.internal:18080`。

**3. 表不存在 / 初始化失败**  
数据卷已存在时不会重新执行脚本，执行 `cd deploy/docker && docker compose down -v && docker compose up -d`。

**4. 端口冲突**  
改 `deploy/docker/.env` 的 `MYSQL_PORT / APP_PORT / WEB_PORT`。

---

## 与课程考核的对应

| 考核点 | 落点 |
| --- | --- |
| 状态机与事务 | `OrderServiceImpl` 的 `transit()` + 取消/拒收回补库存 |
| 并发与超卖 | `ProductMapper.deductStock` / `ProductBatchMapper.deductRemain` 条件更新 |
| 多表关联与分页 | `SaleOrderMapper.selectVoPage` 等联表 VO 查询 |
| 动态 SQL | `@Select` + `<script>` 条件拼接 |
| 跨系统集成 | `integration` 包（RestClient + 降级 + 缓存 + 留痕） |
| 前端 MVVM | `<script setup>` + Pinia + 路由守卫 + 复用组件 |
| 容器编排 | Compose 三服务、K8s 全套 + HPA + 压测 |

### JDK 17 / JDK 21 兼容性说明

- 后端 `order-server/pom.xml` 编译目标与 `Dockerfile` 基础镜像采用 **LTS Java 17（`eclipse-temurin:17`）**，编译产出的字节码（class file major version 61）完全兼容在 **JDK 21** 运行时直接运行；
- 若答辩或评审环境要求严格使用 JDK 21 基础镜像，只需把 `Dockerfile` 中的 `maven:3.9-eclipse-temurin-17` / `eclipse-temurin:17-jre-alpine` 替换为 `maven:3.9-eclipse-temurin-21` / `eclipse-temurin:21-jre-alpine` 并将 `pom.xml` 的 `java.version` 改为 `21` 即可（已在 Dockerfile 头部注记）。

### 第 3 组（G03）与考查方案第五节命名对照

为与三门课程共用及全流程实测录屏/K8s 日志保持内部完全一致，本组以 `agri-order` 为项目前缀，与《02-Docker-期末考查方案》第五节命名示例的一一对应关系如下（交付打包时已按 `02-Docker` 第八节调整为标准 `backend/`、`frontend/`、`k8s/`、`compose.yaml` 结构，且 Compose 交付版仅对外暴露前端 `8081` 端口，仓库已打冻结标签 `v1.0-final`）：

| 考查方案示例（G03） | 本组项目实际命名 | 一致性说明 |
| --- | --- | --- |
| Namespace `enterprise-g03` | `agri-order` | 全套 K8s YAML、脚本与 `incident-record.md` 统一使用 |
| Ingress Host `g03.course.local` | `order.course.local` | `05-ingress.yaml` / `06-ingress.yaml` 与文档统一 |
| 镜像 `g03-web:v1` / `g03-api:v1` | `agriorder/web:v1` / `agriorder/api:v1` | Compose、K8s 与镜像构建证据一致（带 `:v1` 版本标签） |
| 服务 `g03-frontend` / `g03-backend` / `g03-mysql` | `web` / `api` / `mysql`（容器名 `order-web` / `order-api` / `order-mysql`） | 与前端 Nginx 反代 `proxy_pass http://api:8080` 及 K8s Service DNS 一致 |
| 数据库 `ctts_g03` | `agri_order` | 与 `schema.sql`、`seed.sql`、`ConfigMap` 一致 |
| 事件编号 `INC-G03-001` | `INC-G03-001`（`3 mod 5 = 3 → F3`） | 严格按第 3 组命名规范执行 |

