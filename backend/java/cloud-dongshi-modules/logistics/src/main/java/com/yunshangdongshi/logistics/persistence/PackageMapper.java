package com.yunshangdongshi.logistics.persistence;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

public interface PackageMapper {
    @Insert("""
            INSERT INTO shipment_package(package_no, order_no, carrier_code, tracking_no, status)
            VALUES (#{packageNo}, #{orderNo}, #{carrierCode}, #{trackingNo}, 'CREATED')
            """)
    int insert(@Param("packageNo") String packageNo, @Param("orderNo") String orderNo,
               @Param("carrierCode") String carrierCode, @Param("trackingNo") String trackingNo);

    @Update("UPDATE shipment_package SET status = #{status} WHERE package_no = #{packageNo}")
    int updateStatus(@Param("packageNo") String packageNo, @Param("status") String status);

    @Insert("""
            INSERT IGNORE INTO logistics_tracking(
                package_no, tracking_status, tracking_summary, queried_at, result_digest
            ) VALUES (
                #{packageNo}, #{status}, #{summary}, CURRENT_TIMESTAMP, #{digest}
            )
            """)
    int tracking(
            @Param("packageNo") String packageNo,
            @Param("status") String status,
            @Param("summary") String summary,
            @Param("digest") String digest
    );

    @Select("""
            SELECT package_no, order_no, carrier_code, tracking_no, status
            FROM shipment_package
            WHERE order_no = #{orderNo}
            ORDER BY id
            """)
    List<PackageRecord> selectByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
            SELECT package_no, order_no, carrier_code, tracking_no, status
            FROM shipment_package WHERE package_no = #{packageNo}
            """)
    PackageRecord selectByPackageNo(@Param("packageNo") String packageNo);
    @Select("""
            SELECT package_no, tracking_status, tracking_summary, queried_at
            FROM logistics_tracking
            WHERE package_no = #{packageNo}
            ORDER BY id DESC
            LIMIT 20
            """)
    List<TrackingRecord> selectTracking(@Param("packageNo") String packageNo);

    class PackageRecord {
        private String packageNo;
        private String orderNo;
        private String carrierCode;
        private String trackingNo;
        private String status;

        public String getPackageNo() { return packageNo; }
        public void setPackageNo(String packageNo) { this.packageNo = packageNo; }
        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
        public String getCarrierCode() { return carrierCode; }
        public void setCarrierCode(String carrierCode) { this.carrierCode = carrierCode; }
        public String getTrackingNo() { return trackingNo; }
        public void setTrackingNo(String trackingNo) { this.trackingNo = trackingNo; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    class TrackingRecord {
        private String packageNo;
        private String trackingStatus;
        private String trackingSummary;
        private LocalDateTime queriedAt;

        public String getPackageNo() { return packageNo; }
        public void setPackageNo(String packageNo) { this.packageNo = packageNo; }
        public String getTrackingStatus() { return trackingStatus; }
        public void setTrackingStatus(String trackingStatus) { this.trackingStatus = trackingStatus; }
        public String getTrackingSummary() { return trackingSummary; }
        public void setTrackingSummary(String trackingSummary) { this.trackingSummary = trackingSummary; }
        public LocalDateTime getQueriedAt() { return queriedAt; }
        public void setQueriedAt(LocalDateTime queriedAt) { this.queriedAt = queriedAt; }
    }
}

