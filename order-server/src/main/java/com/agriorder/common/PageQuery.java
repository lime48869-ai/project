package com.agriorder.common;

import lombok.Data;

import java.io.Serializable;

@Data
public class PageQuery implements Serializable {

    private static final int MAX_PAGE_SIZE = 100;

    private int pageNum = 1;
    private int pageSize = 10;

    public int getPageNum() {
        return pageNum < 1 ? 1 : pageNum;
    }

    public int getPageSize() {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}
