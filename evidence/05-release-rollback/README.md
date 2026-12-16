# 05 - 滚动发布、手动扩缩容与回滚验证记录

- **演练环境**：Docker Desktop Kubernetes（客户端 `v1.36.1`，节点 `desktop-control-plane`），记录人：李向阳
- **详细工单**：[`docs/incident-record.md`](../../docs/incident-record.md) 第三、五节（工单编号 `INC-G03-001`）

## 1. 滚动更新与回滚实测记录（F3 故障发布 + `rollout undo`）

- **变更前**：`deploy/api` 稳定运行在 `agriorder/api:v1`，`/api/health` 返回 `UP`。
- **异常发布（变更中）**：执行 `kubectl -n agri-order set image deploy/api api=agriorder/api:v2`（`v2` 未构建/未推送）。新 Pod `api-6cfd4b4787-mmbx2` 处于 `0/1 ContainerCreating`，`kubectl rollout status deploy/api --timeout=15s` 超时退出；由于 `RollingUpdate` 配置了 `maxUnavailable: 0`、`maxSurge: 1`，原有 4 个 `v1` 副本全部维持 `1/1 Running`，对外接口零中断。
- **版本回滚（变更后）**：执行 `kubectl -n agri-order rollout undo deploy/api` 与 `kubectl -n agri-order rollout status deploy/api --timeout=90s`，输出 `deployment.apps/api rolled back` 与 `successfully rolled out`，`rollout history deploy/api` 记录版本回退到原 `v1` 模板，Pod 内探测 `/api/health` 返回 `{"code":200,"message":"success","data":{"status":"UP"}}`。

## 2. 正常发布与手动扩缩容对照操作流程（`kubectl set image` / `kubectl scale`）

```bash
# 1) 正常版本升级（镜像存在时）与发布历史查看
kubectl -n agri-order set image deploy/api api=agriorder/api:v2
kubectl -n agri-order rollout status deploy/api
kubectl -n agri-order rollout history deploy/api

# 2) 手动扩缩容（2 -> 3 -> 2），观察副本变更前/中/后状态
kubectl -n agri-order get deploy api -o wide
kubectl -n agri-order scale deploy/api --replicas=3
kubectl -n agri-order get pods -l app=api -w
kubectl -n agri-order scale deploy/api --replicas=2
```

> 说明：组长当前本机未开启 K8s 集群，以上 K8s 实测结论来源于成员环境留档，未在本机重复伪造终端输出。
