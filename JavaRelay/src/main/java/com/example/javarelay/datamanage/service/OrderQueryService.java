package com.example.javarelay.datamanage.service;

import com.example.javarelay.datamanage.dto.DriverLocationView;
import com.example.javarelay.datamanage.dto.OrderView;
import com.example.javarelay.datamanage.dto.PickupRouteView;

import java.util.List;

public interface OrderQueryService {

    // 乘客当前进行中的订单，没有返回 null
    OrderView passengerCurrent(Long passengerId);

    // 乘客按 id 查，非本人的订单一律查不到
    OrderView passengerOrder(Long passengerId, Long orderId);

    List<OrderView> passengerHistory(Long passengerId, int limit);

    // 司机当前进行中的订单，没有返回 null
    OrderView driverCurrent(Long driverId);

    // 司机历史订单
    List<OrderView> driverHistory(Long driverId, int limit);

    // 司机 -> 上车点 的接驾路线；司机没上报位置或没订单时返回 null
    PickupRouteView pickupRouteForDriver(Long driverId);

    // 乘客视角看司机 -> 上车点
    PickupRouteView pickupRouteForPassenger(Long passengerId);

    // 只看司机当前在哪（纯 Redis，不调高德），用于前端让司机点在路线上动
    DriverLocationView driverLocationForPassenger(Long passengerId);
}