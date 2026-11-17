package com.neuedu.message.entity.dto;


import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息提交DTO
 */
@Data
// 基于swagger3的注解，加在类上表示描述当前DTO的作用
@Schema(description = "留言提交DTO")
public class MessageSubmitDTO {
    // validation提供的注解@NotBlank，表示字段不能为空，不能为null，不能是空字符串，不能全是空格
    // message表示错误提示信息
    @NotBlank(message = "留言内容不能为空")
    // 加在字段上表示对字段的说明 + example示例，在knife4j文档上会直接显示方便接口调试
    @Schema(description = "留言内容", example = "这是一个留言内容")
    @Size(max = 500, message = "留言内容长度不能超过500个字符")
    private String content;

    @NotBlank(message = "昵称不能为空")
    @Size(max = 50, message = "昵称长度不能超过50个字符")
    @Schema(description = "昵称", example = "张三")
    private String nickname;

    @Size(max = 50, message = "邮箱长度不能超过50个字符")
    @Schema(description = "邮箱，选填", example = "zhangsan@example.com")
    private String email;


}
