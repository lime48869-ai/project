#!/usr/bin/env bash
# ============================================================
# Kubernetes 部署（minikube / kind / Docker Desktop K8s）
# 前置：镜像已构建并可被集群拉取
#   docker build -f deploy/docker/Dockerfile.api -t agriorder/api:v1 .
#   docker build -f deploy/docker/Dockerfile.web -t agriorder/web:v1 .
# minikube 需先执行：minikube image load agriorder/api:v1 与 web
# ============================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
K8S_DIR="$ROOT_DIR/deploy/k8s"

echo "==> [1/5] 命名空间与配置"
kubectl apply -f "$K8S_DIR/00-namespace.yaml"
kubectl apply -f "$K8S_DIR/01-config.yaml"

echo "==> [2/5] 用 database 目录生成初始化脚本 ConfigMap"
kubectl -n agri-order create configmap order-sql \
  --from-file="$ROOT_DIR/database/schema.sql" \
  --from-file="$ROOT_DIR/database/seed.sql" \
  --dry-run=client -o yaml | kubectl apply -f -

echo "==> [3/5] MySQL"
kubectl apply -f "$K8S_DIR/02-mysql.yaml"

echo "==> [4/5] 后端（含 HPA）与前端"
kubectl apply -f "$K8S_DIR/03-api.yaml"
kubectl apply -f "$K8S_DIR/04-web.yaml"

echo "==> [5/5] Ingress"
kubectl apply -f "$K8S_DIR/05-ingress.yaml"

echo ""
kubectl -n agri-order get pods,svc,hpa,ingress
echo ""
echo "提示："
echo "  echo \"127.0.0.1 order.course.local\" | sudo tee -a /etc/hosts"
echo "  kubectl -n agri-order port-forward svc/web 8081:80"
echo "  发布回滚：kubectl -n agri-order set image deploy/api api=agriorder/api:v2"
echo "            kubectl -n agri-order rollout status deploy/api"
echo "            kubectl -n agri-order rollout undo deploy/api"
