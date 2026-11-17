package com.neuedu.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户VO（隐藏驳回原因） VO：出参
 */
@Data
@Schema(description = "普通用户查询留言VO（隐藏驳回理由）")
public class MessageUserVO {
    @Schema(description = "留言主键ID")
    private Long id;

    @Schema(description = "留言内容")
    private String content;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "昵称")
    private String nickname;
}
