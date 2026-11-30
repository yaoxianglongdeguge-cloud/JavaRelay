package com.example.javarelay.orderstatus.dispatch.service.impl;

import com.example.javarelay.data.entity.ServiceArea;
import com.example.javarelay.datamanage.service.ServeAreaService;
import com.example.javarelay.dto.Result;
import com.example.javarelay.infra.GeoUtil;
import com.example.javarelay.infra.redis.RedisUtil;
import com.example.javarelay.orderstatus.constants.statusenum.OrderOperatorEnum;
import com.example.javarelay.orderstatus.constants.statusenum.OrderStatusEnum;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.mqtask.messagecells.DriverMatchMessage;
import com.example.javarelay.orderstatus.dispatch.dto.DispatchData;
import com.example.javarelay.orderstatus.dispatch.mqtask.messagecells.DispatchMessage;
import com.example.javarelay.orderstatus.dispatch.service.DispatchService;
import com.example.javarelay.orderstatus.entity.Order;
import com.example.javarelay.orderstatus.entity.OrderDetail;
import com.example.javarelay.orderstatus.exception.StatusChangeException;
import com.example.javarelay.orderstatus.mapper.OrderDetailMapper;
import com.example.javarelay.orderstatus.mapper.OrderMapper;
import com.example.javarelay.orderstatus.pojo.OrderRouteInfo;
import com.example.javarelay.orderstatus.service.OrderService;
import com.example.javarelay.datamanage.route.entity.Route;
import com.example.javarelay.datamanage.route.service.RouteService;
import com.example.javarelay.userinform.constants.InformTypeEnum;
import com.example.javarelay.userinform.service.InformService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DispatchServiceImpl implements DispatchService {

    @Autowired
    OrderMapper orderMapper;

    @Autowired
    OrderDetailMapper orderDetailMapper;

    @Autowired
    OrderService orderService;

    @Autowired
    ServeAreaService serveAreaService;

    @Autowired
    RouteService routeService;

    @Autowired
    InformService informService;

    @Autowired
    RedisUtil redisUtil;

    @Autowired
    ApplicationEventPublisher eventPublisher;

    @Override
    public DispatchData prepare(DispatchMessage.Step step, Long orderId, Long passengerId) {
        return switch (step) {
            case PASSENGER -> preparePassenger(orderId, passengerId);
            case DRIVER -> prepareDriver(orderId, passengerId);
            case PATH -> preparePath(orderId, passengerId);
        };
    }

    @Override
    public Result commit(DispatchMessage.Step step, Long orderId, Long passengerId, DispatchData data) {
        return switch (step) {
            case PASSENGER -> commitPassenger(orderId, passengerId, data);
            case DRIVER -> commitDriver(orderId, passengerId, data);
            case PATH -> commitPath(orderId, passengerId, data);
        };
    }

    private DispatchData preparePassenger(Long orderId, Long passengerId) {

        DispatchData data = new DispatchData();

        Order order;
        try {
            order = orderMapper.passengerSelectUnFinshed(passengerId);
        } catch (Exception e) {
            data.setFailReason("系统问题");
            return data;
        }

        if (order == null || order.getStatus() == null
                || order.getStatus() != OrderStatusEnum.WAITING_DISPATCH.getCode()) {
            data.setFailReason("不存在需要派的订单");
            return data;
        }

        String reason = checkServiceArea(orderDetailMapper.selectByOrderId(orderId));

        if (reason != null) {
            data.setFailReason(reason);
        }

        return data;
    }

    // 起点必须在服务区内
    private String checkServiceArea(OrderDetail orderDetail) {

        OrderRouteInfo route = orderDetail == null ? null : orderDetail.deserializeRouteInfo();

        if (route == null || route.getStartLng() == null || route.getStartLat() == null) {
            return "路线快照缺失";
        }

        Result areaResult = serveAreaService.getServeArea(route.getStartAddress());

        if (areaResult == null || areaResult.getCode() != 200 || areaResult.getData() == null) {
            return "不在服务范围内";
        }

        ServiceArea area = (ServiceArea) areaResult.getData();

        double distance = GeoUtil.getDistance(
                route.getStartLng().doubleValue(), route.getStartLat().doubleValue(),
                area.getCenterLng().doubleValue(), area.getCenterLat().doubleValue());

        if (distance > area.getRadius()) {
            return "不在服务范围内";
        }

        return null;
    }

    private DispatchData prepareDriver(Long orderId, Long passengerId) {

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            return null;
        }
        if (order.getStatus() == null
                || order.getStatus() != OrderStatusEnum.WAITING_DISPATCH.getCode()) {
            return null;
        }

        eventPublisher.publishEvent(new DriverMatchMessage(orderId, passengerId));

        return null;
    }

    private DispatchData preparePath(Long orderId, Long passengerId) {

        DispatchData data = new DispatchData();

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            return null;
        }
        if (order.getStatus() == null
                || order.getStatus() != OrderStatusEnum.DISPATCHED.getCode()) {
            return null;
        }
        if (order.getDriverId() == null) {
            return null;
        }

        OrderDetail orderDetail = orderDetailMapper.selectByOrderId(orderId);

        if (orderDetail == null) {
            data.setFailReason("订单详情不存在");
            return data;
        }
        if (orderDetail.getEstimatedPrice() != null) {
            return null;
        }

        OrderRouteInfo base = orderDetail.deserializeRouteInfo();

        if (base == null) {
            data.setFailReason("路线快照缺失");
            return data;
        }

        Route route = routeService.resolve(base.getStartLng(), base.getStartLat(),
                base.getEndLng(), base.getEndLat());

        if (route == null) {
            data.setFailReason("没有这条路线");
            return data;
        }

        OrderRouteInfo orderRouteInfo = new OrderRouteInfo();
        orderRouteInfo.setRouteId(route.getId());
        orderRouteInfo.setStartAndEnd(base.getStartLng(), base.getStartLat(), base.getEndLng(), base.getEndLat());
        orderRouteInfo.setStartAddress(base.getStartAddress());
        orderRouteInfo.setEndAddress(base.getEndAddress());
        orderRouteInfo.setDistanceKm(route.getDistanceKm());
        orderRouteInfo.setDurationMinutes(route.getDurationMin());
        orderRouteInfo.setPolyline(route.getPolyline());

        data.setRoute(orderRouteInfo);

        return data;
    }

    private Result commitPassenger(Long orderId, Long passengerId, DispatchData data) {

        if (data == null || data.getFailReason() == null) {
            return Result.success("乘客校验通过");
        }

        boolean canceled = orderService.cancelOrder(orderId, passengerId,
                OrderStatusEnum.WAITING_DISPATCH.getCode(), null,
                OrderOperatorEnum.SYSTEM.getCode(), data.getFailReason());

        if (canceled) {
            informService.informPassenger(orderId, null, passengerId,
                    InformTypeEnum.STATUS_CONFIRM.getCode(), "订单已取消：" + data.getFailReason());
        }

        return Result.fail(data.getFailReason());
    }

    private Result commitDriver(Long orderId, Long passengerId, DispatchData data) {

        if (data == null) {
            return Result.fail("没有派单数据");
        }

        // 派单引擎统一负责写库：包括"没匹配到司机"这种失败
        if (data.getFailReason() != null) {
            boolean canceled = orderService.cancelOrder(orderId, passengerId,
                    OrderStatusEnum.WAITING_DISPATCH.getCode(), null,
                    OrderOperatorEnum.SYSTEM.getCode(), data.getFailReason());
            if (canceled) {
                informService.informPassenger(orderId, null, passengerId,
                        InformTypeEnum.STATUS_CONFIRM.getCode(), "订单已取消：" + data.getFailReason());
            }
            return Result.fail(data.getFailReason());
        }

        Long driverId = data.getDriverId();

        if (driverId == null) {
            return Result.fail("司机为空");
        }

        if (!redisUtil.tryLockDriver(driverId)) {
            // 暂时性失败：司机被别的单占着或刚好被巡查覆盖，值得重试
            data.setRetryable(true);
            return Result.fail("司机已被占用");
        }

        try {
            if (!orderService.dispatchOrder(orderId, passengerId, driverId)) {
                throw new StatusChangeException("ORDER_CHANGE_FAIL");
            }
        } catch (StatusChangeException e) {
            redisUtil.tryunLockDriver(driverId);
            // DRIVER_BUSY 是数据库里司机刚好被占，属于暂时性失败
            // ORDER_CHANGE_FAIL 是订单状态已经变了，重试没有意义
            if ("DRIVER_BUSY".equals(e.getMessage())) {
                data.setRetryable(true);
            }
            return Result.fail("派单状态变更失败: " + e.getMessage());
        } catch (Exception e) {
            redisUtil.tryunLockDriver(driverId);
            log.error("派单落库失败 orderId={} driverId={}", orderId, driverId, e);
            return Result.fail("系统出问题");
        }

        return Result.success("派单成功");
    }

    private Result commitPath(Long orderId, Long passengerId, DispatchData data) {

        if (data == null || data.getFailReason() != null) {
            return Result.fail(data == null ? "没有路线数据" : data.getFailReason());
        }

        Order order = orderMapper.selectById(orderId);

        if (order == null || order.getDriverId() == null) {
            return Result.fail("订单没有司机");
        }

        OrderRouteInfo route = data.getRoute();

        if (!orderService.saveRouteAndPrice(orderId, order.getDriverId(), route.getRouteId(),
                route.getDistanceKm(), route.getDurationMinutes())) {
            return Result.success("路线已由其他链路写入，跳过");
        }

        informService.informDriver(orderId, passengerId, order.getDriverId(),
                InformTypeEnum.STATUS_CONFIRM.getCode(), "已派单");

        return Result.success("路线与预估完成");
    }
}