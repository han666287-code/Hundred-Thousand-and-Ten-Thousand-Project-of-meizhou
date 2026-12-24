package com.yunshangdongshi.logistics.persistence;

import org.apache.ibatis.annotations.*;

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
            INSERT INTO logistics_tracking(package_no, tracking_status, tracking_summary, queried_at)
            VALUES (#{packageNo}, #{status}, #{summary}, CURRENT_TIMESTAMP)
            """)
    int tracking(@Param("packageNo") String packageNo, @Param("status") String status, @Param("summary") String summary);
}
