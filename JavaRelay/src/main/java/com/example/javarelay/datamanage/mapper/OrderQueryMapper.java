package com.example.javarelay.datamanage.mapper;

import com.example.javarelay.datamanage.route.entity.Route;
import com.example.javarelay.orderstatus.entity.Order;
import com.example.javarelay.orderstatus.entity.OrderDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderQueryMapper {

    @Select("SELECT * FROM orders WHERE id = #{orderId}")
    Order selectOrder(@Param("orderId") Long orderId);

    @Select("SELECT * FROM orders WHERE passenger_id = #{passengerId} AND active_flag = 1 " +
            "ORDER BY id DESC LIMIT 1")
    Order selectActiveByPassenger(@Param("passengerId") Long passengerId);

    @Select("SELECT * FROM orders WHERE driver_id = #{driverId} AND active_flag = 1 " +
            "ORDER BY id DESC LIMIT 1")
    Order selectActiveByDriver(@Param("driverId") Long driverId);

    @Select("SELECT * FROM orders WHERE passenger_id = #{passengerId} ORDER BY id DESC LIMIT #{limit}")
    List<Order> selectHistoryByPassenger(@Param("passengerId") Long passengerId, @Param("limit") int limit);

    @Select("SELECT * FROM orders WHERE driver_id = #{driverId} ORDER BY id DESC LIMIT #{limit}")
    List<Order> selectHistoryByDriver(@Param("driverId") Long driverId, @Param("limit") int limit);

    @Select("SELECT * FROM order_detail WHERE order_id = #{orderId}")
    OrderDetail selectDetail(@Param("orderId") Long orderId);

    @Select("SELECT * FROM route WHERE id = #{routeId}")
    Route selectRoute(@Param("routeId") Long routeId);

    // 批量查详情：列表场景用，避免逐条查询
    @Select("<script>SELECT * FROM order_detail WHERE order_id IN " +
            "<foreach item='id' collection='orderIds' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<OrderDetail> selectDetailByOrderIds(@Param("orderIds") List<Long> orderIds);

    // 批量查路线
    @Select("<script>SELECT * FROM route WHERE id IN " +
            "<foreach item='id' collection='routeIds' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<Route> selectRouteByIds(@Param("routeIds") List<Long> routeIds);
}