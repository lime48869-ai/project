package com.agriorder.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RejectDTO {

    @NotBlank(message = "请填写拒收原因")
    private String reason;
}
