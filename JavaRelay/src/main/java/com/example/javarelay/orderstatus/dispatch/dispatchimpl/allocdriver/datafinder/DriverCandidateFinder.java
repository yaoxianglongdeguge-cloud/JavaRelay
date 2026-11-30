package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.datafinder;

import com.example.javarelay.infra.GeoUtil;
import com.example.javarelay.datamanage.dto.DriverIdle;
import com.example.javarelay.data.mapper.DriverMapper;
import com.example.javarelay.datamanage.constants.DriverDestConstants;
import com.example.javarelay.datamanage.service.DriverGeoService;
import com.example.javarelay.infra.redis.rediscommon.RedisPefix;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.DriverMatchConstants;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchJob;
import com.example.javarelay.datamanage.dto.NearbyDriver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class DriverCandidateFinder {

    @Autowired
    DriverGeoService driverGeoService;

    @Autowired
    DriverMapper driverMapper;

    @Autowired
    StringRedisTemplate redisTemplate;

    // 一批订单 -> 一批候选司机：附近 + 空闲 + 位置新鲜
    public List<DriverCandidate> find(List<DriverMatchJob> orders) {

        if (orders == null || orders.isEmpty()) {
            return List.of();
        }

        Set<Long> nearbyIds = new LinkedHashSet<>();

        for (DriverMatchJob order : orders) {
            nearbyIds.addAll(nearby(order));
        }

        if (nearbyIds.isEmpty()) {
            return List.of();
        }

        List<Long> ids = new ArrayList<>(nearbyIds);
        List<DriverIdle> idle = driverMapper.selectIdleByIds(ids);

        if (idle.isEmpty()) {
            return List.of();
        }

        //位置是否新鲜
        Set<Long> fresh = freshIds(idle.stream().map(DriverIdle::getDriverId).toList());

        return assemble(idle, fresh, positions(ids), System.currentTimeMillis());
    }

    List<DriverCandidate> assemble(List<DriverIdle> idle, Set<Long> fresh,
                                   Map<Long, Point> positions, long now) {

        List<DriverCandidate> candidates = new ArrayList<>(idle.size());

        for (DriverIdle driver : idle) {
            if (!fresh.contains(driver.getDriverId())) {
                continue;
            }
            Point point = positions.get(driver.getDriverId());
            if (point == null) {
                continue;
            }

            DriverCandidate candidate = new DriverCandidate();
            candidate.setDriverId(driver.getDriverId());
            candidate.setLng(point.getX());
            candidate.setLat(point.getY());
            candidate.setIdleMillis(idleMillis(driver.getUpdateTime(), now));
            candidate.setScore(driver.getScore() == null ? 0 : driver.getScore());
            candidate.setType(driver.getType() == null ? "default" : driver.getType());
            fillDestination(candidate, driver, now);
            candidates.add(candidate);
        }

        return candidates;
    }

    // 目的地：过期或者已经到地方了，都当成没设，顺路规则就不生效了
    private void fillDestination(DriverCandidate candidate, DriverIdle driver, long now) {

        if (driver.getDestLng() == null || driver.getDestLat() == null) {
            return;
        }

        if (driver.getDestTime() == null) {
            return;
        }

        long setAt = driver.getDestTime().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

        if (now - setAt > DriverDestConstants.DEST_TTL_MS) {
            return;
        }

        double destLng = driver.getDestLng().doubleValue();
        double destLat = driver.getDestLat().doubleValue();

        // 到了就先当没设（真正的清库由 DriverDestTask 做，避免绑在派单批次上）
        if (GeoUtil.getDistance(candidate.getLng(), candidate.getLat(), destLng, destLat)
                <= DriverDestConstants.DEST_ARRIVED_METERS) {
            return;
        }

        candidate.setHasDest(true);
        candidate.setDestLng(destLng);
        candidate.setDestLat(destLat);
    }

    //一个订单起始位置到一批司机距离
    private List<Long> nearby(DriverMatchJob order) {

        List<NearbyDriver> list;

        try {
            list = driverGeoService.nearby(
                    BigDecimal.valueOf(order.getStartLng()),
                    BigDecimal.valueOf(order.getStartLat()),
                    DriverMatchConstants.CANDIDATE_RADIUS_METERS,
                    DriverMatchConstants.CANDIDATE_LIMIT);
        } catch (Exception e) {
            log.error("附近司机查询失败 orderId={}", order.getOrderId(), e);
            return List.of();
        }

        List<Long> ids = new ArrayList<>(list.size());

        for (NearbyDriver driver : list) {
            if (driver.getDriverId() != null) {
                ids.add(driver.getDriverId());
            }
        }
        return ids;
    }

    // 位置心跳过期的不算候选
    private Set<Long> freshIds(List<Long> ids) {

        List<String> keys = ids.stream()
                .map(id -> RedisPefix.DRIVER_LOC_ALIVE_PREFIX + id)
                .toList();

        List<String> values = redisTemplate.opsForValue().multiGet(keys);

        if (values == null) {
            return Set.of();
        }

        Set<Long> fresh = new LinkedHashSet<>();
        for (int i = 0; i < ids.size(); i++) {
            if (values.get(i) != null) {
                fresh.add(ids.get(i));
            }
        }
        return fresh;
    }

    //司机位置
    private Map<Long, Point> positions(List<Long> ids) {

        String[] members = ids.stream().map(String::valueOf).toArray(String[]::new);

        List<Point> points = redisTemplate.opsForGeo().position(RedisPefix.DRIVER_GEO, members);

        if (points == null) {
            return Map.of();
        }

        Map<Long, Point> map = new HashMap<>(points.size());
        for (int i = 0; i < ids.size() && i < points.size(); i++) {
            if (points.get(i) != null) {
                map.put(ids.get(i), points.get(i));
            }
        }
        return map;
    }

    private long idleMillis(LocalDateTime updateTime, long now) {

        if (updateTime == null) {
            return 0L;
        }
        return Math.max(0L, now - updateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
    }
}