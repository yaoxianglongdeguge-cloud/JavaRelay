package com.example.javarelay.datamanage.mapper;

import com.example.javarelay.datamanage.entity.OrderMessage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderMessageMapper {

    // useGeneratedKeys：发送后要把 id 带回去，推给前端时用作游标
    @Insert("INSERT INTO order_message (order_id, from_type, from_id, to_type, to_id, content) " +
            "VALUES (#{orderId}, #{fromType}, #{fromId}, #{toType}, #{toId}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(OrderMessage message);

    // 增量拉取：afterId 之前的不再返回，配合前端轮询
    @Select("SELECT * FROM order_message WHERE order_id = #{orderId} AND id > #{afterId} " +
            "ORDER BY id ASC LIMIT #{limit}")
    List<OrderMessage> selectAfter(@Param("orderId") Long orderId,
                                   @Param("afterId") long afterId,
                                   @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM order_message WHERE order_id = #{orderId}")
    int countByOrder(@Param("orderId") Long orderId);
}
