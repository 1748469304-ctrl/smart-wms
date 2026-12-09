#!/bin/bash
# ============================================================
# 智能仓储管理系统 —— 一键启动（后端 + 前端 + AI 助手页）
# 用法：
#   启动全部服务:   bash start-all.sh
#   更新 API Key:   bash start-all.sh --update-key
# 说明：
#   - API Key 存放于 ~/.wms_deepseek_key（权限 600，不进任何 git 仓库）
#   - 服务已运行时自动跳过，不会重复启动
#   - 服务就绪后自动用默认浏览器打开 AI 助手页
# ============================================================

set -u

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$SCRIPT_DIR/smart-wms-backend"
FRONTEND_DIR="$SCRIPT_DIR/smart-wms-frontend"
KEY_FILE="$HOME/.wms_deepseek_key"
BACKEND_LOG="/tmp/smart-wms.log"
FRONTEND_LOG="/tmp/smart-wms-frontend.log"
AI_URL="http://localhost:5173/ai/chat"
HEALTH_URL="http://localhost:8080/api/auth/login"

# ---------- 更新 Key ----------
if [ "${1:-}" = "--update-key" ]; then
  echo -n "请输入新的 DeepSeek API Key (sk-开头): "
  read -r key
  if [ -z "$key" ]; then echo "输入为空，已取消"; exit 1; fi
  umask 077
  echo -n "$key" > "$KEY_FILE"
  chmod 600 "$KEY_FILE"
  echo "✅ Key 已更新，重启后端后生效。"
  echo "   当前后端正在运行，如需立即生效：先停掉 8080 进程，再重新运行本脚本。"
  exit 0
fi

echo "================ 智能仓储管理系统 一键启动 ================"

# ---------- 1. 读取 API Key ----------
if [ ! -f "$KEY_FILE" ]; then
  echo "⚠️  未找到 API Key 文件（$KEY_FILE）"
  echo -n "请输入 DeepSeek API Key (sk-开头): "
  read -r key
  if [ -z "$key" ]; then echo "输入为空，已取消"; exit 1; fi
  umask 077
  echo -n "$key" > "$KEY_FILE"
  chmod 600 "$KEY_FILE"
  echo "✅ Key 已保存到 $KEY_FILE"
fi
DEEPSEEK_API_KEY="$(cat "$KEY_FILE")"
echo "🔑 API Key: $(echo "$DEEPSEEK_API_KEY" | sed 's/\(sk-....\).*/\1****/')"

# ---------- 2. 启动后端 (8080) ----------
if lsof -iTCP:8080 -sTCP:LISTEN -P 2>/dev/null | grep -q 8080; then
  echo "✅ 后端已在运行（端口 8080），跳过启动"
else
  echo "⏳ 启动后端 smart-wms.jar ..."
  (cd "$BACKEND_DIR" && DEEPSEEK_API_KEY="$DEEPSEEK_API_KEY" nohup java -jar target/smart-wms.jar > "$BACKEND_LOG" 2>&1 &)
  echo "   日志: $BACKEND_LOG"
fi

# ---------- 3. 启动前端 (5173) ----------
if lsof -iTCP:5173 -sTCP:LISTEN -P 2>/dev/null | grep -q 5173; then
  echo "✅ 前端已在运行（端口 5173），跳过启动"
else
  echo "⏳ 启动前端 Vite dev server ..."
  (cd "$FRONTEND_DIR" && nohup npm run dev > "$FRONTEND_LOG" 2>&1 &)
  echo "   日志: $FRONTEND_LOG"
fi

# ---------- 4. 等待服务就绪 ----------
echo "⏳ 等待服务启动就绪（最多 60 秒）..."
for i in $(seq 1 60); do
  BACK_OK=0; FRONT_OK=0
  lsof -iTCP:8080 -sTCP:LISTEN -P 2>/dev/null | grep -q 8080 && BACK_OK=1
  lsof -iTCP:5173 -sTCP:LISTEN -P 2>/dev/null | grep -q 5173 && FRONT_OK=1
  if [ "$BACK_OK" -eq 1 ] && [ "$FRONT_OK" -eq 1 ]; then
    echo "✅ 前后端端口均已就绪（等待 ${i} 秒）"
    break
  fi
  sleep 1
done

# 后端健康检查（能响应登录接口即视为已启动，未登录返回 401/500 均属正常）
HEALTH=$(curl -s -m 5 -X POST "$HEALTH_URL" -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}' 2>/dev/null | head -c 200)
if echo "$HEALTH" | grep -q '"code"'; then
  echo "✅ 后端接口健康（登录接口可响应）"
else
  echo "⚠️  后端未正常响应，请查看日志: $BACKEND_LOG"
fi

# ---------- 5. 打开 AI 助手页 ----------
echo "🌐 正在打开 AI 助手页: $AI_URL"
sleep 2   # 给 Vite 首次编译留时间
open "$AI_URL" 2>/dev/null || echo "⚠️  未能自动打开浏览器，请手动访问 $AI_URL"

echo ""
echo "================ 启动完成 ================"
echo "系统首页:    http://localhost:5173            （账号 admin / 密码 123456）"
echo "AI 助手页:   http://localhost:5173/ai/chat"
echo "后端日志:    $BACKEND_LOG"
echo "前端日志:    $FRONTEND_LOG"
echo "停止全部服务: lsof -ti:8080 -ti:5173 | xargs kill"
