package com.example.javarelay.orderstatus.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import com.example.javarelay.orderstatus.entity.OrderDetail;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface OrderDetailMapper extends BaseMapper<OrderDetail> {

    @Insert("INSERT INTO order_detail (order_id, passenger_id, route_snapshot, estimated_price, actual_price, " +
            "acprice_type, esprice_type, driver_type, passenger_type, path_type, create_time, update_time) " +
            "VALUES (#{orderId}, #{passengerId}, #{routeSnapshot}, NULL, NULL, #{acpriceType}, " +
            "#{espriceType}, #{driverType}, #{passengerType}, #{pathType}, NOW(), NOW())")
    int insertDetail(OrderDetail detail);

    @Update("UPDATE order_detail SET route_id = #{routeId}, distance_km = #{distanceKm}, " +
            "duration_min = #{durationMinutes}, update_time = NOW() WHERE order_id = #{orderId}")
    int markRoute(@Param("orderId") Long orderId,
                  @Param("routeId") Long routeId,
                  @Param("distanceKm") BigDecimal distanceKm,
                  @Param("durationMinutes") Integer durationMinutes);

    @Update("UPDATE order_detail SET estimated_price = #{estimatedPrice}, update_time = NOW() " +
            "WHERE order_id = #{orderId}")
    int markPrice(@Param("orderId") Long orderId, @Param("estimatedPrice") BigDecimal estimatedPrice);

    @Update("UPDATE order_detail SET actual_price = #{actualPrice}, update_time = NOW() WHERE order_id = #{orderId}")
    int markSettled(@Param("orderId") Long orderId, @Param("actualPrice") BigDecimal actualPrice);

    @Update("UPDATE order_detail SET actual_price = NULL, update_time = NOW() WHERE order_id = #{orderId}")
    int clearActualPrice(@Param("orderId") Long orderId);

    @Select("SELECT acprice_type FROM order_detail WHERE order_id = #{orderId}")
    String getActualPriceType(@Param("orderId") Long orderId);

    @Select("SELECT * FROM order_detail WHERE order_id = #{orderId}")
    OrderDetail selectByOrderId(@Param("orderId") Long orderId);

    // 派单引擎批量取乘客侧指标：一次 IN 查完，避免逐单查
    @Select("<script>SELECT o.id AS orderId, o.passenger_id AS passengerId, " +
            "d.route_snapshot AS routeSnapshot, IFNULL(p.score, 5.0) AS score " +
            "FROM orders o " +
            "JOIN order_detail d ON d.order_id = o.id " +
            "LEFT JOIN passengers p ON p.passenger_id = o.passenger_id " +
            "WHERE o.id IN " +
            "<foreach collection='orderIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<PassengerCandidate> selectPassengerCandidates(@Param("orderIds") List<Long> orderIds);
}