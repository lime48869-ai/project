package com.agriorder.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 溯源来源信息（跨系统聚合结果），available=false 表示降级
 */
@Data
public class SourceVO {

    private boolean available;
    private String traceCode;
    private String message;
    /** NOT_FOUND 溯源码不存在 / UNAVAILABLE 溯源服务不可用 */
    private String errorType;
    private long costMs;
    private boolean cached;
    /** true 表示下单前摘要视图（脱敏溯源码，不含个人操作人/运单号） */
    private boolean previewOnly;

    private String batchNo;
    private String productName;
    private String spec;
    private String categoryName;
    private String coverUrl;
    private String description;
    private String baseName;
    private String baseLocation;
    private String producerOrg;
    private LocalDate produceDate;
    private BigDecimal quantity;
    private String unit;
    private String currentStage;
    private String currentStageName;
    private String status;
    private String statusName;

    private List<RecordItem> records = new ArrayList<>();
    private List<InspectionItem> inspections = new ArrayList<>();
    private List<LogisticsItem> logistics = new ArrayList<>();

    @Data
    public static class RecordItem {
        private String stageType;
        private String stageName;
        private String title;
        private String content;
        private String operatorName;
        private String recordTime;
        private String location;
        private String imageUrls;
    }

    @Data
    public static class InspectionItem {
        private String inspectItem;
        private String result;
        private String resultName;
        private String inspectorName;
        private String inspectDate;
        private String remark;
    }

    @Data
    public static class LogisticsItem {
        private String carrier;
        private String trackingNo;
        private String fromLocation;
        private String toLocation;
        private String shipTime;
        private String receiveTime;
        private String statusName;
    }
}
