package com.yunshangdongshi.order.persistence;

import com.yunshangdongshi.order.domain.CartItemRecord;
import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

public interface CartMapper {
    @Insert("""
            INSERT INTO shopping_cart_item(
                user_id, village_id, product_id, quantity, added_price, selected
            )
            VALUES (#{userId}, #{villageId}, #{productId}, #{quantity}, #{addedPrice}, 1)
            ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity), selected = 1
            """)
    int add(@Param("userId") long userId, @Param("villageId") long villageId,
            @Param("productId") long productId, @Param("quantity") int quantity,
            @Param("addedPrice") BigDecimal addedPrice);

    @Select("""
            SELECT id, user_id, village_id, product_id, quantity, added_price, selected
            FROM shopping_cart_item
            WHERE user_id = #{userId} AND village_id = #{villageId}
            ORDER BY id
            """)
    List<CartItemRecord> list(@Param("userId") long userId, @Param("villageId") long villageId);

    @Select("""
            SELECT id, user_id, village_id, product_id, quantity, added_price, selected
            FROM shopping_cart_item
            WHERE user_id = #{userId} AND village_id = #{villageId} AND selected = 1
            """)
    List<CartItemRecord> selected(@Param("userId") long userId, @Param("villageId") long villageId);

    @Select("""
            SELECT id, user_id, village_id, product_id, quantity, added_price, selected
            FROM shopping_cart_item
            WHERE id = #{itemId} AND user_id = #{userId}
            """)
    CartItemRecord selectOwned(@Param("itemId") long itemId, @Param("userId") long userId);

    @Update("""
            UPDATE shopping_cart_item
            SET quantity = #{quantity}
            WHERE id = #{itemId} AND user_id = #{userId}
            """)
    int updateQuantity(
            @Param("itemId") long itemId,
            @Param("userId") long userId,
            @Param("quantity") int quantity
    );

    @Update("""
            UPDATE shopping_cart_item
            SET selected = #{selected}
            WHERE id = #{itemId} AND user_id = #{userId}
            """)
    int updateSelected(
            @Param("itemId") long itemId,
            @Param("userId") long userId,
            @Param("selected") boolean selected
    );

    @Update("""
            UPDATE shopping_cart_item
            SET selected = #{selected}
            WHERE user_id = #{userId} AND village_id = #{villageId}
            """)
    int setAllSelected(
            @Param("userId") long userId,
            @Param("villageId") long villageId,
            @Param("selected") boolean selected
    );

    @Delete("DELETE FROM shopping_cart_item WHERE id = #{itemId} AND user_id = #{userId}")
    int delete(@Param("itemId") long itemId, @Param("userId") long userId);

    @Delete("DELETE FROM shopping_cart_item WHERE user_id = #{userId} AND village_id = #{villageId} AND selected = 1")
    int clearSelected(@Param("userId") long userId, @Param("villageId") long villageId);
}
