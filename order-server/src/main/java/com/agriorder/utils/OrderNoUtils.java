package com.agriorder.utils;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 单据号生成：前缀 + yyyyMMddHHmmss + 4 位随机/序列，配合唯一索引保证幂等
 */
@Component
public class OrderNoUtils {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    public String orderNo() {
        return "SO" + LocalDateTime.now().format(FMT) + rand();
    }

    public String payNo(String type) {
        return ("REFUND".equals(type) ? "RF" : "PY") + LocalDateTime.now().format(FMT) + rand();
    }

    private String rand() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
