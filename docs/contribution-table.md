# 小组成员贡献表（contribution-table）

> 选题编号：T44 ｜ 组号：第 3 组（G03）｜ 仓库：`https://github.com/lime48869-ai/project`
> 业务主题：贵州山地特色农产品全链路溯源与校园直配联动体系（黔源溯 × 黔鲜校园）

| 成员姓名 | 学号 | Git 账号 | 主责模块（前后端贯通） | 负责目录/核心文件 | 部署责任 | Git 提交数 |
| --- | --- | --- | --- | --- | --- | --- |
| 廖天龙（组长） | 2400770061 | `LiaoTianlong0061` | 前端工程底座/路由守卫/订单与骑手页；后端工程底座/异常与通用体系/订单状态机与库存并发 | `order-web/src/router,stores,utils,views/Orders,OrderDetail,Delivery`；`order-server/.../common,exception,OrderServiceImpl,OrderController` | 多阶段 Dockerfile、`.dockerignore`、一键部署与冒烟脚本 | 7 |
| 成仁靖 | 2400770067 | `chengrenjing` | 前端登录注册/个人中心/购物车与支付页；后端 JWT 认证/用户管理/支付配送评价统计与溯源对接 | `order-web/src/views/Login,Register,Profile,Cart,Payments`；`order-server/.../interceptor,AuthController,Payment,Delivery,Review,Source,Stats,integration` | Compose 三服务编排、Nginx 反向代理、Kubernetes 全套清单与 HPA（`deploy/k8s/00~05`） | 6 |
| 李向阳 | 2400770037 | `Li-Xiangyang` | 前端商品浏览/溯源抽屉/商户后台/批次与 ECharts 看板；后端商品/品类/批次/购物车与地址 | `order-web/src/views/Products,ProductDetail,Batches,Dashboard,Users`；`order-server/.../Product,Category,ProductBatch,Cart,Address` | 数据库脚本（`schema.sql`/`seed.sql`）、`deploy-k8s.sh`、`load-test.sh`、HPA 压测与 F3 故障演练 | 6 |

## Git 提交记录核对（`git shortlog -sn` 实测）

- [x] 三名成员在仓库中均有真实 Git 提交记录（总计 19 次上游提交：7 + 6 + 6，外加交付文档与课程报告整理提交）
- [x] 每位成员均贯穿前端（`order-web`）、后端（`order-server`）与容器/数据库交付（`deploy`/`database`/`scripts`）
- [x] 每人均可独立讲解本人负责模块的设计思路与运行机制
