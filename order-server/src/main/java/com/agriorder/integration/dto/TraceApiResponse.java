package com.agriorder.integration.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 承接溯源平台 Result&lt;TraceVO&gt; 的外部 DTO
 */
@Data
public class TraceApiResponse {

    private int code;
    private String message;
    private TraceData data;

    @Data
    public static class TraceData {
        private String traceCode;
        private String batchNo;
        private String productName;
        private String spec;
        private String categoryName;
        private String coverUrl;
        private String description;
        private String baseName;
        private String baseLocation;
        private String producerOrg;
        private String produceDate;
        private BigDecimal quantity;
        private String unit;
        private String currentStage;
        private String currentStageName;
        private String status;
        private String statusName;
        private List<Record> records;
        private List<Inspection> inspections;
        private List<Logistics> logistics;
    }

    @Data
    public static class Record {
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
    public static class Inspection {
        private String inspectItem;
        private String result;
        private String resultName;
        private String inspectorName;
        private String inspectDate;
        private String remark;
    }

    @Data
    public static class Logistics {
        private String carrier;
        private String trackingNo;
        private String fromLocation;
        private String toLocation;
        private String shipTime;
        private String receiveTime;
        private String statusName;
    }
}
