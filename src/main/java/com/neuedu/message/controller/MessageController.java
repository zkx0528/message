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

/**
 * 留言控制器：游客提交留言，管理员审核、查询、删除留言。
 *
 * <p>请求路径前缀 {@code /message}；提交留言在拦截器白名单中，其余接口均需携带有效 token。
 */
@RestController
@RequestMapping("/message")
@Tag(name = "02:留言模块", description = "留言提交，审核，查询相关接口")
@RequiredArgsConstructor
public class MessageController {
    private final MessageService messageService;

    /**
     * 游客提交留言（无需登录）。
     * 提交后状态为待审核；同一 IP 60 秒内只能提交一次。
     *
     * @param dto     留言内容、昵称、邮箱
     * @param request 当前 HTTP 请求，用于取客户端 IP 做限流
     * @return 空数据的成功响应
     */
    @PostMapping("/submit")
    @Operation(summary = "提交留言（游客）", description = "提交留言，留言内容不能为空，提交后状态为待审核,同意IP60秒内只能提交一次")
    // @SecurityRequirements  // 接口无需鉴权
    public Result<Void> submitMessage(@Valid @RequestBody MessageSubmitDTO dto, HttpServletRequest request) {
        // 1、获取 IP，当前 Tomcat 拿到的 IP 是 IPv6 地址，不是 127.0.0.1
        String ip = request.getRemoteAddr();
        messageService.addMessage(dto, ip);
        return Result.success();
    }

    /**
     * 管理员审核单条留言：通过或驳回，驳回时必须填写理由。
     *
     * @param dto 留言 ID、审核状态、驳回理由
     * @return 空数据的成功响应
     */
    @PostMapping("/audit")
    @Operation(summary = "审核单条留言（管理员）", description = "管理员审核留言，审核通过或驳回，驳回时必须填写驳回理由")
    // @Valid：当前注解是校验 dto 中的数据是否符合要求
    public Result<Void> audit(@Valid @RequestBody MessageAuditDTO dto) {
        messageService.auditMessage(dto);
        return Result.success();
    }

    /**
     * 管理员批量审核留言：任意一条不存在或已审核，整批操作回滚。
     *
     * @param dto 留言 ID 列表、审核状态、驳回理由
     * @return 空数据的成功响应
     */
    @PostMapping("/audit-batch")
    @Operation(summary = "批量审核留言（管理员）", description = "一次审核多条留言，任意一条已审核不存在，整批操作回滚")
    public Result<Void> auditBatch(@Valid @RequestBody MessageBatchAuditDTO dto) {
        messageService.auditMessageBatch(dto);
        return Result.success();
    }

    /**
     * 分页查询已通过的留言（游客可见，不展示驳回理由）。
     *
     * @param pageNum  页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @return 分页的普通用户留言 VO 列表
     */
    @GetMapping("/list/pass")
    @Operation(summary = "查询已通过的留言（游客）", description = "分页查询状态为已通过的留言，不展示驳回理由")
    public Result<IPage<MessageUserVO>> listPassMessage(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Long pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") Long pageSize
    ) {
        Page<Message> page = new Page<>(pageNum, pageSize);
        return Result.success(messageService.listPassMessage(page));
    }

    /**
     * 分页查询所有留言（管理员可见，可按审核状态过滤）。
     *
     * @param pageNum  页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @param status   审核状态：0 待审核、1 通过、2 驳回；不传则查询全部
     * @return 分页的管理员留言 VO 列表
     */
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

    /**
     * 查询留言详情（管理员）。
     *
     * @param id 留言主键 ID
     * @return 留言详情 VO
     */
    @GetMapping("/{id}")
    @Operation(summary = "查询留言详情（管理员）", description = "根据留言id查询留言详情")
    public Result<MessageAdminVO> getMessageDetail(
            @Parameter(description = "留言id", example = "1") @PathVariable Long id
    ) {
        return Result.success(messageService.getMessageDetail(id));
    }

    /**
     * 逻辑删除留言（管理员），删除后不可恢复。
     *
     * @param id 留言主键 ID
     * @return 空数据的成功响应
     */
    @DeleteMapping("/{id}")
    @Operation(summary = "删除留言（管理员）", description = "根据留言id删除留言，删除后无法恢复")
    public Result<Void> deleteMessage(
            @Parameter(description = "留言id", example = "1") @PathVariable Long id
    ) {
        messageService.deleteMessage(id);
        return Result.success();
    }


}
