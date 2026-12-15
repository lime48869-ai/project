# 04 - 容器日志与 K8s Events 说明

> 说明：本目录已保存本机 Docker Compose 运行期间采集的真实容器日志（`order-api-compose-logs.txt`、`order-web-compose-logs.txt`）；Kubernetes 集群下的 `SuccessfulRescale` HPA 事件与 `ContainerCreating` F3 故障排查过程由成员李向阳实测记录于 `docs/incident-record.md`。

```bash
kubectl -n agri-order get events --sort-by=.lastTimestamp
kubectl -n agri-order logs deployment/api --tail=50
```
