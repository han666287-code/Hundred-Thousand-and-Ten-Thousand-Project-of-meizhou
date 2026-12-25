package com.yunshangdongshi.identity.persistence;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yunshangdongshi.identity.domain.IdentityUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface IdentityUserMapper extends BaseMapper<IdentityUser> {
    @Select("""
            SELECT id, user_no, nickname, status
            FROM identity_user
            WHERE status = 'ACTIVE'
              AND (
                  #{keyword} IS NULL
                  OR user_no LIKE CONCAT('%', #{keyword}, '%')
                  OR nickname LIKE CONCAT('%', #{keyword}, '%')
              )
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<IdentityUser> searchActive(
            @Param("keyword") String keyword,
            @Param("limit") int limit
    );
}
