package com.example.javarelay.strategysimpl.strategysimpl.SelectPathImpl;

import com.example.javarelay.dto.Result;
import com.example.javarelay.orderstatus.pojo.RouteInfo;
import com.example.javarelay.route.entity.Route;
import com.example.javarelay.route.service.RouteService;
import com.example.javarelay.strategysapi.SelectPathStrategy;
import com.example.javarelay.strategysimpl.infocollect.InfoCollector;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SelectPathImpl implements SelectPathStrategy {

    String type = "default";

    @Autowired
    RouteService routeService;

    @Override
    public String getType() {
        return type;
    }

    @Override
    public Result findPathStrategy(InfoCollector infoCollector) {

        Route route = routeService.resolve(
                infoCollector.getStartLng(), infoCollector.getStartLat(),
                infoCollector.getEndLng(), infoCollector.getEndLat());

        // 没有这条路线就如实告诉用户，不用直线距离兜底
        if (route == null) {
            return Result.fail("没有这条路线");
        }

        RouteInfo routeInfo = new RouteInfo();
        routeInfo.setRouteId(route.getId());
        routeInfo.setStartAndEnd(
                infoCollector.getStartLng(), infoCollector.getStartLat(),
                infoCollector.getEndLng(), infoCollector.getEndLat());
        routeInfo.setStartAddress(infoCollector.getStartAddress());
        routeInfo.setEndAddress(infoCollector.getEndAddress());
        routeInfo.setDistanceKm(route.getDistanceKm());
        routeInfo.setDurationMinutes(route.getDurationMin());
        routeInfo.setPolyline(route.getPolyline());

        return Result.success(routeInfo);
    }
}