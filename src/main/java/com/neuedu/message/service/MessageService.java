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
 * 留言服务层接口
 * @author Neuedu
 */
public interface MessageService {

    /**
     * 提交留言，对ip进行限流
     * @param dto 提交参数
     * @param ip 客户端ip，作为限流的key
     * @return
     */
    Integer addMessage(MessageSubmitDTO dto, String ip);

    // 2.审核留言
    Integer auditMessage(MessageAuditDTO dto);

    // 3.批量审核留言：任意一条失败，则全部回滚
    void auditMessageBatch(MessageBatchAuditDTO dto);

    // 查询【审核通过】的留言分页列表（给前端用户看）
    IPage<MessageUserVO> listPassMessage(Page<Message> page);

    // 5.查询所有留言分页列表（给后端管理员查看）
    IPage<MessageAdminVO> listAllMessage(Page<Message> page, Integer status);

    // 6.查询单条留言详情（管理员）
    MessageAdminVO getMessageDetail(Long id);

    // 7.逻辑删除留言
    Integer deleteMessage(Long id);

}
