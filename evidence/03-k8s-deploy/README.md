# 03 - K8s 部署验证说明（实测汇总与静态核验）

- **来源与时间**：成员李向阳、成仁靖于 Docker Desktop Kubernetes（客户端 `v1.36.1`，节点 `desktop-control-plane`）完成实测；2026-12-16 组长环境复核全部 YAML 清单。
- **当前主机说明**：本机未启用本地 K8s 控制面（`kubectl config get-contexts` 为空），因此不伪造本机 `kubectl` 输出；K8s 实测完整时间线与观测输出见 [`docs/incident-record.md`](../../docs/incident-record.md)。

## 1. 清单清单与结构核验

- `00-namespace.yaml`：Namespace `agri-order`
- `01-configmap.yaml` / `01-config.yaml`：非敏感运行环境变量（通过 `MYSQL_HOST: mysql` 服务 DNS 访问数据库）
- `01-secret.example.yaml`：脱敏 Secret 示例占位符（仓库不含真实密码）
- `02-pv.example.yaml`（仓库）/ `02-pv-pvc.yaml`（交付包）：含 `PersistentVolume`（静态绑定示例）与 `PersistentVolumeClaim`（`order-mysql-pvc` 5Gi、`order-upload-pvc` 2Gi）
- `03-mysql.yaml` / `02-mysql.yaml`：`Deployment`（1 副本、`strategy: Recreate`、`mysqladmin ping` 探针）+ `ClusterIP Service`
- `04-backend.yaml` / `03-api.yaml`：`Deployment`（2 副本、`RollingUpdate maxSurge=1 maxUnavailable=0`、`/api/health` 探针、`requests.cpu=250m`）+ `Service`
- `05-frontend.yaml` / `04-web.yaml`：`Deployment`（2 副本、`/healthz` 探针）+ `Service`
- `06-ingress.yaml` / `05-ingress.yaml`：HTTP Ingress（`order.course.local` → `web:80`）
- `07-hpa.yaml`：Backend HPA（`minReplicas=2`、`maxReplicas=4`、`averageUtilization=60`）

## 2. 集群校验命令

```bash
kubectl apply --dry-run=client -f k8s/
bash scripts/deploy-k8s.sh
kubectl -n agri-order get pods,svc,endpoints,pvc,ingress,hpa -o wide
```

**观察结论**：所有资源 `selector` 与 Pod `labels` 一一对应，MySQL 采用 `Recreate + RWO PVC` 防止多实例写同一数据卷，前后端均配置就绪/存活探针与资源配额。
