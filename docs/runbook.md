# 运维与部署手册（runbook）

> 组号：第 3 组（G03）｜ 项目：`agri-order`

## 1. 镜像构建

```bash
# 构建后端（Maven 多阶段 -> eclipse-temurin:17-jre-alpine 非 root 用户）
docker build -f deploy/docker/Dockerfile.api -t agriorder/api:v1 .
# 构建前端（node:20-alpine -> nginx:1.25-alpine）
docker build -f deploy/docker/Dockerfile.web -t agriorder/web:v1 .
```

## 2. Docker Compose 本地一键启动

```bash
cd deploy/docker
cp .env.example .env
docker compose up -d --build
docker compose ps
```

- 前端入口：`http://localhost:8081`
- Knife4j 文档：`http://localhost:8081/doc.html`
- 健康检查：`http://localhost:18081/api/health`

## 3. Kubernetes 部署、发布与回滚

```bash
# 1. 部署全部清单（含 ConfigMap/Secret/PVC/MySQL/API+HPA/Web/Ingress）
bash scripts/deploy-k8s.sh

# 2. 观察部署状态
kubectl -n agri-order get pods,svc,pvc,ingress,hpa -o wide

# 3. 滚动更新与回滚演练
kubectl -n agri-order set image deployment/api api=agriorder/api:v2
kubectl -n agri-order rollout status deployment/api
kubectl -n agri-order rollout history deployment/api
kubectl -n agri-order rollout undo deployment/api

# 4. HPA 压测扩缩容观察
kubectl -n agri-order port-forward svc/api 18081:8080
bash scripts/load-test.sh 30 20 http://localhost:18081
kubectl -n agri-order get hpa -w
```
