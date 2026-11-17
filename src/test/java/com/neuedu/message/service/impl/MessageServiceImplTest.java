package com.neuedu.message.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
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
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 关于断言测试：
 * 什么是：断言测试是用于验证代码中特定条件是否满足的测试方法。拿预期结果和实际运行结果对比，符合条件-测试通过，不符合则抛出异常，标记测试失败
 * 1. assertDoesNotThrow：不抛出异常则表示测试通过
 * 2. assertNotNull：对象不为空则表示测试通过
 * 3. assertThrows：抛出指定异常则表示测试通过
 * 4. assertTrue：判断条件为真则表示测试通过
 * 5. assertFalse：判断条件为假则表示测试通过
 * 6. assertEquals：判断两个对象相等则表示测试通过
 * 7. assertNotEquals：判断两个对象不相等则表示测试通过
 * 8. assertArrayEquals：判断两个数组相等则表示测试通过
 * 9. assertIterableEquals：判断两个可迭代对象相等则表示测试通过
 * 10. assertLinesMatch：判断两个集合的行内容相等则表示测试通过
 *
 * 本测试类的设计原则（重要）：
 * 1. 每个用例自己造数据（直接 insert 一条待审核留言），不依赖库里的历史数据，也不写死 id
 *    之前写死 id=1、id=99999、id=4/5/6，只要数据库状态变过（被删过、被审过），用例就会失败
 * 2. 类上标注 @Transactional，每个用例跑完自动回滚，反复运行不会往库里留脏数据
 * 3. 正常路径用 assertDoesNotThrow / assertEquals，异常路径用 assertThrows 明确断言
 *    期望抛异常的用例不能用 assertDoesNotThrow，否则语义反了
 */
@Slf4j
@SpringBootTest
@Transactional
class MessageServiceImplTest {

    @Autowired
    private MessageService service;

    /** 直接操作 mapper 造测试数据，绕开限流等业务校验 */
    @Autowired
    private MessageMapper messageMapper;

    /**
     * 造一条待审核留言
     * @param content 留言内容
     * @return 已落库、带主键的实体
     */
    private Message newWaitingMessage(String content) {
        Message message = new Message();
        message.setNickname("测试用户");
        message.setEmail("test@example.com");
        message.setContent(content);
        message.setCreateTime(LocalDateTime.now());
        message.setStatus(AuditStatusEnum.WAIT.getCode());
        message.setDeleted(0);
        assertEquals(1, messageMapper.insert(message), "造测试数据失败");
        assertNotNull(message.getId(), "插入后应回填主键");
        return message;
    }

    /**
     * 构造一个合法的提交 DTO
     */
    private MessageSubmitDTO newSubmitDTO(String content) {
        MessageSubmitDTO dto = new MessageSubmitDTO();
        dto.setNickname("张三");
        dto.setEmail("zhangsan@example.com");
        dto.setContent(content);
        return dto;
    }

    /**
     * 整一个每次运行都不同的 IP，避免 Redis 限流 key 在不同轮次之间互相影响
     * 注意：@Transactional 只回滚数据库，Redis 里的 key 不会回滚
     */
    private String uniqueIp() {
        return "test-" + UUID.randomUUID();
    }

    /**
     * 正常提交留言：返回影响行数 1，并且库里能查到这条记录
     */
    @Test
    void addMessage() {
        String content = "这是一个测试留言-" + UUID.randomUUID();
        Integer rows = service.addMessage(newSubmitDTO(content), uniqueIp());

        assertEquals(1, rows, "提交留言应返回影响行数 1");
        Message saved = messageMapper.selectList(
                        com.baomidou.mybatisplus.core.toolkit.Wrappers.<Message>lambdaQuery()
                                .eq(Message::getContent, content))
                .stream().findFirst().orElse(null);
        assertNotNull(saved, "提交后应能查到该留言");
        assertEquals(AuditStatusEnum.WAIT.getCode(), saved.getStatus(), "新提交的留言应为待审核");
        log.info("留言提交成功，id={}", saved.getId());
    }

    /**
     * 限流测试：同一个 IP 在限流窗口内第二次提交应当被拦住
     */
    @Test
    void testLimit() {
        String ip = uniqueIp();

        // 第一次提交正常放行
        assertDoesNotThrow(() -> service.addMessage(newSubmitDTO("第一次提交"), ip));

        // 第二次同一 IP 提交，应当抛出业务异常
        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.addMessage(newSubmitDTO("第二次提交"), ip));
        assertTrue(ex.getMessage().contains("操作过于频繁"), "限流提示不符：" + ex.getMessage());
        log.info("限流生效：{}", ex.getMessage());
    }

    /**
     * 审核单条：待审核留言审核通过后，状态变为 1 并写入审核时间
     */
    @Test
    void testAudit() {
        Message message = newWaitingMessage("待审核的留言");

        MessageAuditDTO dto = new MessageAuditDTO();
        dto.setId(message.getId());
        dto.setStatus(AuditStatusEnum.PASS.getCode());

        Integer rows = service.auditMessage(dto);
        assertEquals(1, rows, "审核应返回影响行数 1");

        Message updated = messageMapper.selectById(message.getId());
        assertEquals(AuditStatusEnum.PASS.getCode(), updated.getStatus(), "审核后状态应为通过");
        assertNotNull(updated.getAuditTime(), "审核后应写入审核时间");
        log.info("审核成功，id={}, status={}", updated.getId(), updated.getStatus());
    }

    /**
     * 审核不存在的留言：应当抛业务异常（原用例用 assertDoesNotThrow，语义反了）
     */
    @Test
    void testAuditNotFound() {
        MessageAuditDTO dto = new MessageAuditDTO();
        dto.setId(99999L);
        dto.setStatus(AuditStatusEnum.PASS.getCode());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.auditMessage(dto));
        assertEquals("留言不存在", ex.getMessage());
    }

    /**
     * 驳回但没填理由：应当抛出"审核驳回理由必填"
     */
    @Test
    void testAuditRejectWithoutReason() {
        Message message = newWaitingMessage("待驳回的留言");

        MessageAuditDTO dto = new MessageAuditDTO();
        dto.setId(message.getId());
        dto.setStatus(AuditStatusEnum.REJECT.getCode());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.auditMessage(dto));
        assertTrue(ex.getMessage().contains("驳回理由必填"), "提示不符：" + ex.getMessage());
    }

    /**
     * 批量审核：三条待审核留言一次性通过
     */
    @Test
    void testAuditBatch() {
        Message m1 = newWaitingMessage("批量审核-1");
        Message m2 = newWaitingMessage("批量审核-2");
        Message m3 = newWaitingMessage("批量审核-3");

        MessageBatchAuditDTO dto = new MessageBatchAuditDTO();
        dto.setIds(List.of(m1.getId(), m2.getId(), m3.getId()));
        dto.setStatus(AuditStatusEnum.PASS.getCode());

        assertDoesNotThrow(() -> service.auditMessageBatch(dto));

        for (Message m : List.of(m1, m2, m3)) {
            assertEquals(AuditStatusEnum.PASS.getCode(),
                    messageMapper.selectById(m.getId()).getStatus(),
                    "id=" + m.getId() + " 应已审核通过");
        }
        log.info("批量审核成功，共 {} 条", dto.getIds().size());
    }

    /**
     * 批量审核中包含已审核过的留言：应当整体抛异常
     */
    @Test
    void testAuditBatchWithAuditedMessage() {
        Message waiting = newWaitingMessage("待审核");
        Message audited = newWaitingMessage("已审核过");

        // 先把第二条审核掉
        MessageAuditDTO single = new MessageAuditDTO();
        single.setId(audited.getId());
        single.setStatus(AuditStatusEnum.PASS.getCode());
        service.auditMessage(single);

        MessageBatchAuditDTO dto = new MessageBatchAuditDTO();
        dto.setIds(List.of(waiting.getId(), audited.getId()));
        dto.setStatus(AuditStatusEnum.PASS.getCode());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.auditMessageBatch(dto));
        assertTrue(ex.getMessage().contains("已审核"), "提示不符：" + ex.getMessage());
    }

    /**
     * 分页查询审核通过的留言
     */
    @Test
    void testListPassMessage() {
        IPage<MessageUserVO> page = service.listPassMessage(new Page<>(1, 3));
        assertNotNull(page, "分页对象不应为空");
        assertNotNull(page.getRecords(), "记录列表不应为空");
        page.getRecords().forEach(vo -> log.info("通过留言：{}", vo));
    }

    /**
     * 分页查询全部留言（管理员）
     */
    @Test
    void testListAll() {
        IPage<MessageAdminVO> page = service.listAllMessage(new Page<>(1, 10), null);
        assertNotNull(page);
        assertTrue(page.getTotal() >= 0);
        log.info("总记录数：{}", page.getTotal());
        page.getRecords().forEach(vo -> log.info("留言：{}", vo));
    }

    /**
     * 查询留言详情：用自己造的数据，不依赖 id=1
     */
    @Test
    void testGetMessageAdminDetail() {
        Message message = newWaitingMessage("详情测试留言");

        MessageAdminVO vo = service.getMessageDetail(message.getId());
        assertNotNull(vo, "详情不应为空");
        assertEquals(message.getId(), vo.getId(), "返回的 id 应与查询的一致");
        log.info("留言详情：{}", vo);
    }

    /**
     * 删除留言：删除成功后再查详情应当抛"留言不存在"
     * 注意 deleted 字段上有 @TableLogic，这里的删除是逻辑删除，selectById 会自动过滤掉
     */
    @Test
    void testDeleteMessage() {
        Message message = newWaitingMessage("待删除的留言");

        assertEquals(1, service.deleteMessage(message.getId()), "删除应返回影响行数 1");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> service.getMessageDetail(message.getId()));
        assertEquals("留言不存在", ex.getMessage(), "逻辑删除后不应再查到");
        log.info("删除留言成功，id={}", message.getId());
    }
}
