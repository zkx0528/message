package com.neuedu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.message.entity.Admin;

/**
 * 管理员 Mapper 接口。
 *
 * <p>继承 MyBatis-Plus 的 {@link BaseMapper}，即自动获得增删改查、条件构造等通用方法，
 * 无需手写 SQL。{@code passwordHash} 会按 MP 默认驼峰规则映射数据库字段 {@code password_hash}。
 */
public interface AdminMapper extends BaseMapper<Admin> {
}
