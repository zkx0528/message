package com.neuedu.message.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.message.entity.Message;
import com.neuedu.message.entity.dto.MessageAuditDTO;
import com.neuedu.message.entity.dto.MessageBatchAuditDTO;
import com.neuedu.message.entity.dto.MessageSubmitDTO;
import com.neuedu.message.entity.vo.MessageAdminVO;
import com.neuedu.message.entity.vo.MessageUserVO;

import java.util.List;

/**
 * 留言服务层接口：提交、审核、批量审核、分页查询、详情、删除。
 *
 * @author Neuedu
 */
public interface MessageService {

    /**
     * 提交留言，对 IP 进行限流。
     *
     * @param dto 提交参数
     * @param ip  客户端 IP，作为限流的 key
     * @return 受影响的行数
     */
    Integer addMessage(MessageSubmitDTO dto, String ip);

    /**
     * 审核单条留言。
     *
     * @param dto 审核参数（留言 ID、状态、驳回理由）
     * @return 受影响的行数
     */
    Integer auditMessage(MessageAuditDTO dto);

    /**
     * 批量审核留言：任意一条失败，则全部回滚。
     *
     * @param dto 批量审核参数（ID 列表、状态、驳回理由）
     */
    void auditMessageBatch(MessageBatchAuditDTO dto);

    /**
     * 查询【审核通过】的留言分页列表（给前端游客看，隐藏驳回理由）。
     *
     * @param page 分页对象
     * @return 普通用户留言 VO 分页
     */
    IPage<MessageUserVO> listPassMessage(Page<Message> page);

    /**
     * 查询所有留言分页列表（给后端管理员查看，可按状态过滤）。
     *
     * @param page   分页对象
     * @param status 审核状态，不传则查询全部
     * @return 管理员留言 VO 分页
     */
    IPage<MessageAdminVO> listAllMessage(Page<Message> page, Integer status);

    /**
     * 查询单条留言详情（管理员）。
     *
     * @param id 留言 ID
     * @return 留言详情 VO
     */
    MessageAdminVO getMessageDetail(Long id);

    /**
     * 逻辑删除留言。
     *
     * @param id 留言 ID
     * @return 受影响的行数
     */
    Integer deleteMessage(Long id);

}
