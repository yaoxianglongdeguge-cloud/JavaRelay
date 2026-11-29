package com.example.javarelay.datamanage.controller;

import com.example.javarelay.datamanage.dto.OrderView;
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

@RestController
public class OrderQueryController {

    @Autowired
    OrderQueryService orderQueryService;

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