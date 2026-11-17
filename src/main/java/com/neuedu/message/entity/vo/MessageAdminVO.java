package com.neuedu.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.cglib.core.Local;

import java.time.LocalDateTime;

@Schema(description = "管理员查询留言VO（完整信息）")
@Data
public class MessageAdminVO {
    @Schema(description = "留言ID")
    private Long id;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "留言内容")
    private String content;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "审核状态：0: 待审核, 1: 审核通过, 2: 审核不通过")
    private Integer status; // 0: 待审核, 1: 审核通过, 2: 审核不通过

    @Schema(description = "驳回原因")
    private String rejectReason; // 审核不通过的原因

    @Schema(description = "审核时间")
    private LocalDateTime auditTime;
}
