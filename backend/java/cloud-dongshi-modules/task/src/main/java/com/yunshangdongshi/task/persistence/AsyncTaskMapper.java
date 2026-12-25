package com.yunshangdongshi.task.persistence;

import com.yunshangdongshi.task.domain.AsyncTaskAttemptRecord;
import com.yunshangdongshi.task.domain.AsyncTaskRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

public interface AsyncTaskMapper {
    String COLUMNS = """
            id, task_no, task_type, business_no, organization_id, village_id,
            payload_json, priority, status, max_attempts, attempt_count,
            next_run_at, lease_worker, lease_token, lease_expires_at,
            error_type, last_error, idempotency_key, created_by,
            created_at, updated_at, started_at, completed_at
            """;

    @Insert("""
            INSERT IGNORE INTO async_task(
                task_no, task_type, business_no, organization_id, village_id,
                payload_json, priority, status, max_attempts, attempt_count,
                next_run_at, idempotency_key, created_by, created_at, updated_at
            ) VALUES (
                #{taskNo}, #{taskType}, #{businessNo}, #{organizationId},
                #{villageId}, #{payloadJson}, #{priority}, 'PENDING',
                #{maxAttempts}, 0, #{nextRunAt}, #{idempotencyKey},
                #{createdBy}, #{createdAt}, #{createdAt}
            )
            """)
    int insert(AsyncTaskRecord task);

    @Select("SELECT " + COLUMNS + " FROM async_task WHERE id = #{id}")
    AsyncTaskRecord selectById(@Param("id") long id);

    @Select("SELECT " + COLUMNS + " FROM async_task WHERE task_no = #{taskNo}")
    AsyncTaskRecord selectByNo(@Param("taskNo") String taskNo);

    @Select("""
            SELECT
            """ + COLUMNS + """
            FROM async_task
            WHERE task_type = #{taskType} AND business_no = #{businessNo}
            """)
    AsyncTaskRecord selectByBusiness(
            @Param("taskType") String taskType,
            @Param("businessNo") String businessNo
    );

    @Select("""
            SELECT
            """ + COLUMNS + """
            FROM async_task
            WHERE task_type = #{taskType} AND idempotency_key = #{idempotencyKey}
            """)
    AsyncTaskRecord selectByIdempotency(
            @Param("taskType") String taskType,
            @Param("idempotencyKey") String idempotencyKey
    );

    @Select("""
            SELECT id
            FROM async_task
            WHERE status IN ('PENDING', 'RETRY_WAIT')
              AND next_run_at <= #{now}
              AND attempt_count < max_attempts
            ORDER BY priority, next_run_at, id
            LIMIT #{limit}
            """)
    List<Long> selectClaimableIds(
            @Param("now") LocalDateTime now,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE async_task
            SET status = 'RUNNING',
                attempt_count = attempt_count + 1,
                lease_worker = #{workerId},
                lease_token = #{leaseToken},
                lease_expires_at = #{leaseExpiresAt},
                started_at = COALESCE(started_at, #{now}),
                error_type = NULL,
                last_error = NULL,
                completed_at = NULL,
                updated_at = #{now}
            WHERE id = #{id}
              AND status IN ('PENDING', 'RETRY_WAIT')
              AND next_run_at <= #{now}
              AND attempt_count < max_attempts
            """)
    int claim(
            @Param("id") long id,
            @Param("workerId") String workerId,
            @Param("leaseToken") String leaseToken,
            @Param("leaseExpiresAt") LocalDateTime leaseExpiresAt,
            @Param("now") LocalDateTime now
    );

    @Insert("""
            INSERT INTO async_task_attempt(
                task_id, attempt_no, worker_id, lease_token,
                status, started_at
            ) VALUES (
                #{taskId}, #{attemptNo}, #{workerId}, #{leaseToken},
                'RUNNING', #{startedAt}
            )
            """)
    int insertAttempt(
            @Param("taskId") long taskId,
            @Param("attemptNo") int attemptNo,
            @Param("workerId") String workerId,
            @Param("leaseToken") String leaseToken,
            @Param("startedAt") LocalDateTime startedAt
    );

    @Select("""
            SELECT id, task_id, attempt_no, worker_id, lease_token, status,
                   error_type, error_message, started_at, finished_at
            FROM async_task_attempt
            WHERE task_id = #{taskId}
            ORDER BY attempt_no DESC
            LIMIT 1
            """)
    AsyncTaskAttemptRecord selectLatestAttempt(
            @Param("taskId") long taskId
    );

    @Update("""
            UPDATE async_task
            SET lease_expires_at = #{leaseExpiresAt},
                updated_at = #{now}
            WHERE task_no = #{taskNo}
              AND status = 'RUNNING'
              AND lease_token = #{leaseToken}
              AND lease_expires_at > #{now}
            """)
    int renewLease(
            @Param("taskNo") String taskNo,
            @Param("leaseToken") String leaseToken,
            @Param("leaseExpiresAt") LocalDateTime leaseExpiresAt,
            @Param("now") LocalDateTime now
    );

    @Select("""
            SELECT
            """ + COLUMNS + """
            FROM async_task
            WHERE status = 'RUNNING'
              AND lease_worker = #{workerId}
              AND lease_expires_at > #{now}
            ORDER BY id
            LIMIT 100
            """)
    List<AsyncTaskRecord> selectOwnedRunning(
            @Param("workerId") String workerId,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE async_task
            SET status = 'SUCCEEDED',
                lease_worker = NULL,
                lease_token = NULL,
                lease_expires_at = NULL,
                error_type = NULL,
                last_error = NULL,
                completed_at = #{now},
                updated_at = #{now}
            WHERE task_no = #{taskNo}
              AND status = 'RUNNING'
              AND lease_token = #{leaseToken}
            """)
    int completeSuccess(
            @Param("taskNo") String taskNo,
            @Param("leaseToken") String leaseToken,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE async_task_attempt
            SET status = 'SUCCEEDED',
                finished_at = #{now}
            WHERE task_id = #{taskId}
              AND attempt_no = #{attemptNo}
              AND status = 'RUNNING'
            """)
    int completeAttemptSuccess(
            @Param("taskId") long taskId,
            @Param("attemptNo") int attemptNo,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE async_task
            SET status = #{status},
                next_run_at = #{nextRunAt},
                lease_worker = NULL,
                lease_token = NULL,
                lease_expires_at = NULL,
                error_type = #{errorType},
                last_error = #{lastError},
                completed_at = #{completedAt},
                updated_at = #{now}
            WHERE task_no = #{taskNo}
              AND status = 'RUNNING'
              AND lease_token = #{leaseToken}
            """)
    int recordFailure(
            @Param("taskNo") String taskNo,
            @Param("leaseToken") String leaseToken,
            @Param("status") String status,
            @Param("nextRunAt") LocalDateTime nextRunAt,
            @Param("errorType") String errorType,
            @Param("lastError") String lastError,
            @Param("completedAt") LocalDateTime completedAt,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE async_task_attempt
            SET status = 'FAILED',
                error_type = #{errorType},
                error_message = #{errorMessage},
                finished_at = #{now}
            WHERE task_id = #{taskId}
              AND attempt_no = #{attemptNo}
              AND status = 'RUNNING'
            """)
    int completeAttemptFailure(
            @Param("taskId") long taskId,
            @Param("attemptNo") int attemptNo,
            @Param("errorType") String errorType,
            @Param("errorMessage") String errorMessage,
            @Param("now") LocalDateTime now
    );

    @Select("""
            SELECT
            """ + COLUMNS + """
            FROM async_task
            WHERE status = 'RUNNING'
              AND lease_expires_at IS NOT NULL
              AND lease_expires_at <= #{now}
            ORDER BY lease_expires_at, id
            LIMIT 100
            """)
    List<AsyncTaskRecord> selectExpiredRunning(
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE async_task
            SET status = CASE
                    WHEN attempt_count < max_attempts THEN 'RETRY_WAIT'
                    ELSE 'FAILED'
                END,
                next_run_at = #{now},
                lease_worker = NULL,
                lease_token = NULL,
                lease_expires_at = NULL,
                error_type = 'LEASE_EXPIRED',
                last_error = 'Worker 租约超时，任务已回收',
                completed_at = CASE
                    WHEN attempt_count < max_attempts THEN NULL
                    ELSE #{now}
                END,
                updated_at = #{now}
            WHERE id = #{id}
              AND status = 'RUNNING'
              AND lease_expires_at IS NOT NULL
              AND lease_expires_at <= #{now}
            """)
    int recoverExpired(
            @Param("id") long id,
            @Param("now") LocalDateTime now
    );

    @Update("""
            UPDATE async_task_attempt
            SET status = 'LEASE_EXPIRED',
                error_type = 'LEASE_EXPIRED',
                error_message = 'Worker 租约超时',
                finished_at = #{now}
            WHERE task_id = #{taskId}
              AND attempt_no = #{attemptNo}
              AND status = 'RUNNING'
            """)
    int markAttemptLeaseExpired(
            @Param("taskId") long taskId,
            @Param("attemptNo") int attemptNo,
            @Param("now") LocalDateTime now
    );

    @Select("""
            SELECT
            """ + COLUMNS + """
            FROM async_task
            WHERE (#{status} IS NULL OR status = #{status})
              AND (#{taskType} IS NULL OR task_type = #{taskType})
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<AsyncTaskRecord> list(
            @Param("status") String status,
            @Param("taskType") String taskType,
            @Param("limit") int limit
    );

    @Update("""
            UPDATE async_task
            SET status = 'PENDING',
                max_attempts = max_attempts + 1,
                next_run_at = #{now},
                lease_worker = NULL,
                lease_token = NULL,
                lease_expires_at = NULL,
                error_type = NULL,
                last_error = NULL,
                completed_at = NULL,
                updated_at = #{now}
            WHERE task_no = #{taskNo}
              AND status = 'FAILED'
            """)
    int requeueFailed(
            @Param("taskNo") String taskNo,
            @Param("now") LocalDateTime now
    );
}
