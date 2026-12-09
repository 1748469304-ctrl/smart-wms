#!/bin/bash
# ============================================================
# 智能仓储管理系统 —— 本机生产形态一键部署（无需 Docker / Nginx）
# 形态：前端 dist 静态托管（vite preview，端口 4173）+ 后端 jar（8080）+ 本机 MySQL 8.0
#
# 用法：
#   bash deploy/deploy-local.sh start              # 构建前端、（有 Maven 则）打包后端并启动
#   bash deploy/deploy-local.sh start --skip-build # 复用已有 dist 与 jar，只启动
#   bash deploy/deploy-local.sh stop | restart | status
#
# 说明：
#   - API Key 读取顺序：环境变量 DEEPSEEK_API_KEY → ~/.wms_deepseek_key
#   - AI_PROFILE=ollama bash deploy/deploy-local.sh start  可切换本地模型
#   - 后端以 cloud,prod 两个 Profile 启动，日志级别降为 info
#   - 启动前自动执行核心作业线与通知增量 SQL（需要 mysql 客户端，可重复执行）
#   - 可选变量从当前环境透传给后端：WMS_OMS_CALLBACK_URL、SF_PARTNER_ID、SF_KEY、WMS_MQ_ENABLED
#   - 有 Docker 的机器请改用 docker-compose（--profile app），见 docs/部署手册.md
# ============================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BACKEND_DIR="$ROOT/smart-wms-backend"
FRONTEND_DIR="$ROOT/smart-wms-frontend"
JAR="$BACKEND_DIR/target/smart-wms.jar"
LOG_DIR="$ROOT/logs"
KEY_FILE="$HOME/.wms_deepseek_key"
AI_PROFILE="${AI_PROFILE:-cloud}"
BACKEND_PORT=8080
WEB_PORT=4173
ACTION="${1:-start}"
SKIP_BUILD=0
[ "${2:-}" = "--skip-build" ] && SKIP_BUILD=1

log()  { printf '\033[32m[OK]\033[0m %s\n' "$*"; }
warn() { printf '\033[33m[WARN]\033[0m %s\n' "$*"; }
die()  { printf '\033[31m[ERROR]\033[0m %s\n' "$*" >&2; exit 1; }

port_in_use() { lsof -iTCP:"$1" -sTCP:LISTEN -P 2>/dev/null | grep -q ":$1 "; }
pid_alive()   { [ -f "$1" ] && kill -0 "$(cat "$1")" 2>/dev/null; }
# 以端口监听者为准记录 PID，避免包装进程（pnpm/shell）导致 pid 文件与真实进程不一致
pid_by_port() { lsof -tiTCP:"$1" -sTCP:LISTEN 2>/dev/null | head -1; }

stop_one() {  # $1 名称 $2 端口
    local pidfile="$LOG_DIR/$1.pid" pid
    pid="$(pid_by_port "$2")"
    if [ -n "$pid" ] && pid_alive "$pidfile" && [ "$pid" = "$(cat "$pidfile")" ]; then
        kill "$pid" 2>/dev/null || true
        sleep 2
        kill -0 "$pid" 2>/dev/null && kill -9 "$pid" 2>/dev/null || true
        log "已停止 $1"
    fi
    rm -f "$pidfile"
    # 兜底：仍有其他进程占用端口（非本脚本启动）则提示而不强制杀
    if port_in_use "$2"; then
        warn "端口 $2 仍被其他进程占用：$(lsof -iTCP:"$2" -sTCP:LISTEN -P 2>/dev/null | awk 'NR==2{print $1, $2}')"
    fi
}

do_stop() {
    stop_one frontend "$WEB_PORT"
    stop_one backend "$BACKEND_PORT"
}

do_status() {
    for pair in "backend:$BACKEND_PORT" "frontend:$WEB_PORT"; do
        name="${pair%%:*}"; port="${pair##*:}"
        if pid_alive "$LOG_DIR/$name.pid"; then
            log "${name} 运行中（pid $(cat "$LOG_DIR/$name.pid")，端口 ${port}）"
        elif port_in_use "$port"; then
            warn "${name} 无 pid 记录，但端口 ${port} 被其他进程占用"
        else
            warn "${name} 未运行"
        fi
    done
}

wait_backend() {
    local i code
    for i in $(seq 1 90); do
        if ! pid_alive "$LOG_DIR/backend.pid"; then
            die "后端进程已退出，最近日志：
$(tail -n 30 "$LOG_DIR/backend.log")"
        fi
        code="$(curl -s -o /dev/null -w '%{http_code}' -m 3 "http://127.0.0.1:$BACKEND_PORT/api/auth/info" || true)"
        # 401 = 已启动且鉴权生效；200/500 等任意 HTTP 响应同样说明端口已就绪
        if [ -n "$code" ] && [ "$code" != "000" ]; then
            # 以端口监听者为准回写 PID（java 由 nohup 直接 exec，$! 即其 PID，此处做双重确认）
            echo "$(pid_by_port "$BACKEND_PORT")" > "$LOG_DIR/backend.pid"
            log "后端就绪（HTTP ${code}，耗时 ${i}s）"
            return 0
        fi
        sleep 1
    done
    die "后端 90 秒内未就绪，请查看 $LOG_DIR/backend.log"
}

do_start() {
    mkdir -p "$LOG_DIR"
    command -v java >/dev/null || die "未找到 java，请安装 JDK 17+"
    command -v pnpm >/dev/null || die "未找到 pnpm，请执行 corepack enable"

    # 1. 数据库
    if ! mysqladmin ping -h 127.0.0.1 --silent >/dev/null 2>&1; then
        if command -v brew >/dev/null 2>&1; then
            warn "MySQL 未运行，尝试通过 brew services 启动"
            brew services start mysql@8.0 >/dev/null 2>&1 || brew services start mysql >/dev/null 2>&1 || true
            for i in $(seq 1 30); do
                mysqladmin ping -h 127.0.0.1 --silent >/dev/null 2>&1 && break
                sleep 1
            done
        fi
        mysqladmin ping -h 127.0.0.1 --silent >/dev/null 2>&1 \
            || die "MySQL 不可用。请启动 MySQL，或改用 docker compose up -d mysql"
    fi
    log "MySQL 可连接"

    # 1.1 核心增量升级（2026-12-06 作业线与通知脚本可重复执行）
    #     旧物联网升级脚本不再执行，既有历史表不会删除
    if command -v mysql >/dev/null 2>&1; then
        sql_user="${DB_USER:-wms_user}" sql_pw="${DB_PASSWORD:-wms123456}"
        for f in "$BACKEND_DIR/src/main/resources/sql/upgrade_20261206.sql" \
                 "$BACKEND_DIR/src/main/resources/sql/upgrade_20261206_p4.sql"; do
            [ -f "$f" ] || continue
            if MYSQL_PWD="$sql_pw" mysql -u"$sql_user" -h 127.0.0.1 smart_wms < "$f" 2>>"$LOG_DIR/sql-upgrade.log"; then
                log "已执行增量升级 $(basename "$f")"
            else
                warn "增量升级 $(basename "$f") 执行失败，详见 $LOG_DIR/sql-upgrade.log"
            fi
        done
    else
        warn "未找到 mysql 客户端，跳过增量升级；请手动执行核心 upgrade_20261206 脚本"
    fi

    # 2. 端口检查（不主动杀进程）
    port_in_use "$BACKEND_PORT" && die "端口 $BACKEND_PORT 已被占用，请先执行 stop 或手动结束占用进程"
    port_in_use "$WEB_PORT" && die "端口 $WEB_PORT 已被占用，请先执行 stop 或手动结束占用进程"

    # 3. 构建
    if [ "$SKIP_BUILD" -eq 0 ]; then
        log "构建前端（pnpm build）..."
        (cd "$FRONTEND_DIR" && pnpm install --frozen-lockfile >/dev/null && pnpm build >/dev/null)
        [ -f "$FRONTEND_DIR/dist/index.html" ] || die "前端构建失败：dist/index.html 不存在"
        log "前端构建完成"
        if command -v mvn >/dev/null 2>&1; then
            log "打包后端（mvn package）..."
            (cd "$BACKEND_DIR" && mvn -q -B clean package -DskipTests)
        elif [ -f "$JAR" ]; then
            warn "未检测到 Maven，复用已有 jar（$(date -r "$JAR" '+%Y-%m-%d %H:%M')），源码改动需重新打包"
        else
            die "未检测到 Maven 且无现成 jar，请安装 Maven 3.9+"
        fi
    else
        [ -f "$FRONTEND_DIR/dist/index.html" ] || die "dist 不存在，请去掉 --skip-build"
        [ -f "$JAR" ] || die "jar 不存在，请去掉 --skip-build"
    fi

    # 4. API Key
    if [ -z "${DEEPSEEK_API_KEY:-}" ] && [ -f "$KEY_FILE" ]; then
        DEEPSEEK_API_KEY="$(cat "$KEY_FILE")"
    fi
    if [ "$AI_PROFILE" = "cloud" ] && [ -z "${DEEPSEEK_API_KEY:-}" ]; then
        warn "未设置 DEEPSEEK_API_KEY，AI 助手不可用，其余功能正常"
    fi

    # 5. 启动后端
    DEEPSEEK_API_KEY="${DEEPSEEK_API_KEY:-}" SPRING_PROFILES_ACTIVE="$AI_PROFILE,prod" \
        nohup java -XX:MaxRAMPercentage=75 -jar "$JAR" > "$LOG_DIR/backend.log" 2>&1 &
    echo $! > "$LOG_DIR/backend.pid"
    wait_backend

    # 6. 启动前端静态托管（直接启动 vite 可执行文件，不经 pnpm 包装进程）
    cd "$FRONTEND_DIR"
    nohup ./node_modules/.bin/vite preview --host 127.0.0.1 > "$LOG_DIR/frontend.log" 2>&1 &
    cd "$ROOT"
    for i in $(seq 1 30); do
        if curl -s -o /dev/null -m 2 "http://127.0.0.1:$WEB_PORT/"; then break; fi
        sleep 1
    done
    curl -s -o /dev/null -m 3 "http://127.0.0.1:$WEB_PORT/" || die "前端静态托管未就绪，请查看 $LOG_DIR/frontend.log"
    echo "$(pid_by_port "$WEB_PORT")" > "$LOG_DIR/frontend.pid"
    echo "$(pid_by_port "$BACKEND_PORT")" > "$LOG_DIR/backend.pid"
    log "前端就绪"

    echo ""
    echo "================ 部署完成 ================"
    echo "系统入口:   http://127.0.0.1:$WEB_PORT        （admin / 123456）"
    echo "接口文档:   http://127.0.0.1:$BACKEND_PORT/api/doc.html"
    echo "后端日志:   $LOG_DIR/backend.log"
    echo "前端日志:   $LOG_DIR/frontend.log"
    echo "停止服务:   bash deploy/deploy-local.sh stop"
}

case "$ACTION" in
    start)   do_start ;;
    stop)    do_stop ;;
    restart) do_stop; do_start ;;
    status)  do_status ;;
    *) die "用法: bash deploy/deploy-local.sh {start [--skip-build]|stop|restart|status}" ;;
esac
