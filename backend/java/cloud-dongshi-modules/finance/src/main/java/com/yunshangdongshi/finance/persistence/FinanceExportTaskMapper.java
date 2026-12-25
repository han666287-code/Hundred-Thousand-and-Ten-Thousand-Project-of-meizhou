package com.yunshangdongshi.finance.persistence;

import com.yunshangdongshi.finance.domain.FinanceExportTaskRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface FinanceExportTaskMapper {
    @Insert("""
            INSERT INTO finance_export_task(
                export_no, operator_user_id, scope_type, requested_village_id,
                effective_scope, from_inclusive, to_exclusive, query_version,
                query_digest, status, row_count, file_name, content_type,
                file_size, file_sha256, completed_at
            ) VALUES (
                #{exportNo}, #{operatorUserId}, #{scopeType}, #{requestedVillageId},
                #{effectiveScope}, #{fromInclusive}, #{toExclusive}, #{queryVersion},
                #{queryDigest}, #{status}, #{rowCount}, #{fileName}, #{contentType},
                #{fileSize}, #{fileSha256}, CURRENT_TIMESTAMP(3)
            )
            """)
    int insert(FinanceExportTaskRecord task);

    @Select("""
            SELECT export_no, operator_user_id, scope_type, requested_village_id,
                   effective_scope, from_inclusive, to_exclusive, query_version,
                   query_digest, status, row_count, file_name, content_type,
                   file_size, file_sha256, created_at, completed_at
            FROM finance_export_task
            WHERE export_no = #{exportNo}
            """)
    FinanceExportTaskRecord selectByExportNo(@Param("exportNo") String exportNo);
}
