package com.neuedu.message.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.message.common.Result;
import com.neuedu.message.entity.Message;
import com.neuedu.message.entity.dto.MessageAuditDTO;
import com.neuedu.message.entity.dto.MessageBatchAuditDTO;
import com.neuedu.message.entity.dto.MessageSubmitDTO;
import com.neuedu.message.entity.vo.MessageAdminVO;
import com.neuedu.message.entity.vo.MessageUserVO;
import com.neuedu.message.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/message")
@Tag(name = "02:留言模块", description = "留言提交，审核，查询相关接口")
@RequiredArgsConstructor
public class MessageController {
    private final MessageService messageService;

    @PostMapping("/submit")
    @Operation(summary = "提交留言（游客）", description = "提交留言，留言内容不能为空，提交后状态为待审核,同意IP60秒内只能提交一次")
    // @SecurityRequirements  // 接口无需鉴权
    public Result<Void> submitMessage(@Valid @RequestBody MessageSubmitDTO dto, HttpServletRequest request) {
        //1、获取IP，当前tomcat拿到的IP是ipv6的地址，不是127.0.0.1
        String ip = request.getRemoteAddr();
        messageService.addMessage(dto, ip);
        return Result.success();
    }

    @PostMapping("/audit")
    @Operation(summary = "审核单条留言（管理员）", description = "管理员审核留言，审核通过或驳回，驳回时必须填写驳回理由")
    //                        @Valid：当前注解是校验dto中的数据是否符合要求
    public Result<Void> audit(@Valid @RequestBody MessageAuditDTO dto) {
        messageService.auditMessage(dto);
        return Result.success();
    }

    @PostMapping("/audit-batch")
    @Operation(summary = "批量审核留言（管理员）", description = "一次审核多条留言，任意一条已审核不存在，整批操作回滚")
    public Result<Void> auditBatch(@Valid @RequestBody MessageBatchAuditDTO dto) {
        messageService.auditMessageBatch(dto);
        return Result.success();
    }

    @GetMapping("/list/pass")
    @Operation(summary = "查询已通过的留言（游客）", description = "分页查询状态为已通过的留言，不展示驳回理由")
    public Result<IPage<MessageUserVO>> listPassMessage(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Long pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") Long pageSize
    ) {
        Page<Message> page = new Page<>(pageNum, pageSize);
        return Result.success(messageService.listPassMessage(page));
    }

    @GetMapping("/list/all")
    @Operation(summary = "查询所有留言（管理员）", description = "分页查询所有留言")
    public Result<IPage<MessageAdminVO>> listAuditMessage(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Long pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") Long pageSize,
            @Parameter(description = "审核状态：0: 待审核, 1: 审核通过, 2: 审核不通过；不传则查询全部", example = "1") @RequestParam(required = false) Integer status
    ) {
        Page<Message> page = new Page<>(pageNum, pageSize);
        return Result.success(messageService.listAllMessage(page, status));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询留言详情（管理员）", description = "根据留言id查询留言详情")
    public Result<MessageAdminVO> getMessageDetail(
            @Parameter(description = "留言id", example = "1") @PathVariable Long id
    ) {
        return Result.success(messageService.getMessageDetail(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除留言（管理员）", description = "根据留言id删除留言，删除后无法恢复")
    public Result<Void> deleteMessage(
            @Parameter(description = "留言id", example = "1") @PathVariable Long id
    ) {
        messageService.deleteMessage(id);
        return Result.success();
    }


}
