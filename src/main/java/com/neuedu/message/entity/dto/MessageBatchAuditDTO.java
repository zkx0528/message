package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量审核DTO
 */
@Data
@Schema(description = "批量审核DTO")
public class MessageBatchAuditDTO {
    @NotEmpty(message = "选中的ID不能为空")
    @Schema(description = "ID列表")
    private List<Long> ids;
    @NotNull(message = "审核状态不能为空")
    @Schema(description = "审核状态：0：待审核，1：通过，2：驳回", example = "1")
    private Integer status;

    @Schema(description = "驳回利用，批量驳回时必填", example = "内容违规/其他理由")
    private String rejectReason;
}
