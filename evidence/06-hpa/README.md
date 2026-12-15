# 06 - HPA 压测扩缩容验证记录（实测汇总）

> 说明：成员李向阳已在 Docker Desktop Kubernetes（`v1.36.1`，`api-hpa` CPU 阈值 60%，2~4 副本）完成集群内 60 并发压测实采，完整时间线与 `SuccessfulRescale` 事件见 `docs/incident-record.md` 第四节。

- **基线**：`14:41:35` `0% / 60%`，`REPLICAS = 2`
- **扩容**：`14:42:11` `363% / 60%`，约 36 秒扩容至 `REPLICAS = 4`
- **缩容**：停压后经历 `scaleDown.stabilizationWindowSeconds=300`，`14:49:12` 回收至 `REPLICAS = 2`
