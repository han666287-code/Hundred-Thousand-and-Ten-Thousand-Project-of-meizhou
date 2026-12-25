package com.yunshangdongshi.finance.persistence;

import com.yunshangdongshi.finance.domain.CommissionRuleRecord;
import com.yunshangdongshi.finance.domain.CommissionRuleVersionRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface CommissionRuleMapper {
    @Insert("""
            INSERT INTO commission_rule(
                rule_code, rule_name, scope_type, scope_id, status, created_by
            ) VALUES (
                #{ruleCode}, #{ruleName}, #{scopeType}, #{scopeId}, 'ACTIVE', #{createdBy}
            )
            """)
    int insertRule(
            @Param("ruleCode") String ruleCode,
            @Param("ruleName") String ruleName,
            @Param("scopeType") String scopeType,
            @Param("scopeId") long scopeId,
            @Param("createdBy") long createdBy
    );

    @Select("""
            SELECT id, rule_code, rule_name, scope_type, scope_id,
                   status, created_by, created_at
            FROM commission_rule
            WHERE rule_code = #{ruleCode}
            """)
    CommissionRuleRecord selectRuleByCode(@Param("ruleCode") String ruleCode);

    @Select("""
            SELECT id, rule_code, rule_name, scope_type, scope_id,
                   status, created_by, created_at
            FROM commission_rule
            WHERE rule_code = #{ruleCode}
            FOR UPDATE
            """)
    CommissionRuleRecord selectRuleByCodeForUpdate(
            @Param("ruleCode") String ruleCode
    );

    @Select("""
            SELECT id, rule_code, rule_name, scope_type, scope_id,
                   status, created_by, created_at
            FROM commission_rule
            WHERE scope_type = #{scopeType} AND scope_id = #{scopeId}
            """)
    CommissionRuleRecord selectRuleByScope(
            @Param("scopeType") String scopeType,
            @Param("scopeId") long scopeId
    );

    @Select("""
            SELECT id, rule_code, rule_name, scope_type, scope_id,
                   status, created_by, created_at
            FROM commission_rule
            ORDER BY scope_type, scope_id, id
            """)
    List<CommissionRuleRecord> listRules();

    @Select("""
            SELECT COALESCE(MAX(version_no), 0)
            FROM commission_rule_version
            WHERE rule_id = #{ruleId}
            """)
    int selectMaxVersion(@Param("ruleId") long ruleId);

    @Insert("""
            INSERT INTO commission_rule_version(
                rule_id, version_no, rate, status,
                effective_from, effective_to, reason, created_by
            ) VALUES (
                #{ruleId}, #{versionNo}, #{rate}, 'DRAFT',
                #{effectiveFrom}, #{effectiveTo}, #{reason}, #{createdBy}
            )
            """)
    int insertVersion(
            @Param("ruleId") long ruleId,
            @Param("versionNo") int versionNo,
            @Param("rate") java.math.BigDecimal rate,
            @Param("effectiveFrom") LocalDateTime effectiveFrom,
            @Param("effectiveTo") LocalDateTime effectiveTo,
            @Param("reason") String reason,
            @Param("createdBy") long createdBy
    );

    @Select("""
            SELECT id, rule_id, version_no, rate, status,
                   effective_from, effective_to, reason,
                   created_by, activated_by, created_at, activated_at
            FROM commission_rule_version
            WHERE rule_id = #{ruleId} AND version_no = #{versionNo}
            """)
    CommissionRuleVersionRecord selectVersion(
            @Param("ruleId") long ruleId,
            @Param("versionNo") int versionNo
    );

    @Select("""
            SELECT id, rule_id, version_no, rate, status,
                   effective_from, effective_to, reason,
                   created_by, activated_by, created_at, activated_at
            FROM commission_rule_version
            WHERE rule_id = #{ruleId}
            ORDER BY version_no DESC
            """)
    List<CommissionRuleVersionRecord> listVersions(@Param("ruleId") long ruleId);

    @Select("""
            SELECT version.id, version.rule_id, version.version_no, version.rate,
                   version.status, version.effective_from, version.effective_to,
                   version.reason, version.created_by, version.activated_by,
                   version.created_at, version.activated_at
            FROM commission_rule_version version
            JOIN commission_rule rule ON rule.id = version.rule_id
            WHERE rule.status = 'ACTIVE'
              AND version.status = 'ACTIVE'
              AND version.effective_from <= #{now}
              AND (version.effective_to IS NULL OR version.effective_to > #{now})
              AND (
                    (rule.scope_type = 'VILLAGE' AND rule.scope_id = #{villageId})
                    OR (rule.scope_type = 'PLATFORM' AND rule.scope_id = 0)
              )
            ORDER BY CASE WHEN rule.scope_type = 'VILLAGE' THEN 0 ELSE 1 END,
                     version.id DESC
            LIMIT 1
            """)
    CommissionRuleVersionRecord selectActiveVersionForVillage(
            @Param("villageId") long villageId,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE commission_rule_version
            SET status = 'RETIRED'
            WHERE rule_id = #{ruleId} AND status = 'ACTIVE'
            """)
    int retireActiveVersions(@Param("ruleId") long ruleId);

    @Update("""
            UPDATE commission_rule_version
            SET status = 'ACTIVE', activated_by = #{userId},
                activated_at = CURRENT_TIMESTAMP(3)
            WHERE id = #{versionId} AND status = 'DRAFT'
            """)
    int activateVersion(
            @Param("versionId") long versionId,
            @Param("userId") long userId
    );
}
