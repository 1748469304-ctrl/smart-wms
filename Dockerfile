# ============================================================
# 智能仓储管理系统 后端镜像（多阶段构建：Maven 打包 → JRE 运行）
# 构建：docker build -t smart-wms/backend ./smart-wms-backend
# ============================================================
# ---------- 阶段一：编译打包 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# 先拷 pom 单独拉依赖，利用 Docker 层缓存与 BuildKit 的 .m2 缓存挂载
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B clean package -DskipTests

# ---------- 阶段二：运行 ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Djava.security.egd=file:/dev/./urandom"
RUN useradd -r -u 1001 wms \
    && mkdir -p /app/upload /app/logs \
    && chown -R wms:wms /app
COPY --from=build --chown=wms:wms /app/target/smart-wms.jar /app/app.jar

USER wms
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1:8080/api/auth/info || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
