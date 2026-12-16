# 04 - 容器日志与 K8s Events 采集说明

- **采集环境**：本地 Docker Compose 三服务集群（`order-api`、`order-web`、`order-mysql`）
- **采集时间**：2026-12-16 22:11:41（使用 `--timestamps` 带时间戳采集并完成敏感信息扫描）
- **脱敏核查**：已检索 `Bearer `、`eyJ`（JWT）、数据库密码等关键字，结果为空，无密码、Token 或真实个人信息泄露。

## 1. 本机实采日志文件

| 文件 | 来源 | 观察结论 |
| --- | --- | --- |
| [`order-api-compose-logs.txt`](order-api-compose-logs.txt) | `docker logs --timestamps --tail=80 order-api` | Spring Boot 3.2.5 约 4.5s 启动完成，HikariCP/MyBatis-Plus 连接 `mysql:3306/agri_order` 正常，无异常堆栈与敏感日志 |
| [`order-web-compose-logs.txt`](order-web-compose-logs.txt) | `docker logs --timestamps --tail=80 order-web` | Nginx 1.25 启动正常，`/healthz` 健康探针与 `/api/` 反向代理请求返回 200/403 符合预期 |
| [`order-mysql-compose-logs.txt`](order-mysql-compose-logs.txt) | `docker logs --timestamps --tail=80 order-mysql` | MySQL 8.0 初始化完成且在容器删除重建后直接挂载既有数据卷启动就绪（`ready for connections`） |

## 2. K8s 日志与 Events 说明

Kubernetes 集群下 `kubectl get pods`、`kubectl describe pod`、`kubectl get events --sort-by=.lastTimestamp` 与 HPA `SuccessfulRescale` / F3 `ContainerCreating` 实测观测记录见 [`docs/incident-record.md`](../../docs/incident-record.md)。

> **关于 `--previous` 无历史日志的说明**：在成员 K8s 实测与本机 Compose 运行期间，所有工作负载 Pod/容器均一次启动成功且 `RESTARTS=0`（F3 演练时新 Pod 停留在拉取镜像阶段 `ContainerCreating` 并未启动进入容器运行），因此执行 `kubectl -n agri-order logs <pod> --previous` 无历史崩溃容器日志属正常现象，此处按规范如实说明、不予伪造。
