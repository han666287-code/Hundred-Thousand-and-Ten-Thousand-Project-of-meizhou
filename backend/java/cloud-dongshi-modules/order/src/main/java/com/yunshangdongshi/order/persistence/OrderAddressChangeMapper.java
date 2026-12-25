package com.yunshangdongshi.order.persistence;

import com.yunshangdongshi.order.domain.OrderAddressChangeRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrderAddressChangeMapper {
    @Insert("""
            INSERT INTO order_address_change(
                change_no, order_no, village_id, operator_user_id,
                previous_receiver_name, previous_receiver_mobile,
                previous_province, previous_city, previous_district, previous_address,
                new_receiver_name, new_receiver_mobile,
                new_province, new_city, new_district, new_address, reason
            ) VALUES (
                #{changeNo}, #{orderNo}, #{villageId}, #{operatorUserId},
                #{previousReceiverName}, #{previousReceiverMobile},
                #{previousProvince}, #{previousCity}, #{previousDistrict}, #{previousAddress},
                #{newReceiverName}, #{newReceiverMobile},
                #{newProvince}, #{newCity}, #{newDistrict}, #{newAddress}, #{reason}
            )
            """)
    int insert(
            @Param("changeNo") String changeNo,
            @Param("orderNo") String orderNo,
            @Param("villageId") long villageId,
            @Param("operatorUserId") long operatorUserId,
            @Param("previousReceiverName") String previousReceiverName,
            @Param("previousReceiverMobile") String previousReceiverMobile,
            @Param("previousProvince") String previousProvince,
            @Param("previousCity") String previousCity,
            @Param("previousDistrict") String previousDistrict,
            @Param("previousAddress") String previousAddress,
            @Param("newReceiverName") String newReceiverName,
            @Param("newReceiverMobile") String newReceiverMobile,
            @Param("newProvince") String newProvince,
            @Param("newCity") String newCity,
            @Param("newDistrict") String newDistrict,
            @Param("newAddress") String newAddress,
            @Param("reason") String reason
    );

    @Select("""
            SELECT id, change_no, order_no, village_id, operator_user_id,
                   previous_receiver_name, previous_receiver_mobile,
                   previous_province, previous_city, previous_district, previous_address,
                   new_receiver_name, new_receiver_mobile,
                   new_province, new_city, new_district, new_address, reason, created_at
            FROM order_address_change
            WHERE order_no = #{orderNo}
            ORDER BY id DESC
            """)
    List<OrderAddressChangeRecord> listByOrderNo(@Param("orderNo") String orderNo);

    @Select("""
            SELECT id, change_no, order_no, village_id, operator_user_id,
                   previous_receiver_name, previous_receiver_mobile,
                   previous_province, previous_city, previous_district, previous_address,
                   new_receiver_name, new_receiver_mobile,
                   new_province, new_city, new_district, new_address, reason, created_at
            FROM order_address_change
            WHERE change_no = #{changeNo}
            """)
    OrderAddressChangeRecord selectByChangeNo(@Param("changeNo") String changeNo);
}
