# 数据库设计（database-design）

> 业务主题：贵州山地特色农产品全链路溯源与校园直配联动体系（黔源溯 × 黔鲜校园）

> MySQL 8.0 / utf8mb4 / InnoDB ｜ 共 **15 张表**。
> 老师最低要求 6 张表（用户/主数据/单据/处理记录/状态日志），本方案按完整平台设计，覆盖商品、批次溯源、购物车、地址、订单、支付、配送、评价、通知、对接留痕全链路。
> 交付脚本：`database/schema.sql`、`database/seed.sql`（每表 ≥ 10 条模拟数据），空库可一次执行成功。
> 落地状态：15 张表已全部创建（外键 + 索引 + utf8mb4），种子数据 12 用户 / 12 商品 / 15 溯源批次 / 20 订单（8 种状态全覆盖）。

## 表总览

| 序号 | 表名 | 分类 | 来源/说明 |
| --- | --- | --- | --- |
| 1 | sys_user | 用户表 | 复用溯源平台，角色 ADMIN/MERCHANT/RIDER/STUDENT |
| 2 | product_category | 主数据·品类 | 树形品类，直接复用 |
| 3 | farm_base | 主数据·基地 | 基地，直接复用 |
| 4 | product | 主数据·商品 | 复用并新增 price、stock、销量、上下架 |
| 5 | product_batch | 主数据·溯源批次 | **对接核心**：入库批次 + trace_code |
| 6 | cart_item | 交易·购物车 | 学生加购、数量、选中状态 |
| 7 | user_address | 交易·收货地址 | 多地址、默认地址 |
| 8 | sale_order | 业务单据·订单主表 | 订单号、学生/商户、金额、状态、收货快照 |
| 9 | sale_order_item | 业务单据·订单明细 | 价格快照、数量、**发货批次与溯源码快照** |
| 10 | payment_record | 业务单据·支付流水 | 模拟支付/退款，类型、金额、状态、流水号 |
| 11 | delivery_task | 处理记录·配送任务 | 骑手、任务状态、取送时间 |
| 12 | order_status_log | 状态变更日志 | 原/新状态、操作人、动作、备注 |
| 13 | product_review | 售后·评价 | 签收后评分、评语、图片 |
| 14 | notification | 消息·站内通知 | 订单/缺货/配送通知、已读状态 |
| 15 | trace_query_log | 对接·调用日志 | 溯源调用结果、耗时、错误信息 |

## 各表关键字段

### 1 sys_user（用户表）
id PK；username UQ；password_hash（BCrypt）；real_name；**nickname（平台昵称，评价展示用，可改）**；role（4 种，索引）；phone；org_name；avatar；status；时间戳。

### 2 product_category（品类）
id PK；name；parent_id（树形，0 为根，索引）；sort；icon。

### 3 farm_base（基地）
id PK；base_name；location；area；manager_id FK→sys_user；description。

### 4 product（商品主表）
id PK；category_id FK；product_name；spec；unit；price；stock（可售总库存）；sales_count（销量）；producer_id FK；base_id FK；cover_url；status（上架/下架，索引）；时间戳。

### 5 product_batch（商品溯源批次，对接核心）
id PK；product_id FK；trace_code（17 位，索引）；source_batch_no；inbound_quantity；remain_quantity；produce_date；expire_date；inbound_time；status（正常/售罄/下架）。

### 6 cart_item（购物车）
id PK；student_id FK→sys_user；product_id FK；quantity；selected；时间戳。唯一约束（student_id, product_id）。

### 7 user_address（收货地址）
id PK；student_id FK；receiver_name；receiver_phone；address；is_default；时间戳。

### 8 sale_order（订单主表）
id PK；order_no UQ；student_id FK；merchant_id FK；total_amount；status（状态机，索引）；**delivery_mode（PLATFORM 平台配送 / MERCHANT 商家自配送，备货时写入）**；receiver_name/phone/address（收货快照）；remark；paid_at；finished_at；时间戳。

> `delivery_mode` 决定是否生成 `delivery_task`：`PLATFORM` 生成骑手任务，`MERCHANT` 不生成，由商户自行配送并确认送达。

### 9 sale_order_item（订单明细）
id PK；order_id FK；product_id FK；product_name/price（快照）；quantity；subtotal；product_batch_id FK；trace_code（溯源码快照）。

### 10 payment_record（支付/退款流水）
id PK；pay_no UQ；order_id FK；type（PAY/REFUND，索引）；pay_method（模拟）；amount；status（成功/失败/处理中）；paid_time；remark。

### 11 delivery_task（配送任务）
id PK；order_id UQ FK；rider_id FK；status（PENDING/CLAIMED/DELIVERED/REJECTED，索引）；claim_time；deliver_time；remark。

### 12 order_status_log（状态日志）
id PK；order_id FK；from_status；to_status；operator_id FK；action；remark；created_at。

### 13 product_review（商品评价）
id PK；order_id FK；product_id FK；student_id FK；**anonymous（1=匿名评价，对外隐藏昵称与 student_id）**；score（1-5，索引）；content；image_urls；created_at。

> 匿名评价在公开接口里 `student_name` 固定为「匿名用户」、`student_id` 置空；实名评价显示 `nickname`，昵称为空回落 `real_name`。

### 14 notification（站内通知）
id PK；user_id FK；title；content；biz_type；biz_id；is_read；created_at。

### 15 trace_query_log（溯源对接日志）
id PK；trace_code（索引）；success；cost_ms；error_message；created_at。

## 外键与 E-R 实体关联关系

- product.category_id → product_category；product.producer_id → sys_user；product.base_id → farm_base
- product_batch.product_id → product
- cart_item / user_address → sys_user、product
- sale_order.student_id / merchant_id → sys_user
- sale_order_item.order_id → sale_order；product_id → product；product_batch_id → product_batch
- payment_record / delivery_task / order_status_log → sale_order（delivery_task 一单一任务）
- product_review → sale_order、product、sys_user
- notification → sys_user；trace_query_log 按 trace_code 关联

## 索引与约束原则

- 状态、外键、高频查询字段建索引；order_no、username、pay_no 唯一约束。
- 库存与批次余量更新走条件更新（防超卖）；购物车（学生+商品）唯一约束防重复加购。
- 金额用 DECIMAL，时间用 DATETIME，统一 utf8mb4。

## 落地情况

- [x] 完整字段类型与注释已在 `schema.sql` 落地（15 表、外键、索引、utf8mb4）
- [x] `seed.sql` 模拟数据：12 用户 / 6 基地 / 14 品类 / 12 商品 / 15 溯源批次
      / 20 订单（CREATED 2、PAID 3、STOCKED 2、DELIVERING 2、SIGNED 8、CANCELLED 2、REFUNDED 1）
      / 25 明细 / 19 支付退款流水 / 13 配送任务 / 75 状态日志 / 5 评价 / 43 通知 / 14 溯源调用日志
- [x] 数据一致性：`product.stock = Σ product_batch.remain_quantity`，订单金额 = Σ 明细小计
- [x] 溯源码与溯源平台 `trace_batch.trace_code` 一一对应（跨库不做外键，靠业务约束）
- [x] 核心实体关系与外键依赖已在本文档与课程报告中完成梳理

## 索引与约束落地

| 表 | 唯一约束 | 关键索引 |
| --- | --- | --- |
| sys_user | `username` | `role` |
| product | — | `category_id`、`producer_id`、`status` |
| product_batch | — | `product_id`、`trace_code` |
| cart_item | (`student_id`,`product_id`) | `product_id` |
| sale_order | `order_no` | `student_id`、`merchant_id`、`status`、`created_at` |
| sale_order_item | — | `order_id`、`product_id`、`product_batch_id` |
| payment_record | `pay_no` | `order_id`、`type` |
| delivery_task | `order_id`（一单一任务） | `rider_id`、`status` |
| product_review | (`order_id`,`product_id`) | `product_id`、`student_id` |

## E-R 核心关系简图

```text
sys_user (1) ──< (N) product ──< (N) product_batch (trace_code)
sys_user (1) ──< (N) user_address / cart_item
sys_user (1) ──< (N) sale_order (1) ──< (N) sale_order_item (product_batch_id, trace_code)
                         │
                         ├──< (N) payment_record (PAY / REFUND)
                         ├──  (1) delivery_task (order_id UQ) ──> sys_user (RIDER)
                         ├──< (N) order_status_log
                         └──< (N) product_review
```
