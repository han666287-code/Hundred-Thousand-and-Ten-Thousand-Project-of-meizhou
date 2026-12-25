package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.SensitiveWordHistoryRecord;
import com.yunshangdongshi.system.domain.SensitiveWordRuleRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface SensitiveWordMapper {
    @Select("""
            SELECT id, word, severity, status, version, updated_by, created_at, updated_at
            FROM sensitive_word_rule
            WHERE (#{status} IS NULL OR status = #{status})
            ORDER BY id
            """)
    List<SensitiveWordRuleRecord> listRules(@Param("status") String status);

    @Select("""
            SELECT id, word, severity, status, version, updated_by, created_at, updated_at
            FROM sensitive_word_rule WHERE id = #{id}
            """)
    SensitiveWordRuleRecord selectRule(@Param("id") long id);

    @Select("""
            SELECT id, word, severity, status, version, updated_by, created_at, updated_at
            FROM sensitive_word_rule WHERE word = #{word}
            """)
    SensitiveWordRuleRecord selectByWord(@Param("word") String word);

    @Select("""
            SELECT id, word, severity, status, version, updated_by, created_at, updated_at
            FROM sensitive_word_rule WHERE status = 'ACTIVE' ORDER BY id
            """)
    List<SensitiveWordRuleRecord> listActiveRules();

    @Insert("""
            INSERT INTO sensitive_word_rule(word, severity, status, version, updated_by)
            VALUES (#{word}, #{severity}, #{status}, 1, #{updatedBy})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertRule(SensitiveWordRuleRecord rule);

    @Update("""
            UPDATE sensitive_word_rule
            SET word = #{word},
                severity = #{severity},
                status = #{status},
                version = version + 1,
                updated_by = #{updatedBy},
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int updateRule(
            @Param("id") long id,
            @Param("word") String word,
            @Param("severity") String severity,
            @Param("status") String status,
            @Param("updatedBy") long updatedBy
    );

    @Insert("""
            INSERT INTO sensitive_word_rule_history(
                rule_id, word, severity, status, version, changed_by
            ) VALUES (#{ruleId}, #{word}, #{severity}, #{status}, #{version}, #{changedBy})
            """)
    int insertHistory(
            @Param("ruleId") long ruleId,
            @Param("word") String word,
            @Param("severity") String severity,
            @Param("status") String status,
            @Param("version") int version,
            @Param("changedBy") long changedBy
    );

    @Select("""
            SELECT id, rule_id, word, severity, status, version, changed_by, created_at
            FROM sensitive_word_rule_history
            WHERE rule_id = #{ruleId}
            ORDER BY version DESC, id DESC
            """)
    List<SensitiveWordHistoryRecord> listHistory(@Param("ruleId") long ruleId);
}
