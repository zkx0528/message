# syntax=docker/dockerfile:1
# =============================================================================
# 留言审核系统 message-demo —— 生产镜像（多阶段构建）
# Spring Boot 3.2 / Java 17 / MyBatis-Plus / MySQL 8 / Redis / Knife4j
# 构建：docker build -t message-app:1.0.0 .      运行：见 docker-compose.yml
# 原则：1) 镜像不可变、不含密钥与数据 2) 分层缓存友好 3) 运行期最小化 4) 可观测可自愈
# =============================================================================

# ---------- 阶段 1：builder（带 Maven 的 JDK，这层的重量不影响最终镜像） ----------
FROM maven:3.9.9-eclipse-temurin-17 AS builder

# WORKDIR 同时创建目录并设为后续所有指令的当前目录（比 RUN cd 更好：状态会持久）
WORKDIR /build

# 复制国内镜像配置文件到容器maven目录
COPY settings.xml /root/.m2/setting.xml

# ★缓存技巧1：只先拷 pom.xml —— 改一行 Java 代码不会让"依赖已下载"这层失效
COPY pom.xml ./

# ★缓存技巧2：--mount=type=cache 把 ~/.m2 挂成构建缓存而非镜像层
#   效果：下次构建秒过；几百 MB 依赖不会被烤进任何一层（省体积 + 防泄密）
#   -B 批处理（日志干净）  -ntp 不打印下载进度（日志更短）
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

# 依赖就绪后再拷源码（变动频率最高的内容靠近底部）
COPY src ./src

# 打包。测试在 CI 里单独跑，这里 skipTests：构建求快求稳
# 产物：/build/target/message-demo-0.0.1-SNAPSHOT.jar
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp clean package -DskipTests

# ---------- 阶段 2：runtime（干净 JRE 底座，只接住 jar） ----------
FROM eclipse-temurin:17-jre-jammy AS runtime

# 时区与编码：容器默认 UTC，不设会让 LocalDateTime/日志时间差 8 小时
# （JDBC 里还有 serverTimezone=Asia/Shanghai，两边必须一致）
ENV TZ=Asia/Shanghai \
    LANG=C.UTF-8 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Dfile.encoding=UTF-8" \
    APP_HOME=/app

# 用 && 串成一层并在同层清理 apt 缓存（拆两条 RUN 会留下永久无用层）
# curl 是给 HEALTHCHECK 用的 —— JRE 精简镜像默认没有 curl
RUN ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
 && echo "Asia/Shanghai" > /etc/timezone \
 && apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/*

# ★安全：非特权账号（无家目录、无登录 shell）；RCE 时攻击者不是 root
# ★UID/GID 必须固定成 1000：compose 里写的是 user: "1000:1000"。
#   用 useradd -r（系统账号）分到 100~999，与 1000 对不上 →
#   容器以一个"镜像里不存在"的 1000 身份运行，日志目录/临时文件容易写不进去。
RUN groupadd -g 1000 app && useradd -u 1000 -g 1000 -M -d /app -s /usr/sbin/nologin app

WORKDIR ${APP_HOME}

# ★通配符统一改名 app.jar：以后 pom 版本升 0.0.2 也不用改 Dockerfile
#   --chown：文件直接归属 app，否则只有 root 可读，改权限还得再叠一层
COPY --from=builder --chown=app:app /build/target/message-demo-*.jar ${APP_HOME}/app.jar

# 日志目录：容器内不存长期数据（VOLUME 只声明挂载点，真实持久化由 compose 决定）
RUN mkdir -p ${APP_HOME}/logs && chown -R app:app ${APP_HOME}
VOLUME ["${APP_HOME}/logs"]

# 仅"声明"端口（文档作用）；真正对外发布由 compose 的 ports / -p 决定
EXPOSE 8080

# ★非 root 不能绑定 1024 以下端口 —— 应用固定 8080，80/443 交给 nginx 容器
USER app:app

# ★健康检查：区分"进程在"与"能用"。readiness 聚合 DB+Redis，连不上库返回 DOWN
#   --start-period=90s：Spring Boot 启动 + HikariCP 连库需时间，宽限期内失败不计入 retries
HEALTHCHECK --interval=15s --timeout=5s --retries=4 --start-period=90s \
  CMD curl -fsS http://127.0.0.1:8080/actuator/health/readiness || exit 1

# ★PID 1 与优雅停机：shell 形式才能展开 $JAVA_OPTS，但 sh 会成 PID 1 挡住 SIGTERM；
#   sh -c 里用 exec 让 java 接管 PID 1（验证：docker stop 后 ExitCode 应为 143 而不是 137）
# ★末尾 "$@" 与 "app" 不能省：exec 形式 ENTRYPOINT + CMD 组合时，Docker 把 CMD
#   追加成 sh 的【位置参数】。不写 "$@"，CMD 里的 --spring.profiles.active=mysql 只会
#   变成 $0 被丢掉（静默失效）；"app" 是给 $0 占位的哑名。
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar /app/app.jar \"$@\"","app"]

# 默认 profile —— 可被 docker run 末尾参数或 compose 的 command 整体替换
CMD ["--spring.profiles.active=mysql"]