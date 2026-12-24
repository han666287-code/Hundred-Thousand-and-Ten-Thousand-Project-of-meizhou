package com.yunshangdongshi.order.persistence;

import com.yunshangdongshi.order.domain.CartItemRecord;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface CartMapper {
    @Insert("""
            INSERT INTO shopping_cart_item(user_id, village_id, product_id, quantity, selected)
            VALUES (#{userId}, #{villageId}, #{productId}, #{quantity}, 1)
            ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity), selected = 1
            """)
    int add(@Param("userId") long userId, @Param("villageId") long villageId,
            @Param("productId") long productId, @Param("quantity") int quantity);

    @Select("""
            SELECT id, user_id, village_id, product_id, quantity, selected
            FROM shopping_cart_item
            WHERE user_id = #{userId} AND village_id = #{villageId}
            ORDER BY id
            """)
    List<CartItemRecord> list(@Param("userId") long userId, @Param("villageId") long villageId);

    @Select("""
            SELECT id, user_id, village_id, product_id, quantity, selected
            FROM shopping_cart_item
            WHERE user_id = #{userId} AND village_id = #{villageId} AND selected = 1
            """)
    List<CartItemRecord> selected(@Param("userId") long userId, @Param("villageId") long villageId);

    @Delete("DELETE FROM shopping_cart_item WHERE id = #{itemId} AND user_id = #{userId}")
    int delete(@Param("itemId") long itemId, @Param("userId") long userId);

    @Delete("DELETE FROM shopping_cart_item WHERE user_id = #{userId} AND village_id = #{villageId} AND selected = 1")
    int clearSelected(@Param("userId") long userId, @Param("villageId") long villageId);
}
