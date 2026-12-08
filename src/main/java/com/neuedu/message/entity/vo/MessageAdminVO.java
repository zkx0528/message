package com.neuedu.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.cglib.core.Local;

import java.time.LocalDateTime;

/**
 * 管理员查询留言 VO（出参，包含完整审核信息）。
 */
@Schema(description = "管理员查询留言VO（完整信息）")
@Data
public class MessageAdminVO {

    /** 留言 ID */
    @Schema(description = "留言ID")
    private Long id;

    /** 留言人昵称 */
    @Schema(description = "昵称")
    private String nickname;

    /** 留言人邮箱 */
    @Schema(description = "邮箱")
    private String email;

    /** 留言内容 */
    @Schema(description = "留言内容")
    private String content;

    /** 留言提交时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 审核状态：0 待审核，1 通过，2 驳回 */
    @Schema(description = "审核状态：0: 待审核, 1: 审核通过, 2: 审核不通过")
    private Integer status;

    /** 驳回原因，仅驳回时存在 */
    @Schema(description = "驳回原因")
    private String rejectReason;

    /** 审核操作时间 */
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;
}
