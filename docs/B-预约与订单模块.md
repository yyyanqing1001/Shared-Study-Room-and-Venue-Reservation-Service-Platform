# B 模块设计文档 —— 预约与订单（reservation + order）

> 负责人：B 同学
> 模块范围：预约创建/修改/取消、订单、模拟支付、退款、状态机、预约日志、并发冲突控制、超时未支付释放
> 说明：本文档基于仓库当前代码结构编写，字段与接口均与 `src/main/java/com/campus/studyroom/{reservation,order}` 下的实体、DTO、Controller、Service 保持一致。

---

## 1. 模块职责

| 能力 | 说明 |
|---|---|
| 预约创建 | 校验时段合法性、检测时间冲突、调用计价、生成预约单，状态 `PENDING_PAY` |
| 预约取消 | 校验归属与状态，按规则计算可退金额，流转到 `CANCELLED`，写预约日志 |
| 订单创建 | 由预约生成订单，金额取预约快照 |
| 模拟支付 | 订单 `PENDING_PAY → PAID`，写支付流水，预约 `PENDING_PAY → PAID` |
| 退款 | 按状态与时间规则生成退款记录，订单 `PAID → REFUNDING → REFUNDED` |
| 超时释放 | 定时任务扫描过期未支付预约，`PENDING_PAY → EXPIRED`，释放时段 |
| 并发控制 | 同一场地同一时段并发预约，后端保证只有一单成功 |

**不负责**：场地信息与价格规则（A）、签到核验（D）、AI 对话编排（C）。本模块只对外提供 Service 能力。

---

## 2. 数据库表

> 表名采用 MyBatis-Plus 的 `@TableName` 显式指定。**注意 `order` 是 SQL 保留字，必须命名为 `orders`，实体需加 `@TableName("orders")`。**

### 2.1 `reservations` —— 预约主表

作用：记录一次场地时段预约，是预约状态机的载体。

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT | PK, 自增 | 主键 |
| `reservation_no` | VARCHAR(32) | UNIQUE, NOT NULL | 预约编号（业务单号） |
| `user_id` | BIGINT | NOT NULL, 索引 | 预约人，关联 `users.id` |
| `venue_id` | BIGINT | NOT NULL, 索引 | 场地，关联 `venues.id` |
| `reservation_date` | DATE | NOT NULL | 预约日期 |
| `start_time` | TIME | NOT NULL | 开始时间 |
| `end_time` | TIME | NOT NULL | 结束时间 |
| `status` | VARCHAR(20) | NOT NULL, 索引 | 预约状态，见 §5 |
| `amount` | DECIMAL(10,2) | NOT NULL | 金额（计价快照） |
| `order_no` | VARCHAR(32) | 可空, 索引 | 关联订单号 |
| `expire_time` | TIMESTAMP | 可空 | 未支付超时时间，定时任务据此释放 |
| `create_time` | TIMESTAMP | NOT NULL | 创建时间 |
| `update_time` | TIMESTAMP | NOT NULL | 更新时间 |

建议索引：
- `uk_reservation_no (reservation_no)` 唯一
- `idx_user_id (user_id)`
- `idx_venue_date (venue_id, reservation_date)` —— 冲突检测主索引
- `idx_status_expire (status, expire_time)` —— 超时释放扫描

### 2.2 `reservation_logs` —— 预约状态日志

作用：记录预约每一次状态变更，供审计与问题排查。

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT | PK | 主键 |
| `reservation_id` | BIGINT | NOT NULL, 索引 | 关联 `reservations.id` |
| `action` | VARCHAR(32) | NOT NULL | 动作：CREATE / PAY / CANCEL / EXPIRE / CHECKIN / COMPLETE |
| `from_status` | VARCHAR(20) | 可空 | 变更前状态 |
| `to_status` | VARCHAR(20) | 可空 | 变更后状态 |
| `operator_id` | BIGINT | 可空 | 操作人（用户/系统） |
| `remark` | VARCHAR(255) | 可空 | 备注 |
| `create_time` | TIMESTAMP | NOT NULL | 创建时间 |

### 2.3 `orders` —— 订单表

作用：一笔预约对应一笔订单，承载支付与退款状态。

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT | PK | 主键 |
| `order_no` | VARCHAR(32) | UNIQUE, NOT NULL | 订单号 |
| `user_id` | BIGINT | NOT NULL, 索引 | 下单用户 |
| `reservation_id` | BIGINT | NOT NULL, 索引 | 关联预约 |
| `amount` | DECIMAL(10,2) | NOT NULL | 订单金额 |
| `status` | VARCHAR(20) | NOT NULL, 索引 | 订单状态，见 §5 |
| `pay_method` | VARCHAR(20) | 可空 | 支付方式（模拟：BALANCE / MOCK） |
| `paid_time` | TIMESTAMP | 可空 | 支付时间 |
| `create_time` | TIMESTAMP | NOT NULL | 创建时间 |
| `update_time` | TIMESTAMP | NOT NULL | 更新时间 |

### 2.4 `payment_records` —— 支付流水

作用：记录每笔模拟支付，支持幂等与对账。

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT | PK | 主键 |
| `order_no` | VARCHAR(32) | NOT NULL, 索引 | 关联订单 |
| `transaction_no` | VARCHAR(64) | UNIQUE | 交易流水号（模拟生成） |
| `amount` | DECIMAL(10,2) | NOT NULL | 支付金额 |
| `pay_method` | VARCHAR(20) | 可空 | 支付方式 |
| `status` | VARCHAR(20) | NOT NULL | SUCCESS / FAILED |
| `paid_time` | TIMESTAMP | 可空 | 支付时间 |
| `create_time` | TIMESTAMP | NOT NULL | 创建时间 |

> 幂等要求：同一 `order_no` 只允许存在一条 SUCCESS 流水，重复支付应直接返回原结果。

### 2.5 `refunds` —— 退款记录

作用：记录取消预约产生的退款。

| 字段 | 类型 | 约束 | 说明 |
|---|---|---|---|
| `id` | BIGINT | PK | 主键 |
| `order_no` | VARCHAR(32) | NOT NULL, 索引 | 关联订单 |
| `refund_no` | VARCHAR(32) | UNIQUE, NOT NULL | 退款单号 |
| `amount` | DECIMAL(10,2) | NOT NULL | 退款金额 |
| `reason` | VARCHAR(255) | 可空 | 退款原因 |
| `status` | VARCHAR(20) | NOT NULL | REFUNDED / REJECTED |
| `refund_time` | TIMESTAMP | 可空 | 退款时间 |
| `create_time` | TIMESTAMP | NOT NULL | 创建时间 |

---

## 3. 对外 REST 接口

> 统一返回结构 `Result<T>{ code, message, data }`（A 负责）。以下路径与现有 Controller 一致。
> **用户身份：`userId` 必须从 JWT/SecurityContext 获取，禁止信任前端传入。**

### 3.1 预约接口 `/api/reservations`

| 方法 | 路径 | 参数 | 返回 | 说明 |
|---|---|---|---|---|
| POST | `/api/reservations` | Body: `CreateReservationDTO` | `Result<ReservationVO>` | 创建预约 |
| DELETE | `/api/reservations/{id}` | Path: `id` | `Result<Void>` | 取消预约 |
| GET | `/api/reservations/{id}` | Path: `id` | `Result<ReservationVO>` | 查询预约详情 |
| GET | `/api/reservations/mine` | 无 | `Result<List<ReservationVO>>` | 我的预约列表 |

`CreateReservationDTO` 参数：

| 参数 | 类型 | 必填 | 校验 |
|---|---|---|---|
| `venueId` | Long | 是 | `@NotNull` |
| `reservationDate` | LocalDate | 是 | `@NotNull`，不早于今天 |
| `startTime` | LocalTime | 是 | `@NotNull`，早于 `endTime` |
| `endTime` | LocalTime | 是 | `@NotNull`，晚于 `startTime`，且总时长 ≤ 上限 |

`ReservationVO` 返回字段：`id, reservationNo, venueId, venueName, reservationDate, startTime, endTime, status, amount`

### 3.2 订单接口 `/api/orders`

| 方法 | 路径 | 参数 | 返回 | 说明 |
|---|---|---|---|---|
| POST | `/api/orders` | Query: `reservationId` | `Result<OrderVO>` | 由预约创建订单 |
| POST | `/api/orders/pay` | Body: `PayDTO` | `Result<OrderVO>` | 模拟支付 |
| POST | `/api/orders/{id}/refund` | Path: `id`，Query: `reason` | `Result<Void>` | 申请退款 |
| GET | `/api/orders/{orderNo}` | Path: `orderNo` | `Result<OrderVO>` | 按订单号查询 |

`PayDTO` 参数：

| 参数 | 类型 | 必填 | 校验 |
|---|---|---|---|
| `orderNo` | String | 是 | `@NotBlank` |
| `payMethod` | String | 否 | 默认 `MOCK` |

`OrderVO` 返回字段：`id, orderNo, venueName, reservationDate, startTime, endTime, amount, status, createTime`

---

## 4. 对外 Service 接口（供 C / D 调用）

> **签名已冻结，禁止随意改动。** C 的 AI 工具、D 的签到核验都依赖以下方法。

### 4.1 `ReservationService`

```java
ReservationVO create(Long userId, CreateReservationDTO dto);
void cancel(Long reservationId, Long userId);
ReservationVO getById(Long reservationId);
List<ReservationVO> listMine(Long userId);
```

### 4.2 `OrderService`

```java
OrderVO createOrder(Long reservationId);
OrderVO pay(PayDTO dto);
void refund(Long orderId, String reason);
OrderVO getByOrderNo(String orderNo);
```

### 4.3 交接清单

| 对象 | 用途 | 说明 |
|---|---|---|
| C（AI 工具） | `queryAvailableSlots` / `queryReservation` / `queryOrder` | 建议改为调用 `reservationService.getById` 与 `orderService.getByOrderNo`；创建预约调 `reservationService.create`，参数 userId 由后端上下文注入 |
| D（签到核验） | 查预约时段/状态 | 调 `reservationService.getById(id)`，用 `reservationDate/startTime/endTime/status` 校验时间窗与是否可签到 |

---

## 5. 状态机

### 预约状态 `ReservationStatus`
```
PENDING_PAY ──支付──> PAID ──签到──> CHECKED_IN ──离场──> COMPLETED
     │                   │
     │取消                │取消
     ▼                   ▼
  CANCELLED           CANCELLED
     ▲
     │超时未支付（定时任务）
  EXPIRED
```
合法流转：
- `PENDING_PAY → PAID / CANCELLED / EXPIRED`
- `PAID → CHECKED_IN / CANCELLED / REFUNDING`
- `CHECKED_IN → COMPLETED`
- 终态：`COMPLETED / CANCELLED / EXPIRED` 不可再变更

### 订单状态 `OrderStatus`
```
PENDING_PAY ──支付──> PAID ──申请退款──> REFUNDING ──退款完成──> REFUNDED
     │
     └──超时/取消──> CLOSED
```

---

## 6. 关键业务规则

1. **时段冲突检测（核心）**
   - 冲突判定：同一 `venue_id`、同一 `reservation_date`，且 `MAX(status) NOT IN (CANCELLED, EXPIRED)`，满足 `start_time < 新end AND end_time > 新start` 即冲突。
   - 后端事务内先查后插；配合条件更新/唯一约束作为最终防线。
2. **并发控制（双防线）**
   - 第一道：Redis 锁（`lock:venue:{venueId}:{date}:{start}-{end}`），防止并发进入检测。
   - 第二道：数据库唯一约束或乐观锁（`version` 字段），防止锁失效时超卖。
3. **计价**：调用 A 的 `PriceService.calculate(venueId, startDateTime, endDateTime)`，金额以 `BigDecimal` 保存，禁止浮点。
4. **金额快照**：订单金额取预约 `amount` 快照，后续价格规则变更不影响历史订单。
5. **支付幂等**：同一订单重复支付返回首次结果，不重复写流水。
6. **超时释放**：`expire_time` 到期且仍 `PENDING_PAY` 的预约 → `EXPIRED`，同时订单 → `CLOSED`。
7. **退款规则**：按距开始时间计算可退比例（如开始前 2 小时可全退，之后不退），写入 `refunds`。

---

## 7. 依赖的其他模块接口

| 提供方 | 接口 | 用途 |
|---|---|---|
| A | `PriceService.calculate(Long venueId, LocalDateTime start, LocalDateTime end) : BigDecimal` | 计价 |
| A | `VenueService.getById(Long id) : Venue` | 校验场地存在/开放 |
| A | `VenueService.getCalendar(Long venueId, String date) : CalendarVO` | 空闲时段（前端日历用，非本模块必需） |

---

## 8. 待确认事项（需与组员对齐）

1. **表名与注解**：`Order` 实体必须加 `@TableName("orders")`（`order` 为保留字），其余实体补 `@TableName`。
2. **依赖与配置**：pom 缺 MyBatis-Plus / Redis / JWT，`application.properties` 无数据源配置——由 A 补齐后才能联调。
3. **用户身份来源**：Controller 当前写死 `1L`，待 A 的 Security 完成后改为从上下文取 userId。
4. **与 A 的接口可用时间**：`PriceService` / `VenueService` 目前为空实现，需确认何时可调。
5. **与 C 的工具签名**：`StudyRoomTools` 三个方法与本人 Service 的映射关系需 C 确认。
6. **与 D 的签到字段**：确认签到核验所需预约字段（时段、状态、预约人）是否足够。
7. **锁方案选型**：Redis 锁为可选（文档技术栈写"Redis 预约锁/缓存"），若环境无 Redis，可先用数据库唯一约束兜底。
