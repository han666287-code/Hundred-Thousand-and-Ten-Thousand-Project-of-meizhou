package com.yunshangdongshi.system.persistence;

import com.yunshangdongshi.system.domain.AnalyticsProjectionRecord;
import com.yunshangdongshi.system.domain.AnalyticsSummaryRecord;
import com.yunshangdongshi.system.domain.MetricAggregateRecord;
import com.yunshangdongshi.system.domain.MetricDefinitionRecord;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface AnalyticsProjectionMapper {
    String PROJECTION_FILTER = """
            WHERE p.metric_version = #{metricVersion}
              AND p.business_date &gt;= #{fromDate}
              AND p.business_date &lt; #{toDateExclusive}
              AND p.metric_code IN
              <foreach collection="metricCodes" item="metricCode"
                       open="(" separator="," close=")">
                  #{metricCode}
              </foreach>
              <if test="domainCode != null">
                  AND p.domain_code = #{domainCode}
              </if>
              <choose>
                  <when test="villageId != null">
                      AND p.scope_type = 'VILLAGE'
                      AND p.scope_id = #{villageId}
                  </when>
                  <otherwise>
                      AND (
                          1 = 0
                          <if test="includeVillage">
                              OR (
                              p.scope_type = 'VILLAGE'
                              <if test="!allVillages">
                                  AND p.scope_id IN
                                  <foreach collection="allowedVillageIds"
                                           item="villageIdItem"
                                           open="(" separator="," close=")">
                                      #{villageIdItem}
                                  </foreach>
                              </if>
                              )
                          </if>
                          <if test="includePlatform">
                              OR p.scope_type = 'PLATFORM'
                          </if>
                          <if test="includeGac">
                              OR p.scope_type = 'GAC'
                          </if>
                      )
                  </otherwise>
              </choose>
            """;

    @Select("""
            SELECT id, metric_code, metric_version, metric_name, domain_code,
                   scope_type, aggregation_type, required_permission, unit,
                   source_tables, definition_text, status
            FROM metric_definition
            WHERE status = 'ACTIVE'
              AND metric_version = #{metricVersion}
            ORDER BY domain_code, metric_code, metric_version
            """)
    List<MetricDefinitionRecord> selectActiveDefinitions(
            @Param("metricVersion") String metricVersion
    );

    @Select("""
            SELECT id
            FROM metric_definition
            WHERE metric_version = #{metricVersion}
              AND status = 'ACTIVE'
            ORDER BY id
            FOR UPDATE
            """)
    List<Long> lockDefinitions(
            @Param("metricVersion") String metricVersion
    );

    @Delete("""
            DELETE FROM analytics_projection
            WHERE metric_version = #{metricVersion}
              AND business_date >= #{fromDate}
              AND business_date < #{toDateExclusive}
            """)
    int deleteProjectionRange(
            @Param("metricVersion") String metricVersion,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDateExclusive") LocalDate toDateExclusive
    );

    @Insert("""
            INSERT INTO analytics_projection(
                metric_code, metric_version, domain_code, scope_type, scope_id,
                business_date, metric_value, sample_count, source_max_id,
                source_digest, rebuilt_by, rebuilt_at
            ) VALUES (
                #{metricCode}, #{metricVersion}, #{domainCode}, #{scopeType},
                #{scopeId}, #{businessDate}, #{metricValue}, #{sampleCount},
                #{sourceMaxId}, #{sourceDigest}, #{rebuiltBy}, #{rebuiltAt}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertProjection(AnalyticsProjectionRecord projection);

    @Select("""
            <script>
            SELECT p.metric_code, p.metric_version, p.domain_code,
                   p.scope_type, p.scope_id, p.business_date,
                   p.metric_value, p.sample_count, p.source_max_id,
                   p.source_digest, p.rebuilt_by, p.rebuilt_at
            FROM analytics_projection p
            """ + PROJECTION_FILTER + """
            ORDER BY p.business_date DESC, p.metric_code,
                     p.scope_type, p.scope_id
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AnalyticsProjectionRecord> selectProjectionRows(
            @Param("metricVersion") String metricVersion,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDateExclusive") LocalDate toDateExclusive,
            @Param("metricCodes") List<String> metricCodes,
            @Param("domainCode") String domainCode,
            @Param("villageId") Long villageId,
            @Param("includeVillage") boolean includeVillage,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("includePlatform") boolean includePlatform,
            @Param("includeGac") boolean includeGac,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM analytics_projection p
            """ + PROJECTION_FILTER + """
            </script>
            """)
    long countProjectionRows(
            @Param("metricVersion") String metricVersion,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDateExclusive") LocalDate toDateExclusive,
            @Param("metricCodes") List<String> metricCodes,
            @Param("domainCode") String domainCode,
            @Param("villageId") Long villageId,
            @Param("includeVillage") boolean includeVillage,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("includePlatform") boolean includePlatform,
            @Param("includeGac") boolean includeGac
    );

    @Select("""
            <script>
            SELECT p.metric_code, p.metric_version, p.domain_code,
                   p.scope_type, p.scope_id,
                   SUM(p.metric_value) AS metric_value,
                   SUM(p.sample_count) AS sample_count,
                   COUNT(*) AS day_count
            FROM analytics_projection p
            """ + PROJECTION_FILTER + """
            GROUP BY p.metric_code, p.metric_version, p.domain_code,
                     p.scope_type, p.scope_id
            ORDER BY p.domain_code, p.metric_code,
                     p.scope_type, p.scope_id
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AnalyticsSummaryRecord> selectProjectionSummary(
            @Param("metricVersion") String metricVersion,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDateExclusive") LocalDate toDateExclusive,
            @Param("metricCodes") List<String> metricCodes,
            @Param("domainCode") String domainCode,
            @Param("villageId") Long villageId,
            @Param("includeVillage") boolean includeVillage,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("includePlatform") boolean includePlatform,
            @Param("includeGac") boolean includeGac,
            @Param("limit") int limit,
            @Param("offset") int offset
    );

    @Select("""
            <script>
            SELECT COUNT(*)
            FROM (
                SELECT p.metric_code
                FROM analytics_projection p
                """ + PROJECTION_FILTER + """
                GROUP BY p.metric_code, p.metric_version, p.domain_code,
                         p.scope_type, p.scope_id
            ) grouped_projection
            </script>
            """)
    long countProjectionSummary(
            @Param("metricVersion") String metricVersion,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDateExclusive") LocalDate toDateExclusive,
            @Param("metricCodes") List<String> metricCodes,
            @Param("domainCode") String domainCode,
            @Param("villageId") Long villageId,
            @Param("includeVillage") boolean includeVillage,
            @Param("allVillages") boolean allVillages,
            @Param("allowedVillageIds") List<Long> allowedVillageIds,
            @Param("includePlatform") boolean includePlatform,
            @Param("includeGac") boolean includeGac
    );

    @Select("""
            SELECT 'ORDER_CREATED_COUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   village_id AS scope_id,
                   CAST(created_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM sales_order
            WHERE created_at >= #{fromInclusive}
              AND created_at < #{toExclusive}
            GROUP BY village_id, CAST(created_at AS DATE)
            """)
    List<MetricAggregateRecord> selectOrderCreatedCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'ORDER_PAYABLE_AMOUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   village_id AS scope_id,
                   CAST(created_at AS DATE) AS business_date,
                   CAST(COALESCE(SUM(pay_amount), 0) AS DECIMAL(20,4))
                       AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM sales_order
            WHERE created_at >= #{fromInclusive}
              AND created_at < #{toExclusive}
            GROUP BY village_id, CAST(created_at AS DATE)
            """)
    List<MetricAggregateRecord> selectOrderPayableAmounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'PAYMENT_SUCCESS_TRANSACTION_COUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   p.village_id AS scope_id,
                   CAST(t.paid_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(t.id) AS source_max_id
            FROM payment_transaction t
            JOIN payment_plan p ON p.payment_plan_no = t.payment_plan_no
            WHERE t.status = 'SUCCESS'
              AND t.paid_at >= #{fromInclusive}
              AND t.paid_at < #{toExclusive}
            GROUP BY p.village_id, CAST(t.paid_at AS DATE)
            """)
    List<MetricAggregateRecord> selectPaymentSuccessTransactionCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'PAYMENT_SUCCESS_TRANSACTION_AMOUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   p.village_id AS scope_id,
                   CAST(t.paid_at AS DATE) AS business_date,
                   CAST(COALESCE(SUM(t.amount), 0) AS DECIMAL(20,4))
                       AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(t.id) AS source_max_id
            FROM payment_transaction t
            JOIN payment_plan p ON p.payment_plan_no = t.payment_plan_no
            WHERE t.status = 'SUCCESS'
              AND t.paid_at >= #{fromInclusive}
              AND t.paid_at < #{toExclusive}
            GROUP BY p.village_id, CAST(t.paid_at AS DATE)
            """)
    List<MetricAggregateRecord> selectPaymentSuccessTransactionAmounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'SHIPMENT_CREATED_COUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   o.village_id AS scope_id,
                   CAST(p.created_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(p.id) AS source_max_id
            FROM shipment_package p
            JOIN sales_order o ON o.order_no = p.order_no
            WHERE p.created_at >= #{fromInclusive}
              AND p.created_at < #{toExclusive}
            GROUP BY o.village_id, CAST(p.created_at AS DATE)
            """)
    List<MetricAggregateRecord> selectShipmentCreatedCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'AUTOMOBILE_MODEL_VIEW_COUNT' AS metric_code,
                   'GAC' AS scope_type,
                   0 AS scope_id,
                   CAST(viewed_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM automobile_model_view
            WHERE viewed_at >= #{fromInclusive}
              AND viewed_at < #{toExclusive}
            GROUP BY CAST(viewed_at AS DATE)
            """)
    List<MetricAggregateRecord> selectAutomobileViewCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'AUTOMOBILE_CONSULTATION_COUNT' AS metric_code,
                   'GAC' AS scope_type,
                   0 AS scope_id,
                   CAST(created_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM automobile_consultation
            WHERE created_at >= #{fromInclusive}
              AND created_at < #{toExclusive}
            GROUP BY CAST(created_at AS DATE)
            """)
    List<MetricAggregateRecord> selectAutomobileConsultationCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'AUTOMOBILE_TEST_DRIVE_REQUEST_COUNT' AS metric_code,
                   'GAC' AS scope_type,
                   0 AS scope_id,
                   CAST(created_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM automobile_test_drive
            WHERE status = 'REQUESTED'
              AND created_at >= #{fromInclusive}
              AND created_at < #{toExclusive}
            GROUP BY CAST(created_at AS DATE)
            """)
    List<MetricAggregateRecord> selectAutomobileTestDriveCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'BUSINESS_MESSAGE_CREATED_COUNT' AS metric_code,
                   'PLATFORM' AS scope_type,
                   0 AS scope_id,
                   CAST(created_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM user_message
            WHERE created_at >= #{fromInclusive}
              AND created_at < #{toExclusive}
            GROUP BY CAST(created_at AS DATE)
            """)
    List<MetricAggregateRecord> selectBusinessMessageCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'ANNOUNCEMENT_PUBLISHED_COUNT' AS metric_code,
                   'PLATFORM' AS scope_type,
                   0 AS scope_id,
                   CAST(published_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM announcement
            WHERE published_at IS NOT NULL
              AND published_at >= #{fromInclusive}
              AND published_at < #{toExclusive}
            GROUP BY CAST(published_at AS DATE)
            """)
    List<MetricAggregateRecord> selectAnnouncementPublishedCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'SHARE_VISIT_COUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   l.village_id AS scope_id,
                   CAST(v.visited_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(v.id) AS source_max_id
            FROM share_visit v
            JOIN share_link l ON l.id = v.share_link_id
            WHERE v.visited_at >= #{fromInclusive}
              AND v.visited_at < #{toExclusive}
            GROUP BY l.village_id, CAST(v.visited_at AS DATE)
            """)
    List<MetricAggregateRecord> selectShareVisitCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );

    @Select("""
            SELECT 'SHARE_ORDER_ATTRIBUTION_COUNT' AS metric_code,
                   'VILLAGE' AS scope_type,
                   village_id AS scope_id,
                   CAST(attributed_at AS DATE) AS business_date,
                   CAST(COUNT(*) AS DECIMAL(20,4)) AS metric_value,
                   COUNT(*) AS sample_count,
                   MAX(id) AS source_max_id
            FROM share_order_attribution
            WHERE attributed_at >= #{fromInclusive}
              AND attributed_at < #{toExclusive}
            GROUP BY village_id, CAST(attributed_at AS DATE)
            """)
    List<MetricAggregateRecord> selectShareOrderAttributionCounts(
            @Param("fromInclusive") LocalDateTime fromInclusive,
            @Param("toExclusive") LocalDateTime toExclusive
    );
}
