# 单容器 all-in-one 镜像（演示/答辩用）：MySQL 8 + Redis + Spring Boot jar + Nginx + 前端 dist
# 基于官方 mysql:8.0 镜像（Oracle Linux，已含 MySQL 8.0.x），另装 OpenJDK 17 + Nginx + Redis。
# 构建前先在仓库根目录准备好产物：backend/target/*.jar（mvn -DskipTests package）与 frontend/dist（npm run build）
# 构建（在仓库根目录执行）：
#   docker build -f docker/allinone/Dockerfile -t campus-trade-allinone:latest .
# 运行：
#   docker run -d --name campus-trade -p 80:80 campus-trade-allinone:latest
# 访问：http://localhost
FROM mysql:8.0

ENV TZ=Asia/Shanghai

RUN microdnf install -y --setopt=tsflags=nodocs \
      java-17-openjdk-headless nginx redis \
 && microdnf clean all \
 && rm -rf /var/cache/dnf /var/cache/yum \
 && ln -sf /dev/stdout /var/log/nginx/access.log \
 && ln -sf /dev/stderr /var/log/nginx/error.log \
 && mkdir -p /app/db /var/www/html /data/upload /var/log/campus /var/run/mysqld \
 && chmod 777 /data/upload \
 && chown -R mysql:mysql /var/lib/mysql /var/run/mysqld /var/log/campus

WORKDIR /app

COPY backend/target/campus-trade-0.1.0-SNAPSHOT.jar /app/app.jar
COPY frontend/dist/ /var/www/html/
COPY db/init.sql /app/db/init.sql
COPY docker/allinone/nginx.conf /etc/nginx/nginx.conf
COPY docker/allinone/entrypoint.sh /app/entrypoint.sh
RUN chmod +x /app/entrypoint.sh

EXPOSE 80
# 数据卷（可选挂载）：MySQL 数据目录、上传文件目录
VOLUME ["/var/lib/mysql", "/data/upload"]

ENTRYPOINT ["/app/entrypoint.sh"]
