package com.example.javarelay.datamanage.service.impl;

import com.example.javarelay.datamanage.dto.DriverLocationView;
import com.example.javarelay.datamanage.dto.OrderView;
import com.example.javarelay.datamanage.dto.PickupRouteView;
import com.example.javarelay.datamanage.service.DriverGeoService;
import com.example.javarelay.datamanage.route.entity.Route;
import com.example.javarelay.datamanage.route.service.RouteService;
import org.springframework.data.geo.Point;
import java.math.BigDecimal;
import com.example.javarelay.datamanage.mapper.OrderQueryMapper;
import com.example.javarelay.datamanage.service.OrderQueryService;
import com.example.javarelay.orderstatus.constants.statusenum.OrderStatusEnum;
import com.example.javarelay.orderstatus.entity.Order;
import com.example.javarelay.orderstatus.entity.OrderDetail;
import com.example.javarelay.orderstatus.pojo.OrderRouteInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OrderQueryServiceImpl implements OrderQueryService {

    private static final int MAX_LIMIT = 100;

    @Autowired
    OrderQueryMapper orderQueryMapper;

    @Autowired
    DriverGeoService driverGeoService;

    @Autowired
    RouteService routeService;

    @Override
    public OrderView passengerCurrent(Long passengerId) {
        return toView(orderQueryMapper.selectActiveByPassenger(passengerId));
    }

    @Override
    public OrderView passengerOrder(Long passengerId, Long orderId) {

        Order order = orderQueryMapper.selectOrder(orderId);

        // 只能查自己的订单
        if (order == null || !passengerId.equals(order.getPassengerId())) {
            return null;
        }
        return toView(order);
    }

    @Override
    public List<OrderView> passengerHistory(Long passengerId, int limit) {

        int size = limit <= 0 ? 20 : Math.min(limit, MAX_LIMIT);

        List<Order> orders = orderQueryMapper.selectHistoryByPassenger(passengerId, size);

        return toViews(orders);
    }

    @Override
    public OrderView driverCurrent(Long driverId) {
        return toView(orderQueryMapper.selectActiveByDriver(driverId));
    }

    @Override
    public List<OrderView> driverHistory(Long driverId, int limit) {

        if (driverId == null) {
            return List.of();
        }

        int size = limit <= 0 ? 20 : Math.min(limit, 100);

        return toViews(orderQueryMapper.selectHistoryByDriver(driverId, size));
    }

    @Override
    public PickupRouteView pickupRouteForDriver(Long driverId) {
        return pickup(orderQueryMapper.selectActiveByDriver(driverId));
    }

    @Override
    public PickupRouteView pickupRouteForPassenger(Long passengerId) {
        return pickup(orderQueryMapper.selectActiveByPassenger(passengerId));
    }

    @Override
    public DriverLocationView driverLocationForPassenger(Long passengerId) {

        Order order = orderQueryMapper.selectActiveByPassenger(passengerId);

        if (order == null || order.getDriverId() == null) {
            return null;
        }

        Point position = driverGeoService.getPosition(order.getDriverId());

        if (position == null) {
            return null;
        }

        DriverLocationView view = new DriverLocationView();
        view.setOrderId(order.getId());
        view.setDriverId(order.getDriverId());
        view.setLng(BigDecimal.valueOf(position.getX()));
        view.setLat(BigDecimal.valueOf(position.getY()));
        return view;
    }

    // 司机位置（GEO） -> 订单起点
    private PickupRouteView pickup(Order order) {

        if (order == null || order.getDriverId() == null) {
            return null;
        }
        if (order.getStatus() == null || order.getStatus() < 1) {
            return null;
        }

        Point position = driverGeoService.getPosition(order.getDriverId());

        if (position == null) {
            return null;
        }

        OrderDetail detail = orderQueryMapper.selectDetail(order.getId());
        OrderRouteInfo info = detail == null ? null : detail.deserializeRouteInfo();

        if (info == null || info.getStartLng() == null || info.getStartLat() == null) {
            return null;
        }

        BigDecimal driverLng = BigDecimal.valueOf(position.getX());
        BigDecimal driverLat = BigDecimal.valueOf(position.getY());

        Route route = routeService.resolveTransient(driverLng, driverLat,
                info.getStartLng(), info.getStartLat());

        if (route == null) {
            return null;
        }

        PickupRouteView view = new PickupRouteView();
        view.setOrderId(order.getId());
        view.setDriverId(order.getDriverId());
        view.setDriverLng(driverLng);
        view.setDriverLat(driverLat);
        view.setStartLng(info.getStartLng());
        view.setStartLat(info.getStartLat());
        view.setDistanceKm(route.getDistanceKm());
        view.setDurationMin(route.getDurationMin());
        view.setPolyline(route.getPolyline());
        return view;
    }

    // 单条查询：当前订单、订单详情用
    private OrderView toView(Order order) {

        if (order == null) {
            return null;
        }

        OrderDetail detail = orderQueryMapper.selectDetail(order.getId());

        Route route = detail == null || detail.getRouteId() == null
                ? null
                : orderQueryMapper.selectRoute(detail.getRouteId());

        return build(order, detail, route);
    }

    // 列表查询：固定 3 次查询，和条数无关
    private List<OrderView> toViews(List<Order> orders) {

        if (orders == null || orders.isEmpty()) {
            return List.of();
        }

        List<Long> orderIds = orders.stream().map(Order::getId).toList();

        Map<Long, OrderDetail> detailMap = orderQueryMapper.selectDetailByOrderIds(orderIds)
                .stream()
                .collect(Collectors.toMap(OrderDetail::getOrderId, d -> d, (a, b) -> a));

        List<Long> routeIds = detailMap.values().stream()
                .map(OrderDetail::getRouteId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Long, Route> routeMap = routeIds.isEmpty()
                ? Map.of()
                : orderQueryMapper.selectRouteByIds(routeIds).stream()
                        .collect(Collectors.toMap(Route::getId, r -> r, (a, b) -> a));

        return orders.stream()
                .map(o -> buildFromMap(o, detailMap, routeMap))
                .toList();
    }

    private OrderView buildFromMap(Order order, Map<Long, OrderDetail> detailMap, Map<Long, Route> routeMap) {

        OrderDetail detail = detailMap.get(order.getId());

        Route route = detail == null || detail.getRouteId() == null
                ? null
                : routeMap.get(detail.getRouteId());

        return build(order, detail, route);
    }

    // 单条和批量共用同一套赋值逻辑
    private OrderView build(Order order, OrderDetail detail, Route route) {

        if (order == null) {
            return null;
        }

        OrderView view = new OrderView();
        view.setOrderId(order.getId());
        view.setStatus(order.getStatus());
        view.setStatusDesc(statusDesc(order));
        view.setDriverId(order.getDriverId());
        view.setCreateTime(order.getCreateTime());
        view.setUpdateTime(order.getUpdateTime());
        view.setFrozenAt(order.getFrozenAt());

        if (detail == null) {
            return view;
        }

        OrderRouteInfo info = detail.deserializeRouteInfo();

        if (info != null) {
            view.setStartLng(info.getStartLng());
            view.setStartLat(info.getStartLat());
            view.setStartAddress(info.getStartAddress());
            view.setEndLng(info.getEndLng());
            view.setEndLat(info.getEndLat());
            view.setEndAddress(info.getEndAddress());
        }

        view.setRouteId(detail.getRouteId());
        view.setDistanceKm(detail.getDistanceKm());
        view.setDurationMin(detail.getDurationMin());
        view.setEstimatedPrice(detail.getEstimatedPrice());
        view.setActualPrice(detail.getActualPrice());

        if (route != null) {
            view.setPolyline(route.getPolyline());
        }

        return view;
    }

    // 取消后 status 保留取消前的值，要看 frozenAt 才能判出来
    private String statusDesc(Order order) {

        if (order.getFrozenAt() != null) {
            return "已取消";
        }
        if (order.getStatus() == null) {
            return "未知";
        }

        try {
            return OrderStatusEnum.of(order.getStatus()).getDesc();
        } catch (Exception e) {
            return String.valueOf(order.getStatus());
        }
    }
}