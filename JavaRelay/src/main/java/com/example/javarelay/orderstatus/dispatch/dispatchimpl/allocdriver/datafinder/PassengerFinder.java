package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.datafinder;

import com.alibaba.fastjson2.JSON;
import com.example.javarelay.infra.GeoUtil;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchJob;
import com.example.javarelay.orderstatus.mapper.OrderDetailMapper;
import com.example.javarelay.orderstatus.pojo.OrderRouteInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// 一批订单统一查乘客侧指标，查完注入到 job 上
@Slf4j
@Component
public class PassengerFinder {

    @Autowired
    OrderDetailMapper orderDetailMapper;

    public void enrich(List<DriverMatchJob> jobs) {

        if (jobs == null || jobs.isEmpty()) {
            return;
        }

        List<Long> orderIds = jobs.stream()
                .map(DriverMatchJob::getOrderId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        if (orderIds.isEmpty()) {
            return;
        }

        List<PassengerCandidate> rows;

        try {
            rows = orderDetailMapper.selectPassengerCandidates(orderIds);
        } catch (Exception e) {
            // 查不到就按"司机无偏好"处理，不能因为指标缺失把整批订单卡住
            log.error("乘客侧指标查询失败，本批 {} 单按无偏好处理", orderIds.size(), e);
            return;
        }

        if (rows == null || rows.isEmpty()) {
            return;
        }

        Map<Long, PassengerCandidate> byOrder = new HashMap<>(rows.size());

        for (PassengerCandidate row : rows) {
            byOrder.put(row.getOrderId(), row);
        }

        for (DriverMatchJob job : jobs) {

            PassengerCandidate candidate = byOrder.get(job.getOrderId());

            if (candidate != null) {
                complete(job, candidate);
                job.setPassenger(candidate);
            }
        }
    }

    // 把快照里的一次性信息折算成指标，算完就不留着了
    void complete(DriverMatchJob job, PassengerCandidate candidate) {

        candidate.setTripKm(tripKm(job, candidate));
        candidate.setRouteSnapshot(null);
    }

    // 派单阶段路线还没算，distance_km 是空的，只能用起终点直线距离当行程长度
    private double tripKm(DriverMatchJob job, PassengerCandidate candidate) {

        OrderRouteInfo route = parse(candidate.getRouteSnapshot());

        if (route == null || route.getEndLng() == null || route.getEndLat() == null) {
            return 0;
        }

        return GeoUtil.getDistance(
                job.getStartLng(), job.getStartLat(),
                route.getEndLng().doubleValue(), route.getEndLat().doubleValue()) / 1000.0;
    }

    private OrderRouteInfo parse(String snapshot) {

        if (snapshot == null || snapshot.isBlank()) {
            return null;
        }

        try {
            return JSON.parseObject(snapshot, OrderRouteInfo.class);
        } catch (Exception e) {
            log.warn("路线快照解析失败", e);
            return null;
        }
    }
}
