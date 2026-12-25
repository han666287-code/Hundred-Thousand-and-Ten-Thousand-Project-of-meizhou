package com.yunshangdongshi.aftersale.persistence;

import com.yunshangdongshi.aftersale.domain.AftersaleEvidenceRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface AftersaleEvidenceMapper {
    @Insert("""
            INSERT INTO aftersale_evidence(
                evidence_no, aftersale_no, village_id, file_no, evidence_type,
                source_type, uploader_user_id, sha256, duplicate_status,
                matched_evidence_no, note
            ) VALUES (
                #{evidenceNo}, #{aftersaleNo}, #{villageId}, #{fileNo}, #{evidenceType},
                #{sourceType}, #{uploaderUserId}, #{sha256}, #{duplicateStatus},
                #{matchedEvidenceNo}, #{note}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AftersaleEvidenceRecord record);

    @Select("""
            SELECT id, evidence_no, aftersale_no, village_id, file_no, evidence_type,
                   source_type, uploader_user_id, sha256, duplicate_status,
                   matched_evidence_no, note, created_at
            FROM aftersale_evidence
            WHERE aftersale_no = #{aftersaleNo}
            ORDER BY id
            """)
    List<AftersaleEvidenceRecord> list(@Param("aftersaleNo") String aftersaleNo);

    @Select("""
            SELECT id, evidence_no, aftersale_no, village_id, file_no, evidence_type,
                   source_type, uploader_user_id, sha256, duplicate_status,
                   matched_evidence_no, note, created_at
            FROM aftersale_evidence
            WHERE aftersale_no = #{aftersaleNo} AND file_no = #{fileNo}
            """)
    AftersaleEvidenceRecord selectByFile(
            @Param("aftersaleNo") String aftersaleNo,
            @Param("fileNo") String fileNo
    );

    @Select("SELECT COUNT(*) FROM aftersale_evidence WHERE aftersale_no = #{aftersaleNo}")
    int count(@Param("aftersaleNo") String aftersaleNo);

    @Select("""
            SELECT e.evidence_no
            FROM aftersale_evidence e
            JOIN aftersale_case c ON c.aftersale_no = e.aftersale_no
            WHERE c.user_id = #{userId}
              AND e.aftersale_no <> #{currentAftersaleNo}
              AND e.sha256 = #{sha256}
            ORDER BY e.id
            LIMIT 1
            """)
    String findHistoricalDuplicate(
            @Param("userId") long userId,
            @Param("currentAftersaleNo") String currentAftersaleNo,
            @Param("sha256") String sha256
    );

    @Update("""
            UPDATE aftersale_evidence
            SET duplicate_status = #{status}
            WHERE aftersale_no = #{aftersaleNo}
              AND duplicate_status = 'SUSPECTED'
            """)
    int updateSuspectedStatus(
            @Param("aftersaleNo") String aftersaleNo,
            @Param("status") String status
    );
}
