package com.agriorder.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class OrderVO {

    private Long id;
    private String orderNo;
    private Long studentId;
    private String studentName;
    private Long merchantId;
    private String merchantName;
    private BigDecimal totalAmount;
    private String status;
    private String statusName;
    /** PLATFORM 平台配送 / MERCHANT 商家自配送 */
    private String deliveryMode;
    private String deliveryModeName;
    private Integer itemCount;
    private String receiverName;
    private String receiverPhone;
    /** 脱敏时为 null，需显式返回该字段，前端据此提示「由骑手获取」 */
    @JsonInclude(JsonInclude.Include.ALWAYS)
    private String receiverAddress;
    /** 收货信息是否已对当前视角脱敏 */
    private Boolean receiverMasked;
    private String remark;
    private LocalDateTime paidAt;
    private LocalDateTime finishedAt;
    private LocalDateTime createdAt;
    /** 当前角色可执行的动作：pay/cancel/stock/claim/sign/reject/review */
    private java.util.List<String> actions;
}
