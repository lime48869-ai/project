-- ============================================================
-- 校园农产品订购与配送平台（agri-order） 数据库建表脚本
-- 数据库：MySQL 8.0   字符集：utf8mb4   共 15 张表
-- 执行：mysql -uroot -p < database/schema.sql
-- 说明：本系统与溯源平台（agri_trace）使用独立数据库，
--       仅通过 17 位溯源码 + HTTP 接口对接，不共享表结构。
-- ============================================================

CREATE DATABASE IF NOT EXISTS `agri_order`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `agri_order`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `trace_query_log`;
DROP TABLE IF EXISTS `notification`;
DROP TABLE IF EXISTS `product_review`;
DROP TABLE IF EXISTS `order_status_log`;
DROP TABLE IF EXISTS `delivery_task`;
DROP TABLE IF EXISTS `payment_record`;
DROP TABLE IF EXISTS `sale_order_item`;
DROP TABLE IF EXISTS `sale_order`;
DROP TABLE IF EXISTS `user_address`;
DROP TABLE IF EXISTS `cart_item`;
DROP TABLE IF EXISTS `product_batch`;
DROP TABLE IF EXISTS `product`;
DROP TABLE IF EXISTS `farm_base`;
DROP TABLE IF EXISTS `product_category`;
DROP TABLE IF EXISTS `sys_user`;

SET FOREIGN_KEY_CHECKS = 1;

-- ------------------------------------------------------------
-- 1. 用户（ADMIN / MERCHANT / RIDER / STUDENT）
-- ------------------------------------------------------------
CREATE TABLE `sys_user`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `username`      VARCHAR(50)  NOT NULL COMMENT '登录名',
    `password_hash` VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
    `real_name`     VARCHAR(50)  DEFAULT NULL COMMENT '姓名',
    `nickname`      VARCHAR(50)  DEFAULT NULL COMMENT '平台昵称，评价展示用；为空时回落真实姓名',
    `role`          VARCHAR(20)  NOT NULL COMMENT 'ADMIN/MERCHANT/RIDER/STUDENT',
    `phone`         VARCHAR(20)  DEFAULT NULL,
    `org_name`      VARCHAR(100) DEFAULT NULL COMMENT '商户名/学院班级',
    `avatar`        VARCHAR(255) DEFAULT NULL,
    `status`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 正常 1 禁用',
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`),
    KEY `idx_user_role` (`role`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='平台用户';

-- ------------------------------------------------------------
-- 2. 商品品类（树形）
-- ------------------------------------------------------------
CREATE TABLE `product_category`
(
    `id`         BIGINT      NOT NULL AUTO_INCREMENT,
    `name`       VARCHAR(50) NOT NULL,
    `parent_id`  BIGINT      NOT NULL DEFAULT 0 COMMENT '父级，0 为根',
    `sort`       INT         NOT NULL DEFAULT 0,
    `icon`       VARCHAR(255) DEFAULT NULL,
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_category_parent` (`parent_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品品类';

-- ------------------------------------------------------------
-- 3. 产地基地
-- ------------------------------------------------------------
CREATE TABLE `farm_base`
(
    `id`          BIGINT        NOT NULL AUTO_INCREMENT,
    `base_name`   VARCHAR(100)  NOT NULL,
    `location`    VARCHAR(255)  NOT NULL,
    `area`        DECIMAL(10, 2) DEFAULT NULL COMMENT '面积（亩）',
    `manager_id`  BIGINT        DEFAULT NULL COMMENT '负责人',
    `description` VARCHAR(500)  DEFAULT NULL,
    `created_at`  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_base_manager` (`manager_id`),
    CONSTRAINT `fk_base_manager` FOREIGN KEY (`manager_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='产地基地';

-- ------------------------------------------------------------
-- 4. 商品（含价格、库存、销量）
-- ------------------------------------------------------------
CREATE TABLE `product`
(
    `id`           BIGINT        NOT NULL AUTO_INCREMENT,
    `category_id`  BIGINT        NOT NULL,
    `product_name` VARCHAR(100)  NOT NULL,
    `spec`         VARCHAR(50)   DEFAULT NULL COMMENT '规格',
    `unit`         VARCHAR(10)   NOT NULL DEFAULT '份',
    `price`        DECIMAL(10, 2) NOT NULL DEFAULT 0 COMMENT '单价（元）',
    `stock`        INT           NOT NULL DEFAULT 0 COMMENT '可售总库存',
    `sales_count`  INT           NOT NULL DEFAULT 0 COMMENT '累计销量',
    `producer_id`  BIGINT        NOT NULL COMMENT '所属商户',
    `base_id`      BIGINT        DEFAULT NULL COMMENT '产地基地',
    `cover_url`    VARCHAR(255)  DEFAULT NULL,
    `description`  VARCHAR(1000) DEFAULT NULL,
    `status`       TINYINT       NOT NULL DEFAULT 0 COMMENT '0 上架 1 下架',
    `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_product_category` (`category_id`),
    KEY `idx_product_merchant` (`producer_id`),
    KEY `idx_product_status` (`status`),
    -- 库存与销量不得为负：即使应用层校验被绕过，数据库也会拒绝
    CONSTRAINT `ck_product_stock` CHECK (`stock` >= 0),
    CONSTRAINT `ck_product_sales` CHECK (`sales_count` >= 0),
    CONSTRAINT `ck_product_price` CHECK (`price` >= 0),
    CONSTRAINT `fk_product_category` FOREIGN KEY (`category_id`) REFERENCES `product_category` (`id`),
    CONSTRAINT `fk_product_merchant` FOREIGN KEY (`producer_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_product_base` FOREIGN KEY (`base_id`) REFERENCES `farm_base` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品';

-- ------------------------------------------------------------
-- 5. 商品溯源批次（对接核心：trace_code）
-- ------------------------------------------------------------
CREATE TABLE `product_batch`
(
    `id`                BIGINT      NOT NULL AUTO_INCREMENT,
    `product_id`        BIGINT      NOT NULL,
    `trace_code`        VARCHAR(40) NOT NULL COMMENT '溯源平台 17 位溯源码',
    `source_batch_no`   VARCHAR(40) DEFAULT NULL COMMENT '溯源批次号（冗余便于核对）',
    `inbound_quantity`  INT         NOT NULL COMMENT '入库数量',
    `remain_quantity`   INT         NOT NULL COMMENT '剩余可售数量',
    `produce_date`      DATE        DEFAULT NULL,
    `expire_date`       DATE        DEFAULT NULL,
    `inbound_time`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `status`            VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT 'PENDING 待核验/NORMAL/SOLD_OUT/OFF',
    PRIMARY KEY (`id`),
    KEY `idx_batch_product` (`product_id`),
    KEY `idx_batch_trace` (`trace_code`),
    -- 批次账本守恒：余量不得为负，也不得超过入库量
    CONSTRAINT `ck_batch_remain` CHECK (`remain_quantity` >= 0
        AND `remain_quantity` <= `inbound_quantity`),
    CONSTRAINT `ck_batch_inbound` CHECK (`inbound_quantity` > 0),
    CONSTRAINT `fk_batch_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品溯源批次';

-- ------------------------------------------------------------
-- 6. 购物车
-- ------------------------------------------------------------
CREATE TABLE `cart_item`
(
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `student_id` BIGINT   NOT NULL,
    `product_id` BIGINT   NOT NULL,
    `quantity`   INT      NOT NULL DEFAULT 1,
    `selected`   TINYINT  NOT NULL DEFAULT 1 COMMENT '1 选中 0 未选中',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cart_student_product` (`student_id`, `product_id`),
    KEY `idx_cart_product` (`product_id`),
    CONSTRAINT `ck_cart_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `fk_cart_student` FOREIGN KEY (`student_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_cart_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='购物车';

-- ------------------------------------------------------------
-- 7. 收货地址
-- ------------------------------------------------------------
CREATE TABLE `user_address`
(
    `id`             BIGINT       NOT NULL AUTO_INCREMENT,
    `student_id`     BIGINT       NOT NULL,
    `receiver_name`  VARCHAR(50)  NOT NULL,
    `receiver_phone` VARCHAR(20)  NOT NULL,
    `address`        VARCHAR(255) NOT NULL COMMENT '校区/楼栋/门牌',
    `is_default`     TINYINT      NOT NULL DEFAULT 0,
    `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_address_student` (`student_id`),
    CONSTRAINT `fk_address_student` FOREIGN KEY (`student_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='收货地址';

-- ------------------------------------------------------------
-- 8. 订单主表
--    status: CREATED/PAID/STOCKED/DELIVERING/SIGNED/CANCELLED/REJECTED/REFUNDED
-- ------------------------------------------------------------
CREATE TABLE `sale_order`
(
    `id`               BIGINT         NOT NULL AUTO_INCREMENT,
    `order_no`         VARCHAR(32)    NOT NULL COMMENT '订单号',
    `student_id`       BIGINT         NOT NULL,
    `merchant_id`      BIGINT         NOT NULL,
    `total_amount`     DECIMAL(10, 2) NOT NULL DEFAULT 0,
    `status`           VARCHAR(20)    NOT NULL DEFAULT 'CREATED',
    `delivery_mode`    VARCHAR(20)    DEFAULT NULL COMMENT '配送方式：PLATFORM 平台配送 / MERCHANT 商家自配送，备货时确定',
    `receiver_name`    VARCHAR(50)    NOT NULL COMMENT '收货人快照',
    `receiver_phone`   VARCHAR(20)    NOT NULL,
    `receiver_address` VARCHAR(255)   NOT NULL,
    `remark`           VARCHAR(500)   DEFAULT NULL,
    `paid_at`          DATETIME       DEFAULT NULL,
    `finished_at`      DATETIME       DEFAULT NULL,
    `created_at`       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`       DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_order_student` (`student_id`),
    KEY `idx_order_merchant` (`merchant_id`),
    KEY `idx_order_status` (`status`),
    KEY `idx_order_created` (`created_at`),
    CONSTRAINT `fk_order_student` FOREIGN KEY (`student_id`) REFERENCES `sys_user` (`id`),
    CONSTRAINT `fk_order_merchant` FOREIGN KEY (`merchant_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单主表';

-- ------------------------------------------------------------
-- 9. 订单明细（价格与溯源码快照）
-- ------------------------------------------------------------
CREATE TABLE `sale_order_item`
(
    `id`               BIGINT         NOT NULL AUTO_INCREMENT,
    `order_id`         BIGINT         NOT NULL,
    `product_id`       BIGINT         NOT NULL,
    `product_name`     VARCHAR(100)   NOT NULL COMMENT '商品名快照',
    `price`            DECIMAL(10, 2) NOT NULL COMMENT '单价快照',
    `quantity`         INT            NOT NULL,
    `subtotal`         DECIMAL(10, 2) NOT NULL,
    `product_batch_id` BIGINT         DEFAULT NULL COMMENT '出库批次',
    `trace_code`       VARCHAR(40)    DEFAULT NULL COMMENT '溯源码快照',
    PRIMARY KEY (`id`),
    KEY `idx_item_order` (`order_id`),
    KEY `idx_item_product` (`product_id`),
    KEY `idx_item_batch` (`product_batch_id`),
    CONSTRAINT `ck_item_quantity` CHECK (`quantity` > 0),
    CONSTRAINT `ck_item_subtotal` CHECK (`subtotal` >= 0),
    CONSTRAINT `fk_item_order` FOREIGN KEY (`order_id`) REFERENCES `sale_order` (`id`),
    CONSTRAINT `fk_item_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`),
    CONSTRAINT `fk_item_batch` FOREIGN KEY (`product_batch_id`) REFERENCES `product_batch` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单明细';

-- ------------------------------------------------------------
-- 10. 支付 / 退款流水
-- ------------------------------------------------------------
CREATE TABLE `payment_record`
(
    `id`         BIGINT         NOT NULL AUTO_INCREMENT,
    `pay_no`     VARCHAR(40)    NOT NULL COMMENT '流水号',
    `order_id`   BIGINT         NOT NULL,
    `type`       VARCHAR(10)    NOT NULL COMMENT 'PAY 支付 / REFUND 退款',
    `pay_method` VARCHAR(20)    NOT NULL DEFAULT 'MOCK' COMMENT '模拟支付',
    `amount`     DECIMAL(10, 2) NOT NULL,
    `status`     VARCHAR(20)    NOT NULL DEFAULT 'SUCCESS' COMMENT 'SUCCESS/FAILED/PROCESSING',
    `paid_time`  DATETIME       DEFAULT NULL,
    `remark`     VARCHAR(255)   DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_pay_no` (`pay_no`),
    KEY `idx_pay_order` (`order_id`),
    KEY `idx_pay_type` (`type`),
    CONSTRAINT `fk_pay_order` FOREIGN KEY (`order_id`) REFERENCES `sale_order` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='支付流水';

-- ------------------------------------------------------------
-- 11. 配送任务（一单一任务）
-- ------------------------------------------------------------
CREATE TABLE `delivery_task`
(
    `id`           BIGINT      NOT NULL AUTO_INCREMENT,
    `order_id`     BIGINT      NOT NULL,
    `rider_id`     BIGINT      DEFAULT NULL COMMENT '接单骑手',
    `status`       VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/CLAIMED/DELIVERED/REJECTED',
    `claim_time`   DATETIME    DEFAULT NULL,
    `deliver_time` DATETIME    DEFAULT NULL,
    `remark`       VARCHAR(255) DEFAULT NULL,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_task_order` (`order_id`),
    KEY `idx_task_rider` (`rider_id`),
    KEY `idx_task_status` (`status`),
    CONSTRAINT `fk_task_order` FOREIGN KEY (`order_id`) REFERENCES `sale_order` (`id`),
    CONSTRAINT `fk_task_rider` FOREIGN KEY (`rider_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='配送任务';

-- ------------------------------------------------------------
-- 12. 订单状态变更日志
-- ------------------------------------------------------------
CREATE TABLE `order_status_log`
(
    `id`          BIGINT      NOT NULL AUTO_INCREMENT,
    `order_id`    BIGINT      NOT NULL,
    `from_status` VARCHAR(20) DEFAULT NULL,
    `to_status`   VARCHAR(20) NOT NULL,
    `operator_id` BIGINT      DEFAULT NULL,
    `action`      VARCHAR(30) NOT NULL COMMENT 'CREATE/PAY/STOCK/CLAIM/SIGN/CANCEL/REJECT/REFUND',
    `remark`      VARCHAR(255) DEFAULT NULL,
    `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_log_order` (`order_id`, `created_at`),
    CONSTRAINT `fk_log_order` FOREIGN KEY (`order_id`) REFERENCES `sale_order` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='订单状态日志';

-- ------------------------------------------------------------
-- 13. 商品评价（签收后可评）
-- ------------------------------------------------------------
CREATE TABLE `product_review`
(
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `order_id`   BIGINT       NOT NULL,
    `product_id` BIGINT       NOT NULL,
    `student_id` BIGINT       NOT NULL,
    `anonymous`  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '1=匿名评价，不对外展示昵称',
    `score`      TINYINT      NOT NULL COMMENT '1-5 星',
    `content`    VARCHAR(500) DEFAULT NULL,
    `image_urls` VARCHAR(1000) DEFAULT NULL,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_order_product` (`order_id`, `product_id`),
    KEY `idx_review_product` (`product_id`),
    KEY `idx_review_student` (`student_id`),
    CONSTRAINT `fk_review_order` FOREIGN KEY (`order_id`) REFERENCES `sale_order` (`id`),
    CONSTRAINT `fk_review_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`),
    CONSTRAINT `fk_review_student` FOREIGN KEY (`student_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='商品评价';

-- ------------------------------------------------------------
-- 14. 站内通知
-- ------------------------------------------------------------
CREATE TABLE `notification`
(
    `id`         BIGINT       NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT       NOT NULL,
    `title`      VARCHAR(100) NOT NULL,
    `content`    VARCHAR(500) DEFAULT NULL,
    `biz_type`   VARCHAR(30)  DEFAULT NULL COMMENT 'ORDER/STOCK/DELIVERY/SYSTEM',
    `biz_id`     BIGINT       DEFAULT NULL,
    `is_read`    TINYINT      NOT NULL DEFAULT 0,
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_notify_user` (`user_id`, `is_read`),
    CONSTRAINT `fk_notify_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='站内通知';

-- ------------------------------------------------------------
-- 15. 溯源对接调用日志
-- ------------------------------------------------------------
CREATE TABLE `trace_query_log`
(
    `id`            BIGINT       NOT NULL AUTO_INCREMENT,
    `trace_code`    VARCHAR(40)  NOT NULL,
    `success`       TINYINT      NOT NULL DEFAULT 1,
    `cost_ms`       INT          NOT NULL DEFAULT 0,
    `error_message` VARCHAR(255) DEFAULT NULL,
    `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_trace_code` (`trace_code`),
    KEY `idx_trace_time` (`created_at`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='溯源调用日志';
