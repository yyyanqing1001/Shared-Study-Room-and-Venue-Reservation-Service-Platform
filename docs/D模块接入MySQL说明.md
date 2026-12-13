# D 模块接入统一数据库的说明（MySQL 8 · stdyroom）

> 结论先放这里：应用能启动、能连库，D 的 SQL 已在真实 MySQL 上跑通（51 个测试全绿）。
> 但 **HTTP 层现在进不去**——A 同学的 `SecurityConfig` 是 `anyRequest().authenticated()`，
> 而 `UserDetailsServiceImpl` 和登录逻辑都还是 TODO，所以 D 的接口一律 401。
> 这不是 D 的代码问题，需要 A 补鉴权，或临时放行 D 的路径。

## 1. 连接配置

统一库是 **MySQL 8**，库名 `stdyroom`（注意拼写），本机 `root/123456`。
配置写在 `src/main/resources/application.properties`，并且支持环境变量覆盖：

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://127.0.0.1:3306/stdyroom?...}
spring.datasource.username=${DB_USER:root}
spring.datasource.password=${DB_PASSWORD:123456}
```

`pom.xml` 新增了 `com.mysql:mysql-connector-j`（runtime），原 PostgreSQL 驱动保留不动。

> 之前按 PostgreSQL 写的建表脚本已经撤掉，现在 D 不交付任何建表 DDL。
> `src/test/resources/db/schema-h2.sql` 只给单元测试用，且已改成与 MySQL 一致的列名。

## 2. 代码与真实表结构的对齐（重要）

统一表比 D 最初假设的精简，代码已经改成"适配表"，而不是让表迁就代码：

| 表 | 真实结构 | 代码怎么处理 |
| --- | --- | --- |
| `reservations` | `start_time` / `end_time` 都是 **datetime**，没有 `reservation_date`、没有 `reservation_no` | 日期由 `start_time` 派生；预约号用 `R%06d` 由 id 生成；跨零点预约按次日处理 |
| `checkin_tokens` | 没有 `used/used_time/record_id`，只有 `status` | `UNUSED/USED/EXPIRED` 三态；防重放仍是 `UPDATE ... WHERE token=? AND status='UNUSED'` 的原子更新 |
| `checkin_records` | 只有 6 列（id/预约/签到/签退/status/created_at），没有 `user_id`、`venue_id`、`stay_minutes` | 用户与场地用 JOIN `reservations` 得到；在场时长由签到/签退时间现算（`resolveStayMinutes()`） |
| `violation_records` | 原本只有 `violation_type/description` | 列名用 `@TableField` 映射；申诉相关列见第 3 节补列 SQL |
| `venue_reviews` | 原本只有 rating/content | 匿名、回复列见第 3 节；用户名用 `username`（表里没有 real_name） |
| `venues` | 是 `address/status(varchar)`，没有 `open_time/close_time/base_price` | 开放时段从 `venue_opening_rules` 取 MIN/MAX，缺省 08:00–22:00 |
| `orders` | 金额列是 `total_amount`，时间列是 `updated_at` | 收入统计改读 `total_amount` |

另外，统计聚合（使用率 / 每日趋势 / 24 小时热力 / 热门时段）已从 SQL 函数改为 **Java 聚合**：
MySQL 与 H2 的日期/时长函数不通用（`TIMESTAMPDIFF`、`TIME()` 等），放 Java 里一套代码两边都能跑，
课程项目的量级完全够用。

## 3. 需要执行的一次性补充（只加列 / 加索引，不改既有字段）

建表由小组统一负责，D 原本不交付 DDL。但统一表里没有"申诉状态"和"评价回复"的存储位，
不加就无法实现需求里的申诉闭环与运营回复。这里是一次性的、非破坏性的补充：

```bash
mysql -u root -p stdyroom < docs/db/d_add_appeal_reply.sql
```

做的事：
- `violation_records` 加 10 列：`penalty / status / appeal_status / appeal_reason / appeal_time /
  appeal_handler_id / appeal_handle_remark / appeal_handle_time / occur_time / updated_at`
- `venue_reviews` 加 4 列：`images / anonymous / reply / reply_time`
- `violation_records` 加唯一索引 `uk_violation_res_type(reservation_id, violation_type)`，
  让"同一预约同类型违规只记一次"在数据库层也成立（定时扫描幂等的前提）

脚本末尾有回滚语句，原有字段一个没动，组员代码不受影响。

## 4. 验证结果

```
mvnw test
Tests run: 51, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

- 原有 44 个用例（H2 + 固定时钟）：并发签到只成功 1 次、重放 409、时间窗、越权、评价门槛、统计聚合
- 新增 `MySqlSmokeTest` 7 个用例，**直连真实 MySQL** 走完整链路：
  生成一次性码 → 签到 → 重放拦截 → 签退（回填时长、状态 COMPLETED）→ 评价（重复评价被拦）→
  违规幂等（唯一索引）→ 申诉 → 运营通过 → 违规置 REVOKED → 统计（使用率/趋势/24 桶/热门时段）
- `src/test/resources/application-mysql.properties` 是这套 MySQL 测试的配置，跑完自动清理测试数据

HTTP 层实测（应用正常启动，Tomcat 8080）：

| 请求 | 结果 | 说明 |
| --- | --- | --- |
| `GET /api/checkin/records` | 401 | 路由存在，被 Security 挡住 |
| `GET /api/stats/overview` | 401 | 同上 |
| `POST /api/users/login` | 200 + `{"code":500,"message":"登录逻辑待实现"}` | 登录接口已放行，但 A 的业务还没写 |

## 5. A 同学这边的阻塞点（D 无法绕过，也不该改他的代码）

1. `UserDetailsServiceImpl.loadUserByUsername` 仍是 `throw new UsernameNotFoundException("TODO...")`，
   所以 HTTP Basic 也无法通过——**任何方式都拿不到认证**。
2. `UserServiceImpl` 的登录/注册也还是 TODO，登录返回 `{"code":500,"message":"登录逻辑待实现"}`。
3. 建议 A 先在 `SecurityConfig` 里临时放行联调路径，等 JWT 做完再收回：

```java
.requestMatchers("/api/users/login", "/api/users/register",
        "/api/checkin/**", "/api/reviews/**", "/api/stats/**").permitAll()
```

> 注意：放行后 D 的 `CurrentUserResolver` 仍能从请求头 `X-User-Id` 取身份，
> 前端已经带这个头，签到的"本人校验"照样生效，不是裸奔。

## 6. 本地跑起来

```bash
# 1) 补列（只需一次）
mysql -u root -p stdyroom < docs/db/d_add_appeal_reply.sql

# 2) 后端
./mvnw spring-boot:run

# 3) 前端
cd studyroom-frontend && npm install && npm run dev
```

数据库账号密码不一样时，用环境变量覆盖，不用改文件：
`DB_URL`、`DB_USER`、`DB_PASSWORD`。
