package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 批量审核 DTO（入参）。
 */
@Data
@Schema(description = "批量审核DTO")
public class MessageBatchAuditDTO {

    /** 待审核留言 ID 列表，不能为空 */
    @NotEmpty(message = "选中的ID不能为空")
    @Schema(description = "ID列表")
    private List<Long> ids;

    /** 审核状态：0 待审核，1 通过，2 驳回 */
    @NotNull(message = "审核状态不能为空")
    @Schema(description = "审核状态：0：待审核，1：通过，2：驳回", example = "1")
    private Integer status;

    /** 驳回理由，批量驳回时必填 */
    @Schema(description = "驳回理由，批量驳回时必填", example = "内容违规/其他理由")
    private String rejectReason;
}
