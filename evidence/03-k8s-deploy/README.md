# 03 - K8s 部署验证说明（实测汇总）

> 说明：成员（成仁靖、李向阳）已在 Docker Desktop Kubernetes（客户端 `v1.36.1`，节点 `desktop-control-plane`）完成了 `deploy/k8s/00~05` 清单部署、HPA 扩缩容与 F3 发布回滚演练（详细日志与观测时间线见 `docs/incident-record.md`）；本机（组长环境）未开启本地 K8s 集群，故未在此重复伪造终端输出。

```bash
bash scripts/deploy-k8s.sh
kubectl -n agri-order get all,pvc,ingress,configmap,secret -o wide
```
