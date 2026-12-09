# ============================================================
# 智能仓储管理系统 前端镜像（多阶段构建：pnpm build → Nginx 托管）
# 构建上下文为项目根目录（需要同时访问 smart-wms-frontend/ 与 deploy/nginx.conf）：
#   docker build -f smart-wms-frontend/Dockerfile -t smart-wms/web .
# ============================================================
# ---------- 阶段一：构建静态资源 ----------
FROM node:22-alpine AS build
WORKDIR /app
RUN corepack enable && corepack prepare pnpm@9.15.9 --activate

COPY smart-wms-frontend/package.json smart-wms-frontend/pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile

COPY smart-wms-frontend/ ./
RUN pnpm build

# ---------- 阶段二：Nginx 托管 + /api 反向代理 ----------
FROM nginx:1.27-alpine
RUN rm -rf /usr/share/nginx/html/*
COPY deploy/nginx.conf /etc/nginx/nginx.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
