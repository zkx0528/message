package com.neuedu.message.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.message.entity.Message;
import com.neuedu.message.entity.dto.MessageAuditDTO;
import com.neuedu.message.entity.dto.MessageBatchAuditDTO;
import com.neuedu.message.entity.dto.MessageSubmitDTO;
import com.neuedu.message.entity.vo.MessageAdminVO;
import com.neuedu.message.entity.vo.MessageUserVO;
import com.neuedu.message.enums.AuditStatusEnum;
import com.neuedu.message.mapper.MessageMapper;
import com.neuedu.message.service.MessageService;
import com.neuedu.message.service.ex.BusinessException;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.builder.ToStringExclude;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sound.sampled.AudioInputStream;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final MessageMapper messageMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * 限流Key的前缀
     */
    private static final String LIMIT_KEY_PREFIX = "msg:limit:";
    private static final Long LIMIT_SECONDS = 60L; // 同一IP允许提交的限流时间，单位：秒

    @Override
    public Integer addMessage(MessageSubmitDTO dto, String ip) {
        //1、Redis原子限流：通过setIfAbsent成功才算第一次提交
        String limitKey = LIMIT_KEY_PREFIX + ip;
        Boolean firstLimit = redisTemplate.opsForValue().setIfAbsent(limitKey, "1", LIMIT_SECONDS, TimeUnit.SECONDS);
        if(Boolean.FALSE.equals(firstLimit)) {
            throw new BusinessException("操作过于频繁，请在" + LIMIT_SECONDS + "秒后再试！");
        }
        // 1.创建留言实体对象,设置要添加的字段
        Message message = new Message();
        message.setNickname(dto.getNickname().trim());
        message.setEmail(dto.getEmail());
        message.setContent(dto.getContent().trim());
        message.setCreateTime(LocalDateTime.now());
        message.setStatus(AuditStatusEnum.WAIT.getCode());
        message.setDeleted(0);
        // 2.调用mapper执行插入操作
        int rows = messageMapper.insert(message);
        if(rows != 1) {
            //插入失败，把限流的Key删除，运行用户重试
            redisTemplate.delete(limitKey); // 删除限流key，允许用户重新提交
            throw new BusinessException("留言提交失败，请稍后再试！");
        }
        log.info("用户提交留言成功，ip={}，留言内容：{}", ip, dto.getContent());
        return rows;
    }

    @Override
    public Integer auditMessage(MessageAuditDTO dto) {
        Message message = messageMapper.selectById(dto.getId());
        if (message==null) {
            throw new BusinessException("留言不存在");
        }
        /**
         * 编程
         */
        if(!AuditStatusEnum.WAIT.getCode().equals(message.getStatus())){
            throw new BusinessException("留言已审核过,不可重复操作");
        }
        if(AuditStatusEnum.REJECT.getCode().equals(dto.getStatus())&&StringUtils.isBlank((dto.getRejectReason()))){
            throw new BusinessException("审核驳回理由必填");
        }
        // 通过审核后把可能残留的驳回理由清掉
        message.setRejectReason(AuditStatusEnum.PASS.getCode().equals(dto.getStatus())?null: dto.getRejectReason().trim());
        //根据id修改审核状态
        message.setStatus(dto.getStatus());
        message.setAuditTime(LocalDateTime.now());
        int rows = messageMapper.updateById(message);
        if(rows != 1) {
            throw new BusinessException("审核失败");
        }
        //返回审核成功信息
        log.info("审核成功，留言ID：{}, 审核结果：{}", dto.getId(), dto.getStatus());
        return rows;
    }

    /**
     * 批量审核
     * @param dto
     * @return
     */
    @Override
    // 事务管理，发生异常时回滚，确保数据的一致性
    @Transactional(rollbackFor = Exception.class)
    public void auditMessageBatch(MessageBatchAuditDTO dto) {
        // 1.根据ID获取待审核的留言
        List<Long> ids = dto.getIds();
        // 2.判断留言审核状态，如果是内容不符合则批量驳回
        if(AuditStatusEnum.REJECT.getCode().equals(dto.getStatus()) && StringUtils.isBlank(dto.getRejectReason())) {
            throw new BusinessException("批量驳回理由必填");
        }

        for(Long id : ids) {
            Message message = messageMapper.selectById(id);
            if(message==null) {
                throw new BusinessException("id=" + id + "留言不存在");
            }
            if(!AuditStatusEnum.WAIT.getCode().equals(message.getStatus())) {
                throw new BusinessException("id="+id+"的留言已审核，，无法批量审核");
            }
            message.setStatus(dto.getStatus());
            // 申请通过时，清除可能残留的驳回理由
            message.setRejectReason(AuditStatusEnum.PASS.getCode().equals(dto.getStatus())?null: dto.getRejectReason().trim());
            message.setAuditTime(LocalDateTime.now());
            int rows = messageMapper.updateById(message);
        }
        log.info("批量审核成功，共审核{}条留言", ids.size());
    }

    @Override
    public IPage<MessageUserVO> listPassMessage(Page<Message> page) {
        // 先查询分页数据
        IPage<Message> messagePage = messageMapper.selectPage(
                page,
                Wrappers.<Message>lambdaQuery()
                        .eq(Message::getStatus, AuditStatusEnum.PASS.getCode()) // 审核状态为通过
                        .orderByDesc(Message::getCreateTime) // 按创建时间降序
        );

        // 再转换为entity 转换为 VO对象
        return messagePage.convert(message -> {
            MessageUserVO vo = new MessageUserVO();
            vo.setId(message.getId());
            vo.setNickname(message.getNickname());
            vo.setContent(message.getContent());
            vo.setCreateTime(message.getCreateTime());
            return vo;
        });
    }

    @Override
    public IPage<MessageAdminVO> listAllMessage(Page<Message> page, Integer status) {
        return messageMapper.selectPage(page,
                Wrappers.<Message>lambdaQuery()
                        // status不为空时才进行等于查询
                        .eq(status != null, Message::getStatus, status)
                        .orderByDesc(Message::getCreateTime)
        ).convert(this::toAdminVO);
    }

    /**
     * 根据id查询留言详情（管理员）
     * @param id
     * @return
     */
    @Override
    public MessageAdminVO getMessageDetail(Long id) {
        Message message = messageMapper.selectById(id);
        if(message == null) {
            throw new BusinessException("留言不存在");
        }
        log.info("查询留言详情成功，留言ID：{},留言内容={}", id,message.getContent());
        return toAdminVO(message);
    }

    @Override
    public Integer deleteMessage(Long id) {
        Message message = messageMapper.selectById(id);
        if(message == null) {
            throw new BusinessException("留言不存在");
        }
        int rows = messageMapper.deleteById(id);
        if(rows != 1) {
            throw new BusinessException("删除失败");
        }
        //log.info("删除留言成功，留言ID：{}", id);
        return rows;
    }

    private MessageAdminVO toAdminVO(Message message) {
        MessageAdminVO vo = new MessageAdminVO();
        vo.setId(message.getId());
        vo.setNickname(message.getNickname());
        vo.setEmail(message.getEmail());
        vo.setContent(message.getContent());
        vo.setStatus(message.getStatus());
        vo.setRejectReason(message.getRejectReason());
        vo.setCreateTime(message.getCreateTime());
        vo.setAuditTime(message.getAuditTime());
        return vo;
    }

}
