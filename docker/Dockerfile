# =====================================================================
# 旅游微服务全栈镜像：一次构建出所有服务的可执行 jar
#   运行阶段只放 jar，一个镜像跑多个服务（compose 里用 JAR 变量区分）
# =====================================================================
FROM maven:3.8-eclipse-temurin-8 AS build
WORKDIR /build

# 国内构建：阿里云 Maven 源
COPY docker/maven-settings.xml /root/.m2/settings.xml

COPY pom.xml .
COPY trip-common ./trip-common
COPY trip-modules-api ./trip-modules-api
COPY trip-modules ./trip-modules
COPY trip-gateway-9999 ./trip-gateway-9999
COPY trip-website-80 ./trip-website-80
COPY trip-mgr-website-82 ./trip-mgr-website-82
COPY trip-ai-agent-8060 ./trip-ai-agent-8060

# -Pbundle：把两个站点的 webapp 打进 jar，容器里没有磁盘目录可读
RUN mvn -B -q -DskipTests -Pbundle -pl trip-gateway-9999,trip-modules/trip-module-server-user-8010,trip-modules/trip-modules-server-article-8020,trip-modules/trip-module-server-data-8030,trip-modules/trip-modules-server-comment-8040,trip-modules/trip-module-server-search-8050,trip-website-80,trip-mgr-website-82 -am package

RUN mkdir -p /out && \
    cp trip-modules/trip-module-server-user-8010/target/trip-module-server-user-8010-1.0-SNAPSHOT.jar /out/ && \
    cp trip-modules/trip-modules-server-article-8020/target/trip-modules-server-article-8020-1.0-SNAPSHOT.jar /out/ && \
    cp trip-modules/trip-module-server-data-8030/target/trip-module-server-data-8030-1.0-SNAPSHOT.jar /out/ && \
    cp trip-modules/trip-modules-server-comment-8040/target/trip-modules-server-comment-8040-1.0-SNAPSHOT.jar /out/ && \
    cp trip-modules/trip-module-server-search-8050/target/trip-module-server-search-8050-1.0-SNAPSHOT.jar /out/ && \
    cp trip-gateway-9999/target/trip-gateway-9999-1.0-SNAPSHOT.jar /out/ && \
    cp trip-website-80/target/trip-website-80.jar /out/ && \
    cp trip-mgr-website-82/target/trip-mgr-website-82.jar /out/

# ---- 运行阶段 ----
FROM eclipse-temurin:8-jre
WORKDIR /app
COPY --from=build /out /app/

# 上传目录（评论配图等）
RUN mkdir -p /app/uploads/comments

ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms128m -Xmx320m -Dfile.encoding=UTF-8" \
    JAR=trip-gateway-9999-1.0-SNAPSHOT.jar

# JAR 指定跑哪个服务，SERVICE_ARGS 追加启动参数
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/$JAR $SERVICE_ARGS"]
