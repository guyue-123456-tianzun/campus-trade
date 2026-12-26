#!/usr/bin/env bash
# all-in-one 容器入口：MySQL 8 → 首次导入 db/init.sql → Redis 7 → Spring Boot → Nginx（前台主进程）
set -uo pipefail

APP_DB_PASSWORD="${APP_DB_PASSWORD:-123456}"
MYSQL_DATA=/var/lib/mysql
MYSQL_SOCK=/var/run/mysqld/mysqld.sock
INIT_FLAG="$MYSQL_DATA/.campus_trade_initialized"
LOG_DIR=/var/log/campus
APP_LOG="$LOG_DIR/app.log"

log() { printf '[allinone] %s\n' "$*"; }

mkdir -p "$LOG_DIR" /var/run/mysqld /data/upload "$MYSQL_DATA"
chown -R mysql:mysql "$MYSQL_DATA" /var/run/mysqld "$LOG_DIR" || true

# ---------- 1. MySQL 8 ----------
if [ ! -f "$INIT_FLAG" ] && [ ! -d "$MYSQL_DATA/mysql" ]; then
  log "首次启动：初始化 MySQL 数据目录 ..."
  mysqld --initialize-insecure --user=mysql --datadir="$MYSQL_DATA" >> "$LOG_DIR/mysql-init.log" 2>&1 || true
fi

# 容器被 docker stop 后再次 docker start 时，/var/run 下的旧 socket/pid 文件会阻止 mysqld 启动，先清理
rm -f /var/run/mysqld/mysqld.sock /var/run/mysqld/mysqld.sock.lock /var/run/mysqld/mysqld.pid /var/run/redis_6379.pid /var/run/redis.pid

log "启动 MySQL ..."
mysqld --user=mysql --datadir="$MYSQL_DATA" --socket="$MYSQL_SOCK" --pid-file=/var/run/mysqld/mysqld.pid --default-time-zone=+08:00 >> "$LOG_DIR/mysql.log" 2>&1 &
for i in $(seq 1 60); do
  if mysqladmin --socket="$MYSQL_SOCK" ping >/dev/null 2>&1; then break; fi
  sleep 1
done
if ! mysqladmin --socket="$MYSQL_SOCK" ping >/dev/null 2>&1; then
  log "ERROR: MySQL 未能在 60 秒内就绪"; tail -n 30 "$LOG_DIR/mysql.log" 2>/dev/null || true; exit 1
fi

if [ ! -f "$INIT_FLAG" ]; then
  log "导入 db/init.sql（9 表 + 演示数据 + 自检 SQL）..."
  if ! mysql --socket="$MYSQL_SOCK" -uroot --default-character-set=utf8mb4 < /app/db/init.sql > "$LOG_DIR/init-sql.log" 2>&1; then
    log "ERROR: init.sql 导入失败"; tail -n 40 "$LOG_DIR/init-sql.log" 2>/dev/null || true; exit 1
  fi
  # 官方 mysql 镜像默认 skip-name-resolve：TCP 127.0.0.1 不能匹配 root@localhost，需单独建 root@127.0.0.1
  if ! mysql --socket="$MYSQL_SOCK" -uroot -e "ALTER USER 'root'@'localhost' IDENTIFIED WITH caching_sha2_password BY '${APP_DB_PASSWORD}';
      CREATE USER IF NOT EXISTS 'root'@'127.0.0.1' IDENTIFIED WITH caching_sha2_password BY '${APP_DB_PASSWORD}';
      GRANT ALL PRIVILEGES ON *.* TO 'root'@'127.0.0.1' WITH GRANT OPTION;
      FLUSH PRIVILEGES;" >> "$LOG_DIR/init-sql.log" 2>&1; then
    log "WARN: 设置 root 密码未生效（继续）"
  fi
  touch "$INIT_FLAG"
  log "数据库初始化完成（演示账号密码统一 123456）"
else
  log "检测到已初始化的数据目录，跳过 init.sql"
fi

# ---------- 2. Redis 7 ----------
if command -v redis-server >/dev/null 2>&1; then
  log "启动 Redis ..."
  redis-server --daemonize yes --logfile "$LOG_DIR/redis.log" --save "" --appendonly no || log "WARN: Redis 启动失败（继续）"
else
  log "WARN: 未安装 redis-server"
fi

# ---------- 3. Spring Boot 后端 ----------
export SPRING_PROFILES_ACTIVE=dev
export DB_URL='jdbc:mysql://127.0.0.1:3306/campus_trade?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true&rewriteBatchedStatements=true'
export DB_USERNAME=root
export DB_PASSWORD="$APP_DB_PASSWORD"
export REDIS_HOST=127.0.0.1
export REDIS_PORT=6379
export REDIS_PASSWORD=""

log "启动后端（Spring Boot）..."
java -Duser.timezone=Asia/Shanghai -Xms256m -Xmx512m -jar /app/app.jar >> "$APP_LOG" 2>&1 &
for i in $(seq 1 90); do
  if curl -fsS http://127.0.0.1:8080/api/ping >/dev/null 2>&1; then break; fi
  sleep 1
done
if curl -fsS http://127.0.0.1:8080/api/ping >/dev/null 2>&1; then
  log "后端就绪（:8080）"
else
  log "WARN: 后端未能在 90 秒内就绪，请查看 docker logs / $APP_LOG"
fi

# ---------- 4. Nginx（前台主进程） ----------
log "启动 Nginx（:80）..."
exec nginx -g 'daemon off;'
