package com.yunshangdongshi.inventory.persistence;

import com.yunshangdongshi.inventory.domain.InventoryStock;
import com.yunshangdongshi.inventory.domain.InventoryWarningView;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

public interface InventoryMapper {
    @Insert("""
            INSERT INTO inventory_stock(
                village_id, product_id, available_quantity, warning_threshold
            ) VALUES (#{villageId}, #{productId}, #{quantity}, #{warningThreshold})
            ON DUPLICATE KEY UPDATE
                available_quantity = available_quantity + VALUES(available_quantity),
                warning_threshold = COALESCE(VALUES(warning_threshold), warning_threshold),
                version = version + 1
            """)
    int insertStock(
            @Param("villageId") long villageId,
            @Param("productId") long productId,
            @Param("quantity") int quantity,
            @Param("warningThreshold") Integer warningThreshold
    );

    @Update("""
            UPDATE inventory_stock
            SET available_quantity = #{availableQuantity},
                warning_threshold = COALESCE(#{warningThreshold}, warning_threshold),
                version = version + 1
            WHERE product_id = #{productId}
              AND village_id = #{villageId}
            """)
    int updateStock(
            @Param("villageId") long villageId,
            @Param("productId") long productId,
            @Param("availableQuantity") int availableQuantity,
            @Param("warningThreshold") Integer warningThreshold
    );

    @Select("""
            SELECT id, village_id, product_id, available_quantity, reserved_quantity,
                   sold_quantity, warning_threshold, version
            FROM inventory_stock WHERE product_id = #{productId} FOR UPDATE
            """)
    InventoryStock selectForUpdate(@Param("productId") long productId);

    @Select("""
            SELECT id, village_id, product_id, available_quantity, reserved_quantity,
                   sold_quantity, warning_threshold, version
            FROM inventory_stock
            WHERE product_id = #{productId} AND village_id = #{villageId}
            """)
    InventoryStock selectByProduct(
            @Param("productId") long productId,
            @Param("villageId") long villageId
    );

    @Select("""
            SELECT id, village_id, product_id, available_quantity, reserved_quantity,
                   sold_quantity, warning_threshold, version
            FROM inventory_stock
            WHERE (#{villageId} IS NULL OR village_id = #{villageId})
            ORDER BY product_id
            """)
    List<InventoryStock> list(@Param("villageId") Long villageId);

    @Select("""
            SELECT id, village_id, product_id, available_quantity, reserved_quantity,
                   warning_threshold,
                   CASE
                       WHEN available_quantity = 0 THEN 'SOLD_OUT'
                       ELSE 'LOW_STOCK'
                   END AS warning_type
            FROM inventory_stock
            WHERE (#{villageId} IS NULL OR village_id = #{villageId})
              AND (
                  available_quantity = 0
                  OR (warning_threshold IS NOT NULL AND available_quantity <= warning_threshold)
              )
            ORDER BY available_quantity, product_id
            """)
    List<InventoryWarningView> listWarnings(@Param("villageId") Long villageId);

    @Update("""
            UPDATE inventory_stock
            SET available_quantity = available_quantity - #{quantity},
                reserved_quantity = reserved_quantity + #{quantity},
                version = version + 1
            WHERE product_id = #{productId}
              AND village_id = #{villageId}
              AND available_quantity >= #{quantity}
            """)
    int reserveAtomic(
            @Param("productId") long productId,
            @Param("villageId") long villageId,
            @Param("quantity") int quantity
    );

    @Update("""
            UPDATE inventory_stock
            SET available_quantity = available_quantity - #{quantity},
                version = version + 1
            WHERE product_id = #{productId}
              AND village_id = #{villageId}
              AND available_quantity >= #{quantity}
            """)
    int deductAvailable(
            @Param("productId") long productId,
            @Param("villageId") long villageId,
            @Param("quantity") int quantity
    );
    @Update("""
            UPDATE inventory_stock
            SET reserved_quantity = reserved_quantity - #{quantity},
                sold_quantity = sold_quantity + #{quantity},
                version = version + 1
            WHERE product_id = #{productId} AND reserved_quantity >= #{quantity}
            """)
    int confirm(@Param("productId") long productId, @Param("quantity") int quantity);

    @Update("""
            UPDATE inventory_stock
            SET available_quantity = available_quantity + #{quantity},
                reserved_quantity = reserved_quantity - #{quantity},
                version = version + 1
            WHERE product_id = #{productId} AND reserved_quantity >= #{quantity}
            """)
    int release(@Param("productId") long productId, @Param("quantity") int quantity);

    @Update("""
            UPDATE inventory_stock
            SET available_quantity = available_quantity + #{quantity},
                sold_quantity = sold_quantity - #{quantity},
                version = version + 1
            WHERE product_id = #{productId} AND sold_quantity >= #{quantity}
            """)
    int restoreSold(@Param("productId") long productId, @Param("quantity") int quantity);

    @Insert("""
            INSERT INTO inventory_reservation(
                reservation_no, order_no, village_id, product_id, quantity, status, expires_at
            ) VALUES (
                #{reservationNo}, #{orderNo}, #{villageId}, #{productId},
                #{quantity}, 'LOCKED', #{expiresAt}
            )
            """)
    int insertReservation(
            @Param("reservationNo") String reservationNo,
            @Param("orderNo") String orderNo,
            @Param("villageId") long villageId,
            @Param("productId") long productId,
            @Param("quantity") int quantity,
            @Param("expiresAt") LocalDateTime expiresAt
    );

    @Select("""
            SELECT id, reservation_no, order_no, village_id, product_id, quantity, status
            FROM inventory_reservation
            WHERE order_no = #{orderNo} FOR UPDATE
            """)
    List<ReservationRecord> reservationsForUpdate(@Param("orderNo") String orderNo);

    @Update("""
            UPDATE inventory_reservation SET status = #{toStatus}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id} AND status = #{fromStatus}
            """)
    int transitionReservation(
            @Param("id") long id,
            @Param("fromStatus") String fromStatus,
            @Param("toStatus") String toStatus
    );

    @Insert("""
            INSERT INTO inventory_ledger(
                village_id, product_id, business_type, business_no, change_type,
                change_quantity, before_quantity, after_quantity, operator_user_id, remark
            ) VALUES (
                #{villageId}, #{productId}, #{businessType}, #{businessNo}, #{changeType},
                #{changeQuantity}, #{beforeQuantity}, #{afterQuantity}, #{operatorUserId}, #{remark}
            )
            """)
    int insertLedger(
            @Param("villageId") long villageId,
            @Param("productId") long productId,
            @Param("businessType") String businessType,
            @Param("businessNo") String businessNo,
            @Param("changeType") String changeType,
            @Param("changeQuantity") int changeQuantity,
            @Param("beforeQuantity") int beforeQuantity,
            @Param("afterQuantity") int afterQuantity,
            @Param("operatorUserId") Long operatorUserId,
            @Param("remark") String remark
    );

    class ReservationRecord {
        private Long id;
        private String reservationNo;
        private String orderNo;
        private Long villageId;
        private Long productId;
        private int quantity;
        private String status;
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getReservationNo() { return reservationNo; }
        public void setReservationNo(String reservationNo) { this.reservationNo = reservationNo; }
        public String getOrderNo() { return orderNo; }
        public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
        public Long getVillageId() { return villageId; }
        public void setVillageId(Long villageId) { this.villageId = villageId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}

