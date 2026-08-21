# JX 蕴宇高校论坛 —— Windows 服务器部署操作手册

> 适用环境：Windows 10/11 / Windows Server 2016+（本机作为服务器部署）
> 目标：把 `gateway-service`、`core-service`、`digital-service` 三个 jar 部署到本机，
> 小程序与管理后台通过网关 `8080` 端口访问。

---

## 1. 部署架构总览

本项目是 Maven 多模块微服务，打包后产生 4 个 jar，其中 **3 个是可运行服务，1 个是公共库**：

| jar 文件 | 角色 | 监听端口 | 是否部署 |
|---|---|---|---|
| `gateway-service.jar` | 网关（唯一入口：路由/鉴权/限流） | **8080** | ✅ |
| `core-service.jar` | 核心域（用户/帖子/学校/板块/跑腿/文件上传） | 4501 | ✅ |
| `digital-service.jar` | 数字域（积分/券/签到/活动/通知/二维码配置） | 4502 | ✅ |
| `yunyu-common-1.0.0-SNAPSHOT.jar` | 公共代码库（被上面三个依赖） | — | ❌ 无需部署 |

> ⚠️ `deploy/sql/` 目录是空的，**建库建表脚本实际位于仓库根目录的 `sql/` 文件夹**，请以那里为准。

请求链路：

```
小程序 / 管理后台
   ↓ http(s)://你的IP:8080
Gateway（8080）  ← 唯一对外入口
   ├── core-service（4501，仅本机回环 127.0.0.1）
   └── digital-service（4502，仅本机回环 127.0.0.1）
```

生产 profile 下 core/digital 都只监听 `127.0.0.1`，外部只能访问网关 8080 —— 这是刻意设计，不要改。

---

## 2. 前置环境准备

### 2.1 JDK 21（必需，项目要求 Java 21）

1. 下载：https://adoptium.net/temurin/releases/?version=21 （选 Windows x64 MSI）
2. 安装后配置环境变量：
   - 新建系统变量 `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-21.x.x\`
   - `Path` 追加 `%JAVA_HOME%\bin`
3. 验证：

```bat
java -version
:: 应显示 java version "21.x.x"
```

### 2.2 MySQL 8.x

1. 安装 MySQL 8（Community Server），记住 root 密码
2. 验证：

```bat
mysql -uroot -p
```

### 2.3 Redis

Windows 官方无安装包，推荐任选其一：
- **Docker Desktop**（推荐）：`docker run -d --name redis -p 6379:6379 redis:7`
- 或下载 tporadowski/redis 的 Windows 版 zip，运行 `redis-server.exe`（默认端口 6379）

验证：

```bat
redis-cli ping
:: 返回 PONG 即正常
```

### 2.4 Maven（仅重新打包时需要）

项目没有自带 `mvnw` 可执行脚本（只有 wrapper 配置），需要手动安装 Maven 3.9+：
1. 下载：https://maven.apache.org/download.cgi （apache-maven-3.9.x-bin.zip）
2. 解压到 `C:\apache-maven-3.9.x`，`Path` 追加 `C:\apache-maven-3.9.x\bin`
3. 验证：

```bat
mvn -version
```

> 💡 如果你直接用 IDE（IntelliJ IDEA）打包，可以跳过 Maven 安装。

---

## 3. 初始化数据库

建库建表脚本在**仓库根目录 `sql/`** 文件夹，脚本自带 `CREATE DATABASE` + `USE`，直接执行即可。

### 3.1 创建两个业务库（基础 Schema + 种子数据）

用 root 登录 MySQL 后，按顺序执行：

```bat
mysql -uroot -p < sql\01_schema_core.sql
mysql -uroot -p < sql\01_schema_digital.sql
mysql -uroot -p < sql\02_seed_digital.sql
mysql -uroot -p < sql\03_seed_core_boards.sql
mysql -uroot -p < sql\06_seed_content_filter_rules.sql
mysql -uroot -p < sql\07_sys_config_payment_credentials.sql
mysql -uroot -p < sql\08_sys_config_errand_settings.sql
mysql -uroot -p < sql\09_sys_config_refund_notify_url.sql
```

> 如果这些脚本在 Windows 下执行报编码错误，在 mysql 客户端里先执行 `SET NAMES utf8mb4;` 再 source 导入：
> ```sql
> SET NAMES utf8mb4;
> SOURCE D:/你的路径/sql/01_schema_core.sql;
> ```

### 3.2 增量迁移脚本（按需执行）

`sql/` 下还有一批 `migration_xxx` 和日期命名脚本（如 `20260819_recent_view_redis.sql`、
`migration_001_admin_must_change_password.sql` 等），**按文件名数字/日期从小到大全部执行一遍**，保证表结构与最新代码一致：

```bat
for /R sql %%f in (migration_*.sql) do mysql -uroot -p < "%%f"
for /R sql %%f in (2026*.sql) do mysql -uroot -p < "%%f"
```

> 执行完后确认两个库都存在：`SHOW DATABASES;` 应看到 `YunYu_compus_core` 与 `YunYu_compus_digital`。

### 3.3 创建业务数据库账号（可选但推荐）

不要用 root 跑服务，建专用账号：

```sql
CREATE USER 'yunyu_core'@'localhost' IDENTIFIED BY '你的核心库密码';
GRANT ALL PRIVILEGES ON YunYu_compus_core.* TO 'yunyu_core'@'localhost';

CREATE USER 'yunyu_digital'@'localhost' IDENTIFIED BY '你的数字库密码';
GRANT ALL PRIVILEGES ON YunYu_compus_digital.* TO 'yunyu_digital'@'localhost';

FLUSH PRIVILEGES;
```

---

## 4. 打包构建

### 4.1 方式一：命令行 Maven（推荐，可复现）

在 `yunyucompus` 目录执行：

```bat
cd yunyucompus
mvn clean package -DskipTests
```

产物在各自模块的 `target/` 下：
- `yunyucompus\gateway-service\target\gateway-service.jar`
- `yunyucompus\core-service\target\core-service.jar`
- `yunyucompus\digital-service\target\digital-service.jar`

> `*.jar.original` 是瘦 jar（不内嵌依赖），部署用不带 `.original` 的 fat jar。

### 4.2 方式二：IntelliJ IDEA

右侧 Maven 面板 → 根项目（yunyucompus）→ `Lifecycle` → 双击 `clean`、`package`
（可勾选跳过测试）。产物同上。

### 4.3 直接用已有 jar

如果你已经打包好（target 下已有三个 jar），跳过本节。

---

## 5. 准备部署目录与配置

### 5.1 建目录

```bat
mkdir D:\yunyu-forum
mkdir D:\yunyu-forum\uploads
```

把三个 jar 复制进去：

```bat
copy yunyucompus\gateway-service\target\gateway-service.jar D:\yunyu-forum\
copy yunyucompus\core-service\target\core-service.jar   D:\yunyu-forum\
copy yunyucompus\digital-service\target\digital-service.jar D:\yunyu-forum\
```

### 5.2 创建环境变量配置

Windows 没有 systemd 的 EnvironmentFile 机制，建议**写一个 `setenv.bat` 统一配置**
（每次启动前先调用它）。参考内容（务必替换成你的真实值）：

```bat
@echo off
rem ===== JX 蕴宇论坛 环境变量（按需修改）=====
set JWT_SECRET=请换成一长串随机字符至少32位
set INTERNAL_TOKEN=请换成一个随机内部令牌

rem ---- MySQL ----
set MYSQL_HOST=127.0.0.1
set MYSQL_PORT=3306
set MYSQL_CORE_DB=YunYu_compus_core
set MYSQL_CORE_USER=yunyu_core
set MYSQL_CORE_PASSWORD=你的核心库密码
set MYSQL_DIGITAL_DB=YunYu_compus_digital
set MYSQL_DIGITAL_USER=yunyu_digital
set MYSQL_DIGITAL_PASSWORD=你的数字库密码

rem ---- Redis ----
set REDIS_HOST=127.0.0.1
set REDIS_PORT=6379
set REDIS_PASSWORD=
set REDIS_DATABASE=0

rem ---- 文件上传 ----
set FILE_STORAGE_TYPE=local
set FILE_STORAGE_PATH=D:\yunyu-forum\uploads
set FILE_STORAGE_URL=/uploads

rem ---- 微信（上线前必须填真实值；纯内网联调可先用 mock）----
set WX_APPID=
set WX_SECRET=
set WX_MOCK_LOGIN=true
set WX_PAY_MOCK=true
set IDENTITY_MOCK_ENABLED=true
```

> 端口相关：网关固定 8080，core 4501，digital 4502。如被占用可在启动命令加
> `--server.port=xxxx` 覆盖（见第 6 节）。

---

## 6. 启动服务（顺序：core → digital → gateway）

**启动顺序有讲究**：先起两个业务服务，最后起网关，否则网关启动时转发目标不可达会刷错。

### 6.1 方式一：三个控制台窗口（简单，推荐先跑通）

**窗口 1 —— core-service（4501）：**

```bat
cd /d D:\yunyu-forum
call setenv.bat
java -jar core-service.jar --spring.profiles.active=prod --server.port=4501
```

**窗口 2 —— digital-service（4502）：**

```bat
cd /d D:\yunyu-forum
call setenv.bat
java -jar digital-service.jar --spring.profiles.active=prod --server.port=4502
```

**窗口 3 —— gateway-service（8080，最后启动）：**

```bat
cd /d D:\yunyu-forum
call setenv.bat
java -jar gateway-service.jar --spring.profiles.active=prod --server.port=8080
```

> 💡 若只想先内网联调、不想开 mock 检查，可把 profile 换成 `dev`：
> `--spring.profiles.active=dev`（dev 默认开 mock 登录/支付，无需真实微信凭证）。
> 但**正式上线必须用 prod** 并按第 7 节核对。

### 6.2 方式二：编写三个启动脚本（日常运维用）

把上面的命令分别存为 `start-core.bat`、`start-digital.bat`、`start-gateway.bat`，启动时依次双击
（或用一个 `start-all.bat`）：

```bat
@echo off
start "core" cmd /k "cd /d D:\yunyu-forum && call setenv.bat && java -jar core-service.jar --spring.profiles.active=prod --server.port=4501"
timeout /t 10
start "digital" cmd /k "cd /d D:\yunyu-forum && call setenv.bat && java -jar digital-service.jar --spring.profiles.active=prod --server.port=4502"
timeout /t 10
start "gateway" cmd /k "cd /d D:\yunyu-forum && call setenv.bat && java -jar gateway-service.jar --spring.profiles.active=prod --server.port=8080"
```

### 6.3 查看日志

服务日志默认输出到控制台；prod 下也会写文件（core/digital 的 `application-prod.yml`
默认写 `/var/log/yunyu-forum/`，Windows 没有该目录会报错）。**建议加参数改日志路径**：

```bat
java -jar core-service.jar --spring.profiles.active=prod --server.port=4501 --logging.file.name=D:/yunyu-forum/logs/core.log
```

> 或者更简单：在 `setenv.bat` 里加 `set LOG_DIR=D:\yunyu-forum\logs`，并先 `mkdir D:\yunyu-forum\logs`。

---

## 7. 验证部署是否成功

### 7.1 健康检查

```bat
curl http://127.0.0.1:8080/actuator/health
```

期望返回（含 redis、db 状态）：

```json
{"status":"UP", ...}
```

三个服务都 UP 后再分别验证：

```bat
curl http://127.0.0.1:4501/actuator/health   :: core
curl http://127.0.0.1:4502/actuator/health   :: digital
```

### 7.2 走网关验证业务接口

```bat
:: 首页轮播图（游客可访问）
curl http://127.0.0.1:8080/wechatapi/banner

:: 公开配置
curl http://127.0.0.1:8080/wechatapi/config

:: 论坛通知群二维码（按学校/校区）
curl "http://127.0.0.1:8080/wechatapi/qr-config?type=forum_group&schoolId=2&campusId=1"
```

返回 `"code":"SUCCESS"` 即链路全通。

### 7.3 小程序与管理后台连接

- **小程序（微信开发者工具）**：`jxfourm_uniopen/constants/env.js` 里的
  `GATEWAY_BASE_URL` 改为 `http://你的服务器IP:8080`（真机必须配 https + 合法域名白名单）。
- **管理后台（art-design-proVue3AdminPC）**：`.env` 或 vite 配置里的代理/接口地址指向
  `http://你的服务器IP:8080`。

---

## 8.（可选）注册为 Windows 服务开机自启

用 [NSSM](https://nssm.cc/)（Non-Sucking Service Manager）把三个 jar 注册为系统服务：

```bat
:: 下载 nssm 解压后，在 nssm 目录执行：
nssm install YunYuCore "C:\Program Files\Eclipse Adoptium\jdk-21.x.x\bin\java.exe" -jar D:\yunyu-forum\core-service.jar --spring.profiles.active=prod --server.port=4501
nssm set YunYuCore AppDirectory D:\yunyu-forum
nssm set YunYuCore AppEnvironmentExtra JWT_SECRET=xxx INTERNAL_TOKEN=xxx MYSQL_CORE_PASSWORD=xxx ...
nssm start YunYuCore

:: digital / gateway 同理，注意 gateway 最后启动
nssm install YunYuDigital "...\java.exe" -jar D:\yunyu-forum\digital-service.jar --spring.profiles.active=prod --server.port=4502
nssm install YunYuGateway "...\java.exe" -jar D:\yunyu-forum\gateway-service.jar --spring.profiles.active=prod --server.port=8080
```

> NSSM 的 `AppEnvironmentExtra` 对应 `.env` 的全部变量；服务设置为"自动"即可开机自启。

---

## 9. 常见问题排查

| 现象 | 原因与解决 |
|---|---|
| 8080 端口被占用 | `netstat -ano \| findstr :8080` 查 PID → 任务管理器结束；或在启动命令加 `--server.port=8090` |
| core/digital 起不来，报数据库连接失败 | 核对 `setenv.bat` 的 MYSQL_* 是否与第 3.3 节建的账号密码一致；MySQL 是否已启动 |
| 启动报 Redis 连接失败 | 确认 redis-server 已启动且 `REDIS_HOST/PORT` 正确；无密码留空即可 |
| prod 下健康检查 redis DOWN | 检查 Redis 密码是否为空字符串（`set REDIS_PASSWORD=` 不能带空格） |
| 管理后台登录报"密码错误" | 首次登录用种子账号，执行过 `migration_001_admin_must_change_password.sql` 后需先改密 |
| 图片上传后无法访问 | 确认 `FILE_STORAGE_PATH` 指向的目录存在且有写权限；`FILE_STORAGE_URL=/uploads` 保持默认 |
| 小程序请求 404 / No static resource | 请求路径必须以 `/wechatapi` 开头（网关路由前缀），例如 `/wechatapi/qr-config` |
| 网关 500 / 服务不可达 | 确认 core、digital 已先启动且健康；网关最后启动 |
| 中文乱码 | 控制台执行 `chcp 65001`；SQL 导入前 `SET NAMES utf8mb4;` |
| 想从外部（手机/其他电脑）访问 | 网关 8080 默认监听 0.0.0.0，防火墙放行 8080 入站即可；core/digital 只监听 127.0.0.1 属正常 |

---

## 10. 上线前检查清单

- [ ] `JWT_SECRET`、`INTERNAL_TOKEN` 已替换为随机长字符串（≥32 位）
- [ ] MySQL 业务账号密码已替换，未使用 root
- [ ] `WX_MOCK_LOGIN`、`WX_PAY_MOCK`、`IDENTITY_MOCK_ENABLED` 已设为 false
- [ ] `WX_APPID` / `WX_SECRET` 已填真实小程序凭证
- [ ] 微信支付相关配置（若启用支付）已填真实商户号与证书路径
- [ ] 腾讯云实名核验（若启用）已填 `TENCENT_SECRET_ID` / `TENCENT_SECRET_KEY`，`IDENTITY_PROVIDER=tencent_cloud`
- [ ] 生产使用 `--spring.profiles.active=prod`（dev 只用于内网联调）
- [ ] 防火墙已放行 8080；如需 https，建议在网关前加 Nginx（参考 `deploy/nginx/yunyu-forum.conf`，把 systemd 环境变量改成 NSSM 或手动 set 即可）
- [ ] 上传目录已建且可写
- [ ] 三服务启动顺序正确，`/actuator/health` 全部 UP


