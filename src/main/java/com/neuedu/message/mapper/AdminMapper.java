package com.neuedu.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.neuedu.message.entity.Admin;

/**
 * 管理员Mapper接口
 * `passwordHash` 会按照MP默认的驼峰命名法映射对应的数据库字段 `password_hash`
 */
public interface AdminMapper extends BaseMapper<Admin> {
}
