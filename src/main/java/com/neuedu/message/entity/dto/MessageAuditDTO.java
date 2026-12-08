package com.neuedu.message.entity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 单条留言审核 DTO（入参）。
 */
@Data
@Schema(description = "审核消息DTO")
public class MessageAuditDTO {

    // 注意：数字类型必须用 @NotNull，不能用 @NotBlank。
    // @NotBlank 只支持 CharSequence，标在 Long 上会抛 UnexpectedTypeException，被兜底异常处理器吞成“服务器正忙”

    /** 留言主键 ID */
    @NotNull(message = "留言ID不能为空")
    @Schema(description = "留言主键ID", example = "1")
    private Long id;

    /** 审核状态：1 通过，2 驳回 */
    @NotNull(message = "审核状态不能为空")
    @Min(value = 1, message = "审核状态只能是1(通过)或2(驳回)")
    @Max(value = 2, message = "审核状态只能是1(通过)或2(驳回)")
    @Schema(description = "审核状态：1: 审核通过, 2: 审核不通过", example = "1")
    private Integer status;

    /** 驳回原因，审核驳回时必填 */
    @Schema(description = "驳回原因，审核驳回时必填", example = "内容违规")
    private String rejectReason;
}
