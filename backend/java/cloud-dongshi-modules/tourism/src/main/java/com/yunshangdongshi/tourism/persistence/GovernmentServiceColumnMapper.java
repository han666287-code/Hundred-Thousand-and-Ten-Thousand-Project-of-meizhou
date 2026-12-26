package com.yunshangdongshi.tourism.persistence;

import com.yunshangdongshi.tourism.domain.GovernmentServiceColumnRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface GovernmentServiceColumnMapper {
    @Insert("""
            INSERT INTO government_service_column(
                column_no, title, summary, access_type, information,
                external_url, jump_notice, source_name, responsible_subject,
                status, sort_order, created_by, updated_by, created_at, updated_at
            ) VALUES (
                #{columnNo}, #{title}, #{summary}, #{accessType}, #{information},
                #{externalUrl}, #{jumpNotice}, #{sourceName}, #{responsibleSubject},
                #{status}, #{sortOrder}, #{createdBy}, #{updatedBy}, #{createdAt}, #{createdAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(GovernmentServiceColumnRecord column);

    @Select("""
            SELECT id, column_no, title, summary, access_type, information,
                   external_url, jump_notice, source_name, responsible_subject,
                   status, sort_order, created_by, updated_by, created_at, updated_at
            FROM government_service_column
            WHERE column_no = #{columnNo}
            """)
    GovernmentServiceColumnRecord selectByNo(@Param("columnNo") String columnNo);

    @Select("""
            SELECT id, column_no, title, summary, access_type, information,
                   external_url, jump_notice, source_name, responsible_subject,
                   status, sort_order, created_by, updated_by, created_at, updated_at
            FROM government_service_column
            ORDER BY sort_order, id
            """)
    List<GovernmentServiceColumnRecord> selectAdmin();

    @Select("""
            SELECT id, column_no, title, summary, access_type, information,
                   external_url, jump_notice, source_name, responsible_subject,
                   status, sort_order, created_by, updated_by, created_at, updated_at
            FROM government_service_column
            WHERE status = 'ENABLED'
            ORDER BY sort_order, id
            """)
    List<GovernmentServiceColumnRecord> selectPublic();

    @Update("""
            UPDATE government_service_column
            SET title = #{title},
                summary = #{summary},
                access_type = #{accessType},
                information = #{information},
                external_url = #{externalUrl},
                jump_notice = #{jumpNotice},
                source_name = #{sourceName},
                responsible_subject = #{responsibleSubject},
                status = #{status},
                sort_order = #{sortOrder},
                updated_by = #{updatedBy},
                updated_at = CURRENT_TIMESTAMP(3)
            WHERE column_no = #{columnNo}
            """)
    int update(GovernmentServiceColumnRecord column);
}
