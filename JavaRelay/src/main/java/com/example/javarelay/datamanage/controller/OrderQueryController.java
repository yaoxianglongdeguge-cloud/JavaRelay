package com.example.javarelay.datamanage.controller;

import com.example.javarelay.datamanage.dto.DriverLocationView;
import com.example.javarelay.datamanage.dto.OrderView;
import com.example.javarelay.datamanage.dto.PlaceView;
import com.example.javarelay.datamanage.dto.ReverseView;
import com.example.javarelay.datamanage.dto.ServiceAreaView;
import com.example.javarelay.datamanage.service.ServeAreaService;
import com.example.javarelay.data.entity.ServiceArea;
import com.example.javarelay.datamanage.service.PlaceService;
import com.example.javarelay.datamanage.dto.PickupRouteView;
import com.example.javarelay.datamanage.service.OrderQueryService;
import com.example.javarelay.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 订单读接口。放在 datamanage（负责收集和展示数据），
 * 但路径沿用 /passenger、/driver 前缀，这样能复用现有鉴权与角色拦截器。
 */
@RestController
public class OrderQueryController {

    @Autowired
    OrderQueryService orderQueryService;

    @Autowired
    PlaceService placeService;

    @Autowired
    ServeAreaService serveAreaService;

    @GetMapping("/passenger/order/current")
    public Result current(@RequestAttribute("userId") Long passengerId) {

        OrderView view = orderQueryService.passengerCurrent(passengerId);

        if (view == null) {
            return Result.success("没有进行中的订单", null);
        }
        return Result.success("查询成功", view);
    }

    @GetMapping("/passenger/order/history")
    public Result history(@RequestAttribute("userId") Long passengerId,
                          @RequestParam(defaultValue = "20") int limit) {

        List<OrderView> list = orderQueryService.passengerHistory(passengerId, limit);

        return Result.success("查询成功", list);
    }

    @GetMapping("/passenger/order/{orderId}")
    public Result detail(@RequestAttribute("userId") Long passengerId,
                         @PathVariable("orderId") Long orderId) {

        OrderView view = orderQueryService.passengerOrder(passengerId, orderId);

        if (view == null) {
            return Result.fail("订单不存在");
        }
        return Result.success("查询成功", view);
    }

    @GetMapping("/passenger/order/driver-location")
    public Result driverLocation(@RequestAttribute("userId") Long passengerId) {

        DriverLocationView view = orderQueryService.driverLocationForPassenger(passengerId);

        if (view == null) {
            return Result.success("司机还没上报位置", null);
        }
        return Result.success("查询成功", view);
    }

    // 地点搜索。放在 /passenger 前缀下，是为了复用现有的登录鉴权与乘客角色拦截器
    @GetMapping("/passenger/place/search")
    public Result searchPlace(@RequestParam("keywords") String keywords,
                              @RequestParam(defaultValue = "威海") String city,
                              @RequestParam(defaultValue = "10") int limit) {

        java.util.List<PlaceView> list = placeService.search(keywords, city, limit);

        if (list.isEmpty()) {
            return Result.fail("没有找到匹配的地点");
        }
        return Result.success("查询成功", list);
    }

    // 坐标反查城市（「我的位置」用）
    @GetMapping("/passenger/place/reverse")
    public Result reversePlace(@RequestParam("lng") String lng,
                               @RequestParam("lat") String lat) {

        ReverseView view = placeService.reverse(lng, lat);

        if (view == null) {
            return Result.fail("解析不出城市");
        }
        return Result.success("查询成功", view);
    }

    // 城市服务范围（中心点 + 半径），前端用来画圈和提前提示
    @GetMapping("/passenger/place/service-area")
    public Result serviceArea(@RequestParam("city") String city) {

        Result areaResult = serveAreaService.getServeArea(city);

        if (areaResult == null || areaResult.getCode() != 200
                || !(areaResult.getData() instanceof ServiceArea)) {
            return Result.success("该城市暂未开通", null);
        }

        ServiceArea area = (ServiceArea) areaResult.getData();

        ServiceAreaView view = new ServiceAreaView();
        view.setCity(area.getCityName());
        view.setCenterLng(area.getCenterLng());
        view.setCenterLat(area.getCenterLat());
        view.setRadius(area.getRadius());
        return Result.success("查询成功", view);
    }

    @GetMapping("/driver/order/history")
    public Result driverHistory(@RequestAttribute("userId") Long driverId,
                                @RequestParam(defaultValue = "20") int limit) {

        java.util.List<com.example.javarelay.datamanage.dto.OrderView> list =
                orderQueryService.driverHistory(driverId, limit);

        if (list.isEmpty()) {
            return Result.success("暂无历史订单", list);
        }
        return Result.success("查询成功", list);
    }

    @GetMapping("/driver/order/pickup-route")
    public Result driverPickupRoute(@RequestAttribute("userId") Long driverId) {

        PickupRouteView view = orderQueryService.pickupRouteForDriver(driverId);

        if (view == null) {
            return Result.success("暂时没有接驾路线", null);
        }
        return Result.success("查询成功", view);
    }

    @GetMapping("/passenger/order/pickup-route")
    public Result passengerPickupRoute(@RequestAttribute("userId") Long passengerId) {

        PickupRouteView view = orderQueryService.pickupRouteForPassenger(passengerId);

        if (view == null) {
            return Result.success("暂时没有接驾路线", null);
        }
        return Result.success("查询成功", view);
    }

    @GetMapping("/driver/order/current")
    public Result driverCurrent(@RequestAttribute("userId") Long driverId) {

        OrderView view = orderQueryService.driverCurrent(driverId);

        if (view == null) {
            return Result.success("没有进行中的订单", null);
        }
        return Result.success("查询成功", view);
    }
}