package com.agriorder.dto;

import com.agriorder.common.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserQuery extends PageQuery {

    private String keyword;
    private String role;
    private Integer status;
}
