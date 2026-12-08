package com.neuedu.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.models.security.SecurityScheme;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.text.Bidi;
import java.time.LocalDateTime;

/**
 * 留言实体，对应数据库 message 表。
 */
@Data
@TableName("message")
@Schema(description = "留言实体")
public class Message implements Serializable {

    /** 主键 ID，自增 */
    @Schema(description = "主键")
    @TableId(type = IdType.AUTO)
    private Long id;

    /** 留言人昵称 */
    @Schema(description = "昵称", example = "张三")
    private String nickname;

    /** 留言人邮箱（选填） */
    @Schema(description = "邮箱", example = "zhangsan@example.com")
    private String email;

    /** 留言内容 */
    @Schema(description = "内容", example = "这是一条测试留言")
    private String content;

    /** 审核状态：0 待审核，1 通过，2 驳回（取值见 AuditStatusEnum） */
    @Schema(description = "审核状态:0待审核 1通过 2驳回", example = "0")
    private Integer status;

    /** 驳回理由，仅驳回时填写 */
    @Schema(description = "驳回理由", example = "内容违规")
    private String rejectReason;

    /** 审核操作时间 */
    @Schema(description = "审核时间")
    private LocalDateTime auditTime;

    /** 留言提交时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /** 逻辑删除标记：0 未删除，1 已删除；由 MyBatis-Plus 的 @TableLogic 自动维护 */
    @TableLogic
    @Schema(description = "逻辑删除: 0未删除 1已删除")
    private Integer deleted;

}
