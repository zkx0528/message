package com.neuedu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.message.entity.Message;

/**
 * 留言表（message）数据库访问层 Mapper 接口。
 *
 * <p>继承 {@link BaseMapper}，复用 MyBatis-Plus 通用 CRUD 与分页查询能力。
 */
public interface MessageMapper extends BaseMapper<Message> {
}
