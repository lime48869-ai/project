# 故障演练工单（incident-record）

> 业务主题：贵州山地特色农产品全链路溯源与校园直配联动体系（黔源溯 × 黔鲜校园）

> 事件编号：INC-G03-001 ｜ 组号：G03（3 mod 5 = 3，对应 F3 发布镜像故障）
> 演练日期：2026-12-15 ｜ 记录人：李向阳（成员 C，D6 弹性验证与演练）

## 一、演练环境

| 项目 | 配置 |
| --- | --- |
| 集群 | Docker Desktop Kubernetes（客户端 v1.36.1） |
| 节点 | desktop-control-plane，32 vCPU / 16 GiB |
| 命名空间 | `agri-order` |
| 工作负载 | MySQL 1 副本、API 2 副本（HPA 2→4）、Web 2 副本、Ingress `order.course.local` |
| 镜像 | `agriorder/api:v1`、`agriorder/web:v1`（`imagePullPolicy: IfNotPresent`） |
| 弹性策略 | `api-hpa`：CPU 平均利用率 60%，最小 2、最大 4，`requests.cpu=250m` |

## 二、演练类型与总体结论

- **主工单 F3 发布镜像故障**：把 API 镜像改成未构建的 `agriorder/api:v2`，新副本停在 `ContainerCreating` 无法就绪；由于 `maxUnavailable: 0`，4 个 v1 副本继续承接流量，对外接口无中断；执行 `kubectl rollout undo` 后 1 分钟内全部恢复。
- **弹性验证（HPA）**：集群内 60 并发压测商品分页接口，CPU 由 0% 升至 363%，HPA 在 36 秒内由 2 副本扩到 4 副本；停止压测后按 300 秒稳定窗口回收到 2 副本，全过程已留档。

## 三、工单详情（F3 发布镜像故障）

| 项目 | 内容 |
| --- | --- |
| 事件编号 | INC-G03-001 |
| 受影响服务 | `agri-order/api`（Deployment/api，4 副本） |
| 发现时间 | 2026-12-15 14:43:52 |
| 影响范围 | 仅新版本 Pod `api-6cfd4b4787-mmbx2` 无法创建；存量 4 个 v1 副本正常服务，用户侧无感知 |
| 业务现象 | 执行镜像更新后 `kubectl rollout status` 长时间等待；`/api/health` 与商品接口仍返回 200 |
| 状态检查 | `kubectl -n agri-order get pods -l app=api`：新 Pod `0/1 ContainerCreating`，4 个旧 Pod `1/1 Running`；`kubectl rollout status deploy/api --timeout=15s`：`Waiting for deployment "api" rollout to finish: 1 out of 4 new replicas have been updated...` → `error: timed out waiting for the condition` |
| 日志/Events 证据 | `kubectl describe pod` 事件：`Pulling image "agriorder/api:v2"`；`docker images` 中只有 `agriorder/api:v1`，仓库与节点均不存在 v2 标签 |
| 根因分析 | 发布命令使用了从未构建、也未推送的镜像标签 `v2`。`imagePullPolicy: IfNotPresent` 仅在本机已有该标签时才跳过拉取，标签不存在时必然拉取失败；滚动更新卡在“新副本未就绪”，由于 `maxUnavailable: 0`，旧副本不会被提前摘除，因此故障表现为“发布卡住”而非“服务中断” |
| 最小修复 | `kubectl -n agri-order rollout undo deploy/api` 回退到上一版本（v1） |
| 恢复验证 | 回滚输出 `deployment.apps/api rolled back`、`deployment "api" successfully rolled out`；`kubectl get pods -l app=api` 全部 `1/1 Running`；Pod 内 `wget -q -O - http://127.0.0.1:8080/api/health` 返回 `{"code":200,"message":"success","data":{"status":"UP",...}}` |
| 预防措施 | ① 发布前用 `docker manifest inspect agriorder/api:v2` 校验标签存在，或直接以 digest 发布；② 由 CI 在镜像推送成功后触发 `set image`，禁止手工填写未推送的标签；③ 保留 `maxUnavailable: 0` 与就绪探针，保证发布失败时存量副本兜底；④ 为 Deployment 增加 `progressDeadlineSeconds`，让“卡住”更早暴露为失败状态 |

## 四、弹性扩缩容留档（HPA 2→4）

### 1. 压测方法

在集群内启动压测 Pod（与业务同网络，避免端口转发成为瓶颈），登录学生账号取得 Token 后并发请求商品分页接口：

```bash
seq 1 800 | xargs -P 60 -I{} wget -q -O /dev/null \
  --header="Authorization: Bearer $T" \
  "http://api:8080/api/products?pageNum=1&pageSize=50"
```

共 6 轮、4800 次请求，单次返回 50 行（每行含品类、商户、基地联表与可售批次子查询），持续约 84 秒。

### 2. 观测时间线

| 时间 | HPA CPU | 副本数 | 说明 |
| --- | --- | --- | --- |
| 14:41:35 | 0% / 60% | 2 | 压测前基线 |
| 14:41:47 | 32% / 60% | 2 | 负载上升，未达阈值 |
| 14:41:59 | 228% / 60% | 2 | 超过目标值，进入扩容判定 |
| 14:42:11 | 363% / 60% | **4** | 扩容完成，距开压约 36 秒 |
| 14:43:30 | — | 4 | 压测结束，负载回落 |
| 14:48:31 | 1% / 60% | 4 | 处于 300 秒缩容稳定窗口内 |
| 14:49:12 | 0% / 60% | **2** | 缩容完成，距停压约 5 分 45 秒 |

HPA 事件（`kubectl describe hpa api-hpa`）：

```
Normal  SuccessfulRescale  New size: 4; reason: cpu resource utilization (percentage of request) above target
Normal  SuccessfulRescale  New size: 2; reason: All metrics below target
```

### 3. 结论

- 扩容由 CPU 平均利用率触发，2→4 在 36 秒内完成，新副本 20 秒左右通过就绪探针开始接流量；
- 缩容不是立即发生：HPA 默认 `scaleDown.stabilizationWindowSeconds=300`，要等最近 5 分钟的推荐值都低于目标才回收，本例停压后 5 分 45 秒回到 2 副本，符合预期；
- 压测期间 4 个副本 CPU 均未触发限流，接口无 5xx，说明 `requests.cpu=250m` 的配额与副本上限设置合理。

## 五、回滚记录

| 步骤 | 命令 | 结果 |
| --- | --- | --- |
| 1. 发布故障版本 | `kubectl -n agri-order set image deploy/api api=agriorder/api:v2` | `deployment.apps/api image updated` |
| 2. 确认卡住 | `kubectl -n agri-order rollout status deploy/api --timeout=15s` | 等待 1/4 新副本，超时退出 |
| 3. 回滚 | `kubectl -n agri-order rollout undo deploy/api` | `deployment.apps/api rolled back` |
| 4. 确认恢复 | `kubectl -n agri-order rollout status deploy/api --timeout=90s` | `deployment "api" successfully rolled out` |
| 5. 业务验证 | Pod 内请求 `/api/health` | `status: UP`，副本 4/4 Running |

## 六、遗留问题与改进

1. 本地演示依赖 Docker Desktop 与节点共享镜像，生产环境必须改为“先推送镜像仓库、再更新 Deployment”，否则同样会触发本次故障。
2. 压测脚本 `scripts/load-test.sh` 使用 `curl` 顺序请求，单机端口转发时压力上不去（实测仅 1%~4% CPU），集群内压测才能压出扩容；答辩演示建议直接使用本文第四节的方法。
3. 本组（软工2403 第3组 / G03）按 `3 mod 5 = 3` 对应 F3 发布镜像故障，已将工单编号定格为 `INC-G03-001`。

## 附录：故障类型对照

| 类型 | 故障 | 演练方式 | 预期现象 |
| --- | --- | --- | --- |
| F1 | 应用启动故障 | 写错启动命令或数据库连接 | CrashLoopBackOff |
| F2 | 服务路由故障 | Service selector 与 Pod 标签不一致 | Endpoints 为空 |
| F3 | 发布镜像故障 | 使用不存在的镜像标签 | ImagePullBackOff |
| F4 | 存储故障 | PV/PVC 容量、访问模式或 StorageClass 不匹配 | PVC Pending |
| F5 | 弹性故障 | 去掉 requests.cpu 或 metrics-server 不可用 | HPA 无法计算 |