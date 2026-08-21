# JX Yuyu University Forum (JX蕴宇高校论坛)

> **Campus Forum + Errand-Running WeChat Mini Program — a full-stack solution.** One codebase ships three deliverables: a user-side mini program, an operations admin console, and a microservice backend. Designed for one-to-one standalone deployment with brand theming support.

**Tech Stack**: Java 21 · Spring Boot 3.5.16 · Spring Cloud Gateway 2025.0.3 · MySQL 8.4 · Redis 7 · uni-app (Vue 3) · BUSL-1.1 License

[中文](README.md) | **English**

---

## Table of Contents

- [Introduction](#introduction)
- [Features](#features)
- [System Architecture](#system-architecture)
- [Tech Stack](#tech-stack)
- [Directory Structure](#directory-structure)
- [Installation & Deployment](#installation--deployment)
- [Usage](#usage)
- [License](#license)
- [Contact](#contact)

---

## Introduction

JX Yuyu University Forum is a full-stack project combining **UGC community + campus errand-running (C2C matching)** for university scenarios. It consists of three major parts:

| Part | Description |
| --- | --- |
| 🧩 User Mini Program `jxfourm_uniopen` | Built with uni-app (Vue 3); one codebase compiles to WeChat Mini Program / H5 / App. Fully custom navigation, design-token theming, zero third-party UI libraries |
| ⚙️ Microservice Backend `yunyucompus` | Spring Cloud Gateway + two business services (core / digital) — a lightweight 3-process microservice architecture on Java 21 + Spring Boot 3.5 |
| 🖥️ Operations Admin Console `art-design-proVue3AdminPC` | Vue 3 + Vite + Element Plus + Pinia; 30+ operations pages covering content moderation, user/campus management, errand operations, points & coupons, RBAC, system config |

The project follows a **one-to-one standalone deployment + source-code sale** business model. The architecture is deliberately **lightweight (runs on a single 4-core / 4GB cloud server), deliverable, and auditably secure**, and it fully integrates the **WeChat Pay V3 real-money pipeline** (payment / refund / merchant transfer).

> This repository is the commercial JX Yuyu University Forum project, licensed under [BUSL-1.1](LICENSE). **Non-production use is free; production/commercial use requires a written commercial license** — see [License](#license).

---

## Features

### Community (UGC)
- **Posts / Comments / Likes / Favorites**: multi-board content with images & rich text; post hot-score recalculated by scheduled jobs
- **Forum Admin Role**: `campus_admin` users can directly "reject" (打回) rule-violating posts from within the mini program (distinct from the `blocked` ban status); authors see the rejection reason and can edit & republish
- **Report Center**: submit reports on posts/comments and track handling progress in real time (report list / submit / detail pages)
- **Follow / Followers / Block**: complete social graph
- **Content-Security Dual Engine**: WeChat `msg_sec_check` / `img_sec_check` text & image safety checks, plus local sensitive-word filtering rules (`content_filter_rule`)
- **Recent Views / Favorites / Search / Hot Rankings**: Redis-backed browsing history and leaderboards

### Campus Errand-Running (C2C Matching)
- **Order Hall**: publish errand orders (pickup / delivery / errand) → runners actively grab orders → pickup → delivery → confirmation, full state machine
- **Runner System**: real-name verification (Tencent Cloud FaceID two-factor) + campus certification dual pipeline; runner personal center (identity card / earnings / ratings)
- **WeChat Pay V3 Real-Money Pipeline**: pay on publish → transfer earnings to runners (merchant transfer) → refunds, with payment callbacks, state machines, scheduled reconciliation (`PaymentReconcileSchedule`) and idempotency/signature-verification protection
- **Platform Service Fee**: transparent fee display at the publisher side (platform fee + actual payable), satisfying WeChat Pay disclosure requirements
- **Review System**: two-way ratings after errand orders complete

### Growth & Operations (digital domain)
- **Points System**: points account + ledger + scheduled expiration jobs; points can be exchanged for coupons
- **Coupons**: template management, issuance, redemption, scheduled expiry
- **Check-in**: daily check-in rewards points
- **Campus Activities**: activity publishing / registration / automatic status progression
- **Notification Center**: in-app notifications + broadcast pushes + WeChat subscribe messages (`SubscribeTemplate` / `UserSubscribeLog`) + WeCom group pushes (with dead-letter queue `NotificationDlq`)
- **Campus Guide / Banner Carousel / QR Config**: unified operation slots

### Operations Admin Console
- RBAC roles (`super_admin / admin / operator / auditor`) + operation-log auditing
- Post / comment / report moderation, content-security rule config, runner certification review, user / campus / college / major management
- Points-coupon campaign operations, subscribe templates, push config, system config (AES-encrypted payment credentials)

### Infrastructure
- Unified gateway entry: static routing / JWT validation / Redis rate limiting / CORS / unified response envelope (`{code, message, data, traceId}`)
- End-to-end `traceId` log tracing; Actuator health checks
- Local file storage (switchable to COS), upload file magic-byte validation

---

## System Architecture

```
WeChat Mini Program (uni-app) ──HTTPS──▶ Nginx (:80/:443, TLS termination)
Admin Console (Vue3)          ──HTTPS──▶ Nginx (serves dist + reverse proxy)
                                              │
                                              ▼
                         Spring Cloud Gateway (:8080, the only public entry)
                          Routing / JWT validation / Redis rate limiting / CORS
                   /wechatapi/*   ┌────┴────┐   /adminapi/*
                                  ▼         ▼
                       core-service(:4501)   digital-service(:4502)
                        users/schools/posts/   admin RBAC/user mgmt/content
                        comments/errand orders/ moderation/points/coupons/
                        payments/transfers/    check-in/activities/notifications/
                        runner cert/reporting  sys config/WeCom push/op logs
                                  ▼         ▼
            Shared infra: MySQL 8.4 (core/digital dual DB) + Redis 7 + storage (local/COS)
```

- **3-process lightweight microservices**: gateway(:8080) + core(:4501) + digital(:4502), ~3.2GB total memory, fits a single 4-core / 4GB server
- **Data boundaries**: core owns `YunYu_compus_core` (users/posts/errands/payments, 20+ tables); digital owns `YunYu_compus_digital` (admins/points/coupons/notifications, 20+ tables). **Single writer per domain; cross-process reads only via the shared database**
- **No Nacos / Docker / MQ**: the gateway uses static routes to fixed ports; event pipelines use Redis + scheduled jobs — leaner for single-machine deployment
- **Production security**: business services listen only on `127.0.0.1`; the gateway is the only external entry; all secrets are injected via environment variables; Nginx handles TLS termination only

---

## Tech Stack

### Backend
| Category | Choice | Version |
| --- | --- | --- |
| Language | Java | 21 (LTS) |
| Framework | Spring Boot | 3.5.16 |
| Gateway | Spring Cloud Gateway (WebFlux reactive) | 2025.0.3 |
| ORM | MyBatis-Plus | 3.5.17 |
| Database | MySQL (dual DB: core / digital) | 8.4+ |
| Cache | Redis (cache / distributed lock / rate limit) | 7.x |
| Auth | JWT (jjwt 0.12.7, shared secret across services) | — |
| Payment | WeChat Pay V3 official SDK (wechatpay-java 0.2.17) | — |
| ID Verification | Tencent Cloud FaceID (2-factor ID check) | 3.1.1435 |
| API Docs | springdoc-openapi + Swagger UI | 2.8.17 |
| Utilities | Hutool / MapStruct / Lombok | — |

### Frontend
| End | Stack |
| --- | --- |
| User Mini Program | uni-app (Vue 3 + Vite) + SCSS design tokens (`$jx-*`) + custom navigation, zero third-party UI libraries |
| Admin Console | Vue 3 + Vite + Element Plus + Pinia + Vue Router |

### Others
| Category | Choice |
| --- | --- |
| Deployment | Bare jars + systemd (Ubuntu/Debian; `deploy/scripts/install.sh` one-click) + Nginx |
| Build | Maven (full compilation; incremental compilation disabled to avoid Lombok/MapStruct annotation misses) |

---

## Directory Structure

```
JX蕴宇高校论坛系统/
├── jxfourm_uniopen/            # User WeChat Mini Program (uni-app Vue3)
│   ├── pages/                  #  28 business pages (home/errand/messages/mine/publish/report/runner-cert etc.)
│   ├── components/             #  Custom components (tab-bar / post-card / hot-list / order-card etc.)
│   ├── api/                    #  25 domain API wrappers (aligned with gateway /wechatapi/** contracts)
│   ├── stores/                 #  Pinia state (user / app)
│   ├── constants/              #  Env vars / business codes / events
│   ├── utils/                  #  Request wrapper / login guard / colored icon library / privacy utils
│   ├── static/                 #  Static assets & iconfont icons
│   └── scripts/                #  Dev scripts (icon generation, etc.)
│
├── yunyucompus/                # Backend microservices (Maven multi-module)
│   ├── gateway-service/        #  Gateway (:8080) routing/auth/rate-limit/CORS
│   ├── core-service/           #  Core domain (:4501) users/posts/comments/errands/payments/reports
│   ├── digital-service/        #  Digital domain (:4502) admins/points/coupons/check-in/activities/notifications/push
│   ├── yunyu-common/           #  Shared lib (R envelope/exception/JWT/storage/security)
│   └── deploy/                 #  Deployment: install.sh / nginx / systemd / .env.example / Windows guide
│
├── art-design-proVue3AdminPC/  # Operations Admin Console (Vue3 + Element Plus)
│
├── sql/                        # Schema + seed data + incremental migrations (migration_0xx)
└── README.md / README_EN.md    # This file (Chinese / English)
```

---

## Installation & Deployment

> Full deployment guide: `yunyucompus/deploy/` (including the [Windows deployment guide](yunyucompus/deploy/WINDOWS_DEPLOY.md)).

### Prerequisites

| Dependency | Version | Notes |
| --- | --- | --- |
| JDK | 21 (LTS) | Required — the project targets Java 21 |
| Maven | 3.9+ | Offline repository supported (`-o` build) |
| MySQL | 8.4+ | Create two databases: `YunYu_compus_core` / `YunYu_compus_digital` |
| Redis | 7.x | Shared by all three services |
| Node.js | 20.19+ | Only needed to build the admin console |
| HBuilderX | latest | Compiles the mini program (uni-app) |
| WeChat DevTools | latest | Mini program preview / upload |

### 1. Initialize the Database

Run the scripts in `sql/` against MySQL in order (schema → seed data → incremental migrations):

```bash
mysql -u root -p < sql/01_schema_core.sql       # core DB schema
mysql -u root -p < sql/01_schema_digital.sql    # digital DB schema
mysql -u root -p < sql/02_seed_digital.sql      # admin/roles/system-config seed data
mysql -u root -p < sql/03_seed_core_boards.sql  # board seed data
# Then apply the sql/migration_0xx_*.sql incremental migrations as needed
```

> A full demo dataset is available under `sql/全量数据库/`.

### 2. Build the Backend

```bash
cd yunyucompus
mvn clean package -DskipTests
# Artifacts: gateway-service/target/*.jar, core-service/target/*.jar, digital-service/target/*.jar
```

### 3. Configure & Run (local development)

```bash
# Each service needs MySQL/Redis connections and the JWT secret (shared across services).
# Defaults are in each service's application.yml; override with environment variables
# in production — secrets MUST be injected via env, never committed.
export JWT_SECRET=your-long-random-secret-at-least-32-chars
export MYSQL_CORE_PASSWORD=xxx
export MYSQL_DIGITAL_PASSWORD=xxx
export WX_APPID=your-mini-program-appid
export WX_SECRET=your-mini-program-secret   # example only — never commit real secrets

java -jar gateway-service/target/gateway-service.jar    # :8080
java -jar core-service/target/core-service.jar          # :4501
java -jar digital-service/target/digital-service.jar    # :4502
```

### 4. Run the Mini Program Frontend

1. Open `jxfourm_uniopen/` in **HBuilderX**;
2. Set `mp-weixin.appid` in `manifest.json` to your WeChat Mini Program AppID;
3. If the gateway address differs, edit `GATEWAY_BASE_URL` in `constants/env.js` (or override at runtime via `uni.setStorageSync('gateway_base_url', ...)`);
4. Run to WeChat DevTools (disable urlCheck during local debugging).

### 5. Run the Admin Console

```bash
cd art-design-proVue3AdminPC
npm install
npm run dev        # local development
npm run build      # production build; serve dist/ via Nginx
```

### 6. Production Deployment (Ubuntu/Debian)

```bash
cd yunyucompus
sudo ./deploy/scripts/install.sh   # one-click: build → create user/dirs → systemd + nginx → start
# Configuration: copy deploy/.env.example to /opt/yunyu-forum/.env and fill in real values
```

Key production rules (see ARCHITECTURE.md §8.8):
- core/digital listen only on `127.0.0.1`; only the gateway :8080 is exposed;
- All secrets (JWT / DB / WeChat / Tencent Cloud) must be injected via environment variables — never commit them in yml files;
- Nginx performs TLS termination and static serving only; reverse-proxy `/wechatapi/**`, `/adminapi/**` and `/uploads/**` to the gateway.

---

## Usage

### User Mini Program
1. **Browse as guest**: feed, boards, hot rankings and search work without login;
2. **Login**: one-tap WeChat authorization (guest-first; no forced login without a token);
3. **Post / comment**: publish text+image posts in boards; like, favorite and follow authors;
4. **Publish errand orders**: post pickup/delivery/errand orders and pay via WeChat Pay V3; runners grab orders in the order hall, fulfill, and both sides rate each other;
5. **Earn points & redeem coupons**: daily check-in earns points; exchange points for coupons;
6. **Report**: submit reports on rule-violating posts/comments and track progress in real time.

### Operations Admin Console
1. **Login**: use the super-admin account seeded by `02_seed_digital.sql` (password change forced on first login);
2. **Content moderation**: posts/comments/reports management, content-security rule config;
3. **Errand operations**: runner certification review, order/review management;
4. **Growth operations**: points rules, coupons, check-in, activities, notification/subscribe templates, banners, campus guide;
5. **System management**: admins & role permissions (RBAC), operation logs, system config.

### API Docs (Swagger UI)
After starting the gateway and business services:
- core-service: `http://<host>:4501/swagger-ui.html`
- digital-service: `http://<host>:4502/swagger-ui.html`

---

## License

This project is **commercial software**, licensed under the [Business Source License 1.1](LICENSE) (BUSL-1.1). Original author: YunYu (蕴宇). Copyright © 2026 JX蕴宇. All rights reserved.

- **Non-production use** (learning, research, demo) is free: you may copy, modify, distribute and use non-production instances;
- **Production, commercial, hosted, or SaaS use requires a separate written commercial license** (the Additional Use Grant of this license is None — no production use rights are granted);
- **Any production/commercial/SaaS use without a commercial license constitutes infringement, and the licensor reserves the right to pursue legal remedies;**
- This license converts to **GPL-2.0-or-later** automatically on **2030-08-07 (Change Date)**. Full terms: [LICENSE](LICENSE).

---

## Contact

📞 **Phone / WeChat: 19870569575 (same as WeChat ID)**

📧 **Email: tearhacker@outlook.com**

> For licensing, partnership, secondary development, or source-code customization, please reach out via the channels above.
