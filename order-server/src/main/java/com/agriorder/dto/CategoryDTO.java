package com.agriorder.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CategoryDTO {

    private Long id;

    @NotBlank(message = "品类名称不能为空")
    private String name;

    private Long parentId;
    private Integer sort;
    private String icon;
}
