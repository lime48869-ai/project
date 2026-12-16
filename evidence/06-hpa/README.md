# 06 - HPA 压测扩缩容与排查原理说明

- **实测环境**：Docker Desktop Kubernetes（`v1.36.1`），`api-hpa` 目标 CPU 利用率 **60%**，副本范围 **2 ~ 4**，容器 CPU 请求 `requests.cpu=250m`。
- **完整压测数据与 Events**：见 [`docs/incident-record.md`](../../docs/incident-record.md) 第四节（成员李向阳集群内 60 并发共 4,800 次请求 `/api/products?pageNum=1&pageSize=50` 实测）。

## 1. 扩缩容实测时间线

- **扩容前（14:41:35）**：`TARGETS = 0% / 60%`，`REPLICAS = 2`
- **压测扩容（14:42:11）**：`TARGETS = 363% / 60%`，约 36 秒后 `SuccessfulRescale` 扩容至 **`REPLICAS = 4`**
- **停压回收（14:49:12）**：经历默认 300 秒缩容稳定窗口（`scaleDown.stabilizationWindowSeconds=300`）防抖动后回收到 **`REPLICAS = 2`**

## 2. 原理说明（考查重点）

### （1）为什么 `requests.cpu` 是 HPA 计算利用率的前提？

Kubernetes HPA v2 使用的资源利用率公式为：

`CPU 利用率 = 容器实际 CPU 使用量（metrics-server 采集） / Deployment 中定义的 requests.cpu`

本项目中 `api` 容器设置 `requests.cpu: 250m`。如果缺少 `requests.cpu`，HPA 无法得到分母基准值，`kubectl get hpa` 的 `TARGETS` 列会直接显示 `<unknown>/60%`，从而无法触发基于 CPU 利用率的自动扩缩容。

### （2）HPA 未扩容时如何区分四种常见原因？

| 故障原因 | 排查命令 | 典型现象与判定依据 |
| --- | --- | --- |
| **1. 负载未达阈值** | `kubectl -n agri-order get hpa`、`top pods` | `TARGETS` 能正常显示百分比但持续低于 `60%`（例如本组外网端口转发单线程压测仅 1%~4% CPU） |
| **2. `metrics-server` 异常** | `kubectl top nodes`、`kubectl get apiservice v1beta1.metrics.k8s.io` | `kubectl top` 报错不可用，HPA 的 `TARGETS` 为 `<unknown>/60%`，`describe hpa` 报 `FailedGetResourceMetric` |
| **3. HPA/Deployment 配置错误** | `kubectl -n agri-order describe hpa api-hpa` | 缺少 `requests.cpu`、`scaleTargetRef.name` 写错，或处于扩容/缩容冷却窗口内 |
| **4. 集群资源不足** | `kubectl -n agri-order get pods`、`describe pod` | `HPA` 已增加期望副本数（如 `REPLICAS=4`），但新 Pod 长期 `Pending`，Events 显示 `Insufficient cpu/memory`（`FailedScheduling`） |
