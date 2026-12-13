# 同学D 交付说明：签到与现场使用 + 评价与运营分析 + 全部前端

> 本文件只描述 D 负责的模块，组员代码一行未改（只在 `pom.xml` 里**新增**了依赖，`application.properties` 里**新增**了注释形式的配置模板）。

## 1. 交付范围

| 模块 | 内容 |
| --- | --- |
| 签到与现场使用 | 一次性二维码生成（ZXing）、到场签到、离场签退、超时/爽约/迟到违规、违规申诉与处理、定时扫描 |
| 评价与运营分析 | 完成预约后才可评价、唯一约束防重复、评价列表/汇总/撤回/运营回复；按场地 / 日期 / 小时聚合使用率与热门时段 |
| 前端 | Vue3 + TS + Vite + Element Plus + Pinia + ECharts 全部页面（13 个视图 + 布局 + 7 个 API 模块） |

## 2. 数据库（4 张表：由小组统一建，D 模块只调用）

> 建库建表由小组统一负责，D 模块**不交付任何 DDL 脚本**。
> 下面这张表是 D 的代码实际读写的表与它依赖的约束，供统一建表时对照。

| 表 | 作用 | 代码依赖的约束 |
| --- | --- | --- |
| `checkin_tokens` | 一次性签到凭证，二维码内容 = 随机 token | `token` 唯一；`used` 布尔位（原子消费靠它） |
| `checkin_records` | 签到 / 签退记录，一次预约一行 | `reservation_id` 唯一（数据库层杜绝重复签到） |
| `violation_records` | 超时 / 爽约 / 迟到 / 滥用 + 申诉状态 | `(reservation_id, type)` 唯一（同类型违规只记一次） |
| `venue_reviews` | 场地评价 | `reservation_id` 唯一 + `rating` 限制 1~5 |

代码用到的列（缺列会直接报错，务必对齐）：

- `checkin_tokens`：`id, reservation_id, token, expire_time, used, used_time, record_id, create_time`
- `checkin_records`：`id, reservation_id, user_id, venue_id, token, checkin_time, checkout_time, stay_minutes, checkin_result, checkout_result, source, create_time, update_time`
- `violation_records`：`id, user_id, reservation_id, type, reason, penalty, status, appeal_status, appeal_reason, appeal_time, appeal_handle_by, appeal_handle_remark, appeal_handle_time, occur_time, create_time, update_time`
- `venue_reviews`：`id, user_id, venue_id, reservation_id, rating, content, images, anonymous, reply, reply_time, create_time`

D 模块只读的其他表列：`reservations(id, reservation_no, user_id, venue_id, reservation_date, start_time, end_time, status, amount, create_time, update_time)`、
`venues(id, name, open_time, close_time, status)`、`users(id, username, real_name, role)`、`orders(id, amount, status)`。

表里没有外键也不影响 D 模块运行：业务校验在代码里做，唯一约束是最后一道防线，
如果统一建表时某个唯一约束没法加，请告知，我把对应的兜底断言放宽（但并发保护会弱一层）。

## 3. 接口清单

### 签到 `/api/checkin`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/token` | 生成一次性签到码 + PNG 二维码（base64 data URL）。body `{reservationId}` |
| POST | `/` | 到场签到。body `{token, source: QR\|MANUAL\|CHECKER}` |
| POST | `/checkout` | 离场签退。body `{token}` 或 `{reservationId}` |
| GET | `/records` | 我的签到记录（最近 50 条） |
| GET | `/violations` | 违规分页；普通用户强制只看自己，运营/核验可看全部 |
| POST | `/violations/{id}/appeal` | 提交申诉 `{reason}` |
| POST | `/violations/{id}/handle` | 处理申诉（运营/核验）`{approved, remark}`，通过则违规置 `REVOKED` |
| POST | `/violation` | 人工登记违规（运营/核验） |
| POST | `/scan` | 手动触发超时/爽约扫描（演示用） |

### 评价 `/api/reviews`

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/` | 提交评价 `{reservationId, venueId, rating, content, images, anonymous}` |
| GET | `/?venueId&rating&pageNum&pageSize` | 场地评价分页（匿名评价自动脱敏） |
| GET | `/mine` | 我发表的评价 |
| GET | `/reviewable` | 待评价：已完成且未评价的预约 |
| GET | `/summary?venueId` | 平均分 + 1~5 星分布 |
| POST | `/{id}/reply` | 运营回复 |
| DELETE | `/{id}` | 撤回自己的评价 |

### 运营统计 `/api/stats`

`/overview`、`/venue-usage`、`/daily-trend`、`/hourly-heat`、`/hot-slots`、`/dashboard`
（全部支持 `from` / `to`，默认最近 30 天；`/dashboard` 一次返回五块数据供 ECharts 用）

## 4. 关键业务规则

**签到时间窗**
- 最早可提前 `early-minutes`（默认 30）分钟签到，晚于预约结束时间拒绝签到
- 预约开始后 `late-grace-minutes`（默认 15）分钟之后签到 → 记 `LATE` 违规
- 预约开始后 `no-show-grace-minutes`（默认 15）分钟仍未签到 → 定时任务记 `NO_SHOW`，预约置 `EXPIRED` 释放场地
- 预约结束后 `overdue-grace-minutes`（默认 30）分钟仍未签退 → 定时任务自动签退 + 记 `OVERTIME`

**防重放三道防线（技术难点 1）**
1. 二维码内容只是 `SecureRandom(24字节)` 的 Base64URL 随机串，**不含预约 ID**
2. 消费用条件更新：`UPDATE checkin_tokens SET used = TRUE WHERE token = ? AND used = FALSE`，
   只有影响行数 = 1 的那次成功，其余并发请求直接回滚 → 天然防重放
3. `checkin_records.reservation_id` 唯一约束兜底，并发重复签到在数据库层被拦下

**违规状态机**
`EFFECTIVE` →（用户申诉）→ `PENDING` →（运营处理）→ `APPROVED`（违规置 `REVOKED`）/ `REJECTED`
申诉与处理都用「带前置状态的条件更新」，并发下不会出现既通过又驳回。

**评价门槛（技术难点 2）**
- 必须是自己 **COMPLETED** 的预约，且预约场地与评价场地一致
- 完成后 7 天内可评价
- 预检 `countByReservation` + 数据库 `UNIQUE(reservation_id)` 双层防重复

**统计口径**
- 只统计真正占用过场地的预约：`PAID / CHECKED_IN / COMPLETED`
- 使用率 = 预约总分钟 /（每日营业分钟 × 天数），上限 100%
- 小时聚合把每笔预约投影到 24 个小时桶，跨小时的预约会拆到多个小时；边界（如 12:00 结束）不算占用
- 没有数据的日期 / 小时补 0，保证前端折线不断档

## 5. 测试

`mvnw test` 共 **44 个用例**（H2 内存库 + 固定时钟，不依赖本机数据库）：

| 测试类 | 用例 | 覆盖 |
| --- | --- | --- |
| `CheckinServiceTest` | 14 | 二维码不含预约ID、正常签到、**重复扫码拦截**、**20 线程并发签到只成功 1 次**、非本人、提前签到、过期码、重复生成作废旧码、签退、重复签退、超时违规、迟到违规、我的记录 |
| `ViolationAppealTest` | 9 | 爽约扫描、已签到不误判、超时未签退自动签退、**扫描幂等**、申诉→通过、申诉→驳回、跨用户申诉拦截、重复申诉拦截、列表越权隔离 |
| `ReviewServiceTest` | 10 | 完成才可评、未完成拒绝、重复评价、**10 线程并发重复提交只存 1 条**、非本人、场地不一致、待评价列表、匿名脱敏、评分汇总、撤回权限 |
| `StatsServiceTest` | 6 | 场地使用率数值、日期补 0、24 小时桶拆分、热门时段排序、概览、看板默认 30 天 |
| `CheckinApiTest` | 4 | 接口层：URL 映射、`X-User-Id` 识别当前用户、JSON 结构、409 业务码 |

## 6. 前端页面

| 路由 | 页面 | 说明 |
| --- | --- | --- |
| `/login` `/register` | 登录 / 注册 | Element Plus 表单校验，兼容返回 token 或不返回 token 的登录接口 |
| `/venues` | 场地预约 | 关键词/类型/人数筛选 + 卡片列表 + 分页 |
| `/venues/:id/calendar` | 场地日历 | 日期选择 + 时段网格，**点起始再点结束选出连续时段**（技术难点 3），带场地评分与评价 |
| `/reservations/new` | 新建预约 | 时段时长校验（≤4h）+ 计价试算 + 创建预约与订单 |
| `/reservations/mine` | 我的预约 | 按状态给出支付 / 生成签到码（二维码 + 倒计时）/ 签退 / 评价入口 |
| `/orders/:orderNo` | 订单详情 | 模拟支付、退款申请 |
| `/checkin` | 扫码签到页 | 摄像头扫码（BarcodeDetector）+ 手输码、生成二维码、签退、我的签到记录 |
| `/violations` | 违规与申诉 | 我的违规列表 + 申诉弹窗 + 申诉进度 |
| `/reviews` | 评价中心 | 待评价 / 我的评价，星级 + 文字 + 匿名 |
| `/admin` | 运营后台 | 指标卡 + 手动扫描 + 四个 Tab |
| `/admin` → 统计分析 | ECharts | 场地使用率条形图、每日趋势柱线组合、24 小时热门柱状、热门时段 Top10 + 明细表 |
| `/admin` → 违规处理 | 违规处理 | 全部违规、筛选、处理申诉、触发扫描 |
| `/admin` → 场地维护 / 规则与计价 | 场地维护 / 规则与计价 | 场地只读视图 + 评分、开放规则只读视图 + 计价试算（调真实接口） |
| `/agent` | AI 预约助手 | 对话气泡、快捷提问、工具调用展示，对接 `/api/agent/chat` |

## 7. 运行步骤

> 建库建表由小组统一负责，这里**不包含任何建表步骤**，只说明“表已就绪后怎么跑起来”。

```bash
# 1. 配置数据源（application.properties 里取消注释，或直接给环境变量）
export SPRING_DATASOURCE_URL=jdbc:postgresql://127.0.0.1:5432/studyroom
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=你的密码

# 2. 后端（Java 21）
./mvnw spring-boot:run

# 3. 前端（Node 18+），vite 已把 /api 代理到 8080
cd studyroom-frontend && npm install && npm run dev
```

本机已验证：`./mvnw test` 44 个用例全绿（测试用 H2 内存库自带建表，`src/test/resources/db/schema-h2.sql`
只服务于测试，不参与部署）；`npm run build`（含 `vue-tsc` 类型检查）通过。

注意：如果统一建表时列名用了别的写法（比如驼峰列名），需要把 `application.properties` 里的
`mybatis-plus.configuration.map-underscore-to-camel-case` 关掉，并告诉我，我调 Mapper 的列映射。

## 8. 与组员的接口约定（联调前需要他们补齐的部分）

1. **A 同学（登录/鉴权）**：`/api/users/login` 目前返回 `UserVO`，没有 `token` 字段。
   前端已做兼容：返回 `token` / `accessToken` 就用，没有则落 `dev-<id>` 占位并靠 `X-User-Id` 请求头识别用户。
   A 接入 JWT 后建议在登录返回体里加 `token`，并把 `JwtAuthenticationFilter` 的 principal 设成用户名或用户 id
   （`CurrentUserResolver` 两种都能解析）。届时前端 `request.ts` 里 `X-User-Id` 那段可以删掉。
2. **B 同学（场地/预约/订单）**：本模块只读 `reservations` / `venues` / `orders` / `users`，
   通过 `CrossModuleQuery`（JdbcTemplate，只读 + 带前置状态的条件更新），
   不改他的 Mapper / Service / 表结构。需要他保证：
   - 预约状态用 `PENDING_PAY / PAID / CHECKED_IN / COMPLETED / CANCELLED / EXPIRED`
   - `reservations` 表有 `update_time` 字段（我在 `PAID → CHECKED_IN`、`CHECKED_IN → COMPLETED` 时会更新它）
3. **C 同学（AI 助手）**：`/api/agent/chat` 返回 `{conversationId, reply, usedTools}` 即可，前端已按这个结构渲染。
4. **运营/核验身份**：D 模块的运营接口用 `CurrentUserResolver.requireStaff()` 判断，
   优先看 Security 里的 `ROLE_OPERATOR` / `ROLE_CHECKER`，其次查 `users.role`。

## 9. 已知边界

- 摄像头扫码依赖浏览器 `BarcodeDetector`（Chrome/Edge 支持，Firefox 不支持，会自动降级为手输码）
- 签到没有做地理位置校验（课程未要求真实定位）
- 评价暂不支持图片上传，`images` 字段留作逗号分隔的 URL 列表
- 运营端的场地/规则「增删改」接口属于场地模块，前端只做了只读视图 + 计价试算
- 支付为模拟支付，不对接真实渠道（与项目文档「可用模拟方式演示」一致）

## 10. 界面风格与功能入口

整套前端按 DJI 的设计语言重做（设计基线：`design-md/dji/DESIGN.md`）：

- **画布**：纯白底，分区用 `#f7f9fa` 软灰与 1px `#e8e8e8` 细线，不用阴影、不用彩色卡片
- **唯一动作色**：`#0070d5`，所有按钮都是 pill（`border-radius: 9999px`）；次要动作是 1px 墨色描边
- **文字**：Open Sans（缺失时回落系统字体），标题 `-0.03em` 紧字距，墨色三档 `#262626 / #595959 / #8c8c8c`
- **点缀**：小号橙色 `#be4e04` 分类小标（页头 eyebrow、场地类型、角色标签），橙不用于按钮
- **形状**：照片瓦片与卡片一律方角，只有按钮、时段选项卡（8px）、标签（4px）是圆的
- **结构**：顶部 64px 白导航 + 炭黑 `#272727` 页脚；沉默的公告条在最上方

实现位置：

| 内容 | 文件 |
| --- | --- |
| 设计令牌 + Element Plus 覆盖 | `studyroom-frontend/src/assets/main.css` |
| 顶部导航 / 公告条 / 页脚 | `studyroom-frontend/src/layout/MainLayout.vue` |
| 四组功能入口注册表 | `studyroom-frontend/src/config/modules.ts` |
| 个人中心 · 功能入口页 | `studyroom-frontend/src/views/account/ProfileView.vue` |
| ECharts DJI 主题 | `studyroom-frontend/src/views/admin/StatsChart.vue`（`registerTheme('dji')`） |

**给组员的约定**：页面只 import `src/api/*.ts` 里的函数，不直接写 URL。
后端改路径或字段时，只改对应 api 文件；`src/config/modules.ts` 里同步一下 `endpoints`，
导航和「个人中心 → 功能入口」的卡片会自动跟着更新。
接口归属与逐个接口对照见 `docs/前端功能入口与接口对照.md`。
