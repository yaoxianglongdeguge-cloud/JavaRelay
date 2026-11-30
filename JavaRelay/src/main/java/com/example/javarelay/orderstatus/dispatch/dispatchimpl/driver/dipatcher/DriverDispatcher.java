package com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.dipatcher;

import com.example.javarelay.infra.GeoUtil;
import com.example.javarelay.orderstatus.dispatch.dto.DispatchData;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.dipatcher.matcher.DriverMatcher;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.DriverMatchConstants;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverMatchJob;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.driver.pojo.DriverMatchResult;

import com.example.javarelay.orderstatus.dispatch.record.DispatchRecordEvent;
import com.example.javarelay.orderstatus.dispatch.mqtask.messagecells.DispatchMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
public class DriverDispatcher {

    @Autowired
    DriverMatchQueue driverMatchQueue;

    @Autowired
    DriverCandidateFinder driverCandidateFinder;

    @Autowired
    DriverMatcher driverMatcher;

    @Autowired
    ApplicationEventPublisher eventPublisher;

    // 拒单回避矩阵：乘客 -> (司机 -> 过期时间戳)。稀疏结构，进程内维护。
    // 只影响"这个乘客 × 这个司机"这一条边，不影响该司机接其他订单。
    private final Map<Long, Map<Long, Long>> avoid = new ConcurrentHashMap<>();

    @Scheduled(fixedDelay = DriverMatchConstants.INTERVAL_MS)
    public void run() {

        List<DriverMatchJob> batch = driverMatchQueue.drain(DriverMatchConstants.BATCH_SIZE);

        if (batch.isEmpty()) {
            return;
        }

        List<DriverMatchJob> alive = dropTimeout(batch);

        if (alive.isEmpty()) {
            return;
        }

        List<DriverCandidate> candidates = driverCandidateFinder.find(alive);

        if (candidates.isEmpty()) {
            requeueAll(alive);
            log.info("本批 {} 单没有候选司机，放回队列", alive.size());
            return;
        }

        double[][] weights = weights(alive, candidates);

        log.info("批次 {} 单 × {} 司机，权值矩阵 {}×{}", alive.size(), candidates.size(),
                weights.length, weights.length == 0 ? 0 : weights[0].length);

        // 权值算完后，把"拒过这单的司机"对应的边置零，再交给匹配
        purgeExpired();
        int zeroed = applyAvoid(alive, candidates, weights);

        if (zeroed > 0) {
            log.info("回避置零 {} 条边，{} 单已无可行候选", zeroed, noCandidateRows(weights));
        }

        List<DriverMatchResult> results = driverMatcher.match(alive, candidates, weights);

        if (results.isEmpty()) {
            requeueAll(alive);
            return;
        }

        Set<Long> matched = new HashSet<>();
        for (DriverMatchResult result : results) {
            matched.add(result.getJob().getOrderId());
            assign(result);
            publishAssigned(result);
        }

        List<DriverMatchJob> leftover = new ArrayList<>();
        for (DriverMatchJob job : alive) {
            if (!matched.contains(job.getOrderId())) {
                leftover.add(job);
                publishNoCandidate(job, alive, weights);
            }
        }
        requeueAll(leftover);

        log.info("批次匹配完成：成功 {} 单，放回队列 {} 单", matched.size(), leftover.size());
    }

    // 一批订单 × 一批司机 -> 权值矩阵 [订单下标][司机下标]；下标对应入参顺序
    // ==================== 拒单回避 ====================

    // 司机拒单后调用：这个乘客短期内不再派给这个司机
    public void markAvoid(Long passengerId, Long driverId) {
        markAvoid(passengerId, driverId, DriverMatchConstants.AVOID_TTL_MS);
    }

    // ttlMs 可注入，便于测试过期
    void markAvoid(Long passengerId, Long driverId, long ttlMs) {

        if (passengerId == null || driverId == null) {
            return;
        }

        long expireAt = System.currentTimeMillis() + ttlMs;

        avoid.computeIfAbsent(passengerId, k -> new ConcurrentHashMap<>()).put(driverId, expireAt);

        log.info("派单回避：乘客 {} 在 {} 秒内不再派给司机 {}",
                passengerId, ttlMs / 1000, driverId);
    }

    // 这条边是否还在回避期内
    boolean avoided(Long passengerId, Long driverId) {

        if (passengerId == null || driverId == null) {
            return false;
        }

        Map<Long, Long> row = avoid.get(passengerId);

        if (row == null) {
            return false;
        }

        Long expireAt = row.get(driverId);

        if (expireAt == null) {
            return false;
        }

        if (expireAt <= System.currentTimeMillis()) {
            row.remove(driverId);
            return false;
        }
        return true;
    }

    // 把回避边置零。权值必须是 0 而不是一个小的正数：
    // matcher 里 cost = maxW - weight，正数会让"派给他"比"不派"更优，回避就失效了。
    int applyAvoid(List<DriverMatchJob> orders, List<DriverCandidate> drivers, double[][] weights) {

        int zeroed = 0;

        for (int i = 0; i < orders.size(); i++) {
            for (int j = 0; j < drivers.size(); j++) {
                if (weights[i][j] > 0
                        && avoided(orders.get(i).getPassengerId(), drivers.get(j).getDriverId())) {
                    weights[i][j] = 0;
                    zeroed++;
                }
            }
        }
        return zeroed;
    }

    // 有几单在所有候选上权值都是 0（本轮派不出去）
    int noCandidateRows(double[][] weights) {

        int count = 0;

        for (double[] row : weights) {
            boolean any = false;
            for (double w : row) {
                if (w > 0) {
                    any = true;
                    break;
                }
            }
            if (!any) {
                count++;
            }
        }
        return count;
    }

    // 清理过期的回避记录
    void purgeExpired() {

        long now = System.currentTimeMillis();

        avoid.entrySet().removeIf(entry -> {
            entry.getValue().entrySet().removeIf(row -> row.getValue() <= now);
            return entry.getValue().isEmpty();
        });
    }

    // 仅供测试观察
    int avoidSize() {
        return avoid.size();
    }

    // ==================== 可行性排除（与指标无关） ====================

    // 包一层：先判能不能派，再让指标算分。
    // 排除必须在 score 外面，否则换个指标（idle/score）就绕过了距离约束。
    double weight(DriverMatchJob order, DriverCandidate driver, DriverCandidate probe, double distance) {

        if (excluded(order, driver, distance)) {
            return 0;
        }
        return order.getMetric().score(probe);
    }

    // 硬约束：任何指标都不能突破
    boolean excluded(DriverMatchJob order, DriverCandidate driver, double distance) {

        // 超出候选半径
        if (distance > DriverMatchConstants.CANDIDATE_RADIUS_METERS) {
            return true;
        }
        return false;
    }

    public double[][] weights(List<DriverMatchJob> orders, List<DriverCandidate> drivers) {

        double[][] weights = new double[orders.size()][drivers.size()];

        DriverCandidate probe = new DriverCandidate();

        for (int i = 0; i < orders.size(); i++) {
            DriverMatchJob order = orders.get(i);
            for (int j = 0; j < drivers.size(); j++) {
                DriverCandidate driver = drivers.get(j);

                probe.setDriverId(driver.getDriverId());
                probe.setLng(driver.getLng());
                probe.setLat(driver.getLat());
                probe.setIdleMillis(driver.getIdleMillis());
                probe.setScore(driver.getScore());
                double distance = GeoUtil.getDistance(
                        order.getStartLng(), order.getStartLat(), driver.getLng(), driver.getLat());
                probe.setDistance(distance);

                // 包一层：先过排除，再算分
                weights[i][j] = weight(order, driver, probe, distance);
            }
        }

        return weights;
    }


    // 在队列里等太久，判定为没匹配到：发消息，不再回队
    List<DriverMatchJob> dropTimeout(List<DriverMatchJob> batch) {

        long now = System.currentTimeMillis();
        List<DriverMatchJob> alive = new ArrayList<>(batch.size());

        for (DriverMatchJob job : batch) {
            if (now - job.getEnqueueAt() > DriverMatchConstants.MATCH_DEADLINE_MS) {
                timeout(job);
            } else {
                alive.add(job);
            }
        }

        return alive;
    }

    // 超时不自己取消订单：只把 DRIVER 环节报告为"完成但失败"，
    // 由派单引擎在 commit 里统一写库
    void timeout(DriverMatchJob job) {

        eventPublisher.publishEvent(DispatchRecordEvent.timeout(
                job.getOrderId(), metricName(job),
                (int) (System.currentTimeMillis() - job.getEnqueueAt())));

        DispatchData data = new DispatchData();
        data.setFailReason("附近无可用司机");

        eventPublisher.publishEvent(new DispatchMessage(
                job.getOrderId(), job.getPassengerId(), DispatchMessage.Step.DRIVER, true, data));

        log.info("订单 {} 超过 {}ms 没匹配到司机，报告派单失败", job.getOrderId(),
                DriverMatchConstants.MATCH_DEADLINE_MS);
    }

    // ==================== 埋点 ====================

    // 命中：记录派给了谁、为什么、（近似）等了多久
    void publishAssigned(DriverMatchResult result) {

        DriverMatchJob job = result.getJob();
        DriverCandidate driver = result.getDriver();

        int distance = (int) Math.round(GeoUtil.getDistance(
                job.getStartLng(), job.getStartLat(), driver.getLng(), driver.getLat()));

        eventPublisher.publishEvent(DispatchRecordEvent.assigned(
                job.getOrderId(), driver.getDriverId(), metricName(job),
                distance, java.math.BigDecimal.valueOf(result.getWeight()),
                (int) (System.currentTimeMillis() - job.getEnqueueAt())));
    }

    // 没派出去：分成"本轮没有可行候选"和"被别的订单抢走了"，只记前者
    void publishNoCandidate(DriverMatchJob job, List<DriverMatchJob> orders, double[][] weights) {

        if (weights == null) {
            return;
        }

        int row = orders.indexOf(job);

        if (row < 0 || row >= weights.length) {
            return;
        }

        for (double w : weights[row]) {
            if (w > 0) {
                // 有可行候选，只是没抢到，不记
                return;
            }
        }

        eventPublisher.publishEvent(DispatchRecordEvent.noCandidate(
                job.getOrderId(), metricName(job),
                (int) (System.currentTimeMillis() - job.getEnqueueAt())));
    }

    String metricName(DriverMatchJob job) {
        return job.getMetric() == null ? "default" : job.getMetric().type();
    }

    // 选中司机之后：交给派单环节落库
    void assign(DriverMatchResult result) {

        DispatchData data = new DispatchData();
        data.setDriverId(result.getDriver().getDriverId());

        DriverMatchJob job = result.getJob();

        eventPublisher.publishEvent(new DispatchMessage(job.getOrderId(), job.getPassengerId(),
                DispatchMessage.Step.DRIVER, true, data));

        log.info("订单 {} 选中司机 {} 权值 {}", job.getOrderId(), data.getDriverId(), result.getWeight());
    }

    private void requeueAll(List<DriverMatchJob> jobs) {
        for (DriverMatchJob job : jobs) {
            driverMatchQueue.requeue(job);
        }
    }
}