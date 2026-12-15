package com.agriorder.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderDetailVO extends OrderVO {

    private List<OrderItemVO> items = new ArrayList<>();
    private List<StatusLogVO> logs = new ArrayList<>();
    private PaymentVO payment;
    private TaskVO task;
    private Boolean reviewed;
}
