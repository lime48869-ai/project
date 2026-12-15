# 05 - 滚动发布与回滚验证记录（实测汇总）

> 说明：小组在 Docker Desktop Kubernetes（`v1.36.1`）环境下已完成 F3 发布镜像故障与 `rollout undo` 实测（详见 `docs/incident-record.md` 第五节）；本机（组长环境）未开启本地 K8s 集群，故未在此重复伪造终端输出。

- **故障发布**：`kubectl -n agri-order set image deploy/api api=agriorder/api:v2` → 新 Pod `0/1 ContainerCreating`，旧 4 个 v1 副本持续 `1/1 Running`
- **回滚命令**：`kubectl -n agri-order rollout undo deploy/api` → `deployment.apps/api rolled back` / `successfully rolled out`
- **健康校验**：Pod 内 `http://127.0.0.1:8080/api/health` 返回 `{"code":200,"message":"success","data":{"status":"UP",...}}`
