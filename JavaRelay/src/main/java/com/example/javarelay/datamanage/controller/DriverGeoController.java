package com.example.javarelay.datamanage.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.example.javarelay.datamanage.dto.DriverLocationRequest;
import com.example.javarelay.datamanage.service.DriverGeoService;
import com.example.javarelay.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 司机位置上报入口。司机端建议 3 秒一次。
 */
@RestController
public class DriverGeoController {

    @Autowired
    DriverGeoService driverGeoService;

    @SentinelResource(value = "driver:location", blockHandler = "locationBlocked")
    // 主动下线：清掉 GEO 成员和心跳，否则司机会永久留在候选池里
    @PostMapping("/driver/offline")
    public Result offline(@RequestAttribute("userId") Long driverId) {
        return driverGeoService.remove(driverId);
    }

    @PostMapping("/driver/location")
    public Result report(@RequestAttribute("userId") Long driverId,
                         @RequestBody DriverLocationRequest dto) {

        if (dto == null) {
            return Result.fail("位置信息不全");
        }

        return driverGeoService.report(driverId, dto.getLng(), dto.getLat());
    }

    // 顺路派单：司机说"我要去这里"，引擎只派不绕路的单
    @PostMapping("/driver/destination")
    public Result destination(@RequestAttribute("userId") Long driverId,
                              @RequestBody DriverLocationRequest dto) {

        if (dto == null) {
            return Result.fail("目的地信息不全");
        }

        return driverGeoService.setDestination(driverId, dto.getLng(), dto.getLat());
    }

    // 收车或接单后清掉目的地，恢复成普通候选
    @PostMapping("/driver/destination/clear")
    public Result clearDestination(@RequestAttribute("userId") Long driverId) {
        return driverGeoService.clearDestination(driverId);
    }

    public Result locationBlocked(Long driverId, DriverLocationRequest dto, BlockException e) {
        return Result.tooManyRequests("上报太频繁，请稍后再试");
    }
}