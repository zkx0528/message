package com.neuedu.message.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 普通用户查询留言 VO（出参，隐藏驳回理由等审核信息）。VO：出参。
 */
@Data
@Schema(description = "普通用户查询留言VO（隐藏驳回理由）")
public class MessageUserVO {

    /** 留言主键 ID */
    @Schema(description = "留言主键ID")
    private Long id;

    /** 留言内容 */
    @Schema(description = "留言内容")
    private String content;

    /** 留言提交时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 留言人昵称 */
    @Schema(description = "昵称")
    private String nickname;
}
