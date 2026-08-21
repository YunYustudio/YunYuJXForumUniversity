#!/usr/bin/env bash
# ============================================================
# JX 蕴宇高校论坛 —— 部署脚本（Ubuntu / Debian，需 root 运行）
# 流程：检查依赖 → 编译 → 建用户/目录 → 放 jar/.env → systemd + nginx → 启动
# 用法： sudo ./install.sh
# 环境变量：
#   SKIP_BUILD=1  跳过编译（已有 jar 时使用）
#   SKIP_SECURE_PROMPT=1  跳过密钥交互提示（CI 场景）
# ============================================================
set -euo pipefail

# 防御：清除可能由本机/CI 注入的 SERVER_PORT / SERVER__PORT（relaxed binding 下优先级高于 yml，
# 若被设为 0 会导致服务以随机端口启动，网关全线 500）。systemd 单元已显式传 --server.port 兜底。
unset SERVER_PORT SERVER__PORT 2>/dev/null || true

APP_USER="yunyu"
APP_HOME="/opt/yunyu-forum"
LOG_DIR="/var/log/yunyu-forum"
# 脚本位于 deploy/scripts/，仓库根在两级之上
PROJECT_ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
JAVA_BIN="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}/bin/java"

echo "============================================================"
echo "  JX 蕴宇高校论坛 —— 部署脚本"
echo "  仓库根: $PROJECT_ROOT"
echo "============================================================"

# ---------- [1/7] 检查 Java 21 ----------
echo "==> [1/7] 检查 Java 21"
if [ ! -x "$JAVA_BIN" ]; then
  # 尝试从 PATH 查找
  if command -v java &>/dev/null; then
    JAVA_BIN="$(command -v java)"
    echo "    使用 PATH 中的 java: $JAVA_BIN"
  else
    echo "    [ERROR] 未找到 java，请先安装 OpenJDK 21："
    echo "      apt-get update && apt-get install -y openjdk-21-jdk"
    exit 1
  fi
fi
JAVA_VER=$("$JAVA_BIN" -version 2>&1 | head -1 | awk -F '"' '{print $2}')
echo "    Java 版本: $JAVA_VER"
case "$JAVA_VER" in
  21.*) echo "    OK" ;;
  *)    echo "    [WARN] 推荐 Java 21，当前为 $JAVA_VER，可能不兼容" ;;
esac

# ---------- [2/7] 检查 Maven ----------
echo "==> [2/7] 检查 Maven"
MVN_BIN=""
if [ -x "$PROJECT_ROOT/mvnw" ]; then
  MVN_BIN="$PROJECT_ROOT/mvnw"
elif [ -x "$PROJECT_ROOT/.mvn/wrapper/maven-wrapper.jar" ]; then
  MVN_BIN="$PROJECT_ROOT/mvnw"
elif command -v mvn &>/dev/null; then
  MVN_BIN="mvn"
else
  echo "    [ERROR] 未找到 Maven，请安装："
  echo "      apt-get install -y maven"
  exit 1
fi
echo "    Maven: $MVN_BIN"

# ---------- [3/7] 编译 ----------
echo "==> [3/7] 编译（跳过: SKIP_BUILD=1）"
if [ "${SKIP_BUILD:-0}" != "1" ]; then
  ( cd "$PROJECT_ROOT" && "$MVN_BIN" -q clean package -DskipTests )
  echo "    编译完成"
else
  echo "    跳过编译"
fi

# 验证 jar 存在
for svc in gateway-service core-service digital-service; do
  if [ ! -f "$PROJECT_ROOT/$svc/target/$svc.jar" ]; then
    echo "    [ERROR] $svc.jar 不存在，请去掉 SKIP_BUILD=1 重新执行"
    exit 1
  fi
done

# ---------- [4/7] 创建运行用户与目录 ----------
echo "==> [4/7] 创建运行用户与目录"
id "$APP_USER" &>/dev/null || useradd -r -s /usr/sbin/nologin "$APP_USER"
mkdir -p "$APP_HOME" "$APP_HOME/uploads" "$LOG_DIR"
chown -R "$APP_USER":"$APP_USER" "$APP_HOME" "$LOG_DIR"

# ---------- [5/7] 部署 jar 与 .env ----------
echo "==> [5/7] 部署 jar 与配置"
for svc in gateway-service core-service digital-service; do
  cp -f "$PROJECT_ROOT/$svc/target/$svc.jar" "$APP_HOME/"
done

# .env 文件
ENV_SOURCE="$PROJECT_ROOT/deploy/.env.example"
if [ ! -f "$ENV_SOURCE" ]; then
  echo "    [ERROR] .env.example 不存在于 $ENV_SOURCE"
  exit 1
fi

if [ ! -f "$APP_HOME/.env" ]; then
  cp -f "$ENV_SOURCE" "$APP_HOME/.env"
  chmod 600 "$APP_HOME/.env"
  chown "$APP_USER":"$APP_USER" "$APP_HOME/.env"
  echo "    已创建 $APP_HOME/.env（从 .env.example 复制）"

  if [ "${SKIP_SECURE_PROMPT:-0}" != "1" ]; then
    echo ""
    echo "    !!! 安全提示 !!!"
    echo "    .env 中包含默认占位密钥，上线前必须修改以下项："
    echo "      JWT_SECRET          — JWT 签名密钥（≥32 字符随机串）"
    echo "      INTERNAL_TOKEN      — 服务间调用令牌"
    echo "      MYSQL_*_PASSWORD    — 数据库密码"
    echo "      WX_MOCK_LOGIN       — 必须设为 false"
    echo "      WX_PAY_MOCK         — 必须设为 false"
    echo "      IDENTITY_MOCK_ENABLED — 必须设为 false"
    echo ""
    read -p "    是否现在编辑 .env？(y/N) " -r
    if [[ $REPLY =~ ^[Yy]$ ]]; then
      ${EDITOR:-nano} "$APP_HOME/.env"
    else
      echo "    跳过编辑。请务必在启动前修改默认密钥！"
    fi
  fi
else
  echo "    $APP_HOME/.env 已存在，跳过复制"
fi

# 上传目录（core-service 静态资源处理器直出）
mkdir -p "$APP_HOME/uploads"
chown "$APP_USER":"$APP_USER" "$APP_HOME/uploads"

chown -R "$APP_USER":"$APP_USER" "$APP_HOME"

# ---------- [6/7] 安装 systemd 单元 ----------
echo "==> [6/7] 安装 systemd 单元"
for svc in gateway-service core-service digital-service; do
  cp -f "$PROJECT_ROOT/deploy/systemd/$svc.service" /etc/systemd/system/
done
systemctl daemon-reload
for svc in gateway-service core-service digital-service; do
  systemctl enable "$svc"
done

# ---------- [7/7] 安装 Nginx 配置 ----------
echo "==> [7/7] 安装 Nginx 配置"
if ! command -v nginx &>/dev/null; then
  echo "    [WARN] Nginx 未安装，正在安装..."
  apt-get update -qq && apt-get install -y -qq nginx
fi
cp -f "$PROJECT_ROOT/deploy/nginx/yunyu-forum.conf" /etc/nginx/conf.d/
nginx -t
systemctl reload nginx || systemctl restart nginx

# ---------- 等待健康检查就绪 ----------
wait_for_health() {
  local port="$1" svc="$2" tries=30 i=1
  echo "    等待 $svc (:$port) 健康检查就绪..."
  while [ "$i" -le "$tries" ]; do
    if curl -fs --max-time 3 "http://127.0.0.1:$port/actuator/health" >/dev/null 2>&1; then
      echo "    $svc 就绪"
      return 0
    fi
    i=$((i + 1))
    sleep 2
  done
  echo "    [WARN] $svc 在 $((tries * 2))s 内未返回健康，继续部署（请排查 $LOG_DIR/$svc.err.log）"
}

# ---------- 启动服务 ----------
echo ""
echo "==> 启动服务（core/digital 先启动，gateway 最后）"
systemctl start core-service digital-service
wait_for_health 4501 core-service
wait_for_health 4502 digital-service
systemctl start gateway-service
wait_for_health 8080 gateway-service

# ---------- 状态检查 ----------
echo ""
echo "============================================================"
echo "  部署完成"
echo "============================================================"
echo ""
systemctl status --no-pager core-service digital-service gateway-service 2>/dev/null | grep -E "Active:|●" || true
echo ""
echo "  健康检查: curl -k https://localhost/actuator/health"
echo "  日志目录: $LOG_DIR"
echo "  应用目录: $APP_HOME"
echo ""
echo "  !!! 上线前检查清单 !!!"
echo "  [ ] .env 中所有 change-me 密钥已替换为真实值"
echo "  [ ] WX_MOCK_LOGIN / WX_PAY_MOCK / IDENTITY_MOCK_ENABLED 已设为 false"
echo "  [ ] 种子管理员 admin / operator 已通过 PUT /adminapi/password 改密"
echo "  [ ] nginx 配置中的 server_name 已替换为实际域名"
echo "  [ ] SSL 证书路径已替换为实际路径"
