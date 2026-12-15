# 07 - 第3组 F3 故障演练记录（INC-G03-001）

> 说明：按小组规则 `G03 mod 5 = 3`，本组故障类型为 **F3 发布镜像故障（ImagePullBackOff / ContainerCreating）**。成员李向阳已在 Docker Desktop Kubernetes 集群完成实测演练，完整排查报告、根因分析与回滚验证详见 `docs/incident-record.md`。

```bash
kubectl -n agri-order set image deploy/api api=agriorder/api:v2
kubectl -n agri-order get pods -l app=api
kubectl -n agri-order rollout undo deploy/api
```
