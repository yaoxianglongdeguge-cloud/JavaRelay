package com.example.javarelay.unit;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.DriverMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl.DistanceMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl.IdleMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgedriver.impl.ScoreMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverCandidate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DriverMetricTest {

    private static DriverCandidate candidate(double distance, long idleMillis) {

        DriverCandidate c = new DriverCandidate();
        c.setDriverId(1L);
        c.setDistance(distance);
        c.setIdleMillis(idleMillis);
        return c;
    }

    @Test
    @DisplayName("距离：5000 米封顶，越近越高")
    void distanceMetric() {

        DistanceMetric m = new DistanceMetric();

        assertEquals(1.0, m.score(candidate(0, 0)), 1e-9);
        assertEquals(0.5, m.score(candidate(2500, 0)), 1e-9);
        assertEquals(0.0, m.score(candidate(5000, 0)), 1e-9);
        // 超出半径直接不可用
        assertEquals(0.0, m.score(candidate(6000, 0)), 1e-9);
        assertEquals("default", m.type());
    }

    @Test
    @DisplayName("空闲：10 分钟封顶")
    void idleMetric() {

        IdleMetric m = new IdleMetric();

        assertEquals(0.0, m.score(candidate(0, 0)), 1e-9);
        assertEquals(0.5, m.score(candidate(0, 300_000)), 1e-9);
        assertEquals(1.0, m.score(candidate(0, 600_000)), 1e-9);
        // 超长空闲不再加分，避免老司机占优
        assertEquals(1.0, m.score(candidate(0, 5_000_000)), 1e-9);
        assertEquals("idle", m.type());
    }

    @Test
    @DisplayName("评分：低于 3 分不可用，5 分满分")
    void scoreMetric() {

        ScoreMetric m = new ScoreMetric();
        DriverCandidate c = new DriverCandidate();

        c.setScore(2.0);
        assertEquals(0.0, m.score(c), 1e-9);
        c.setScore(3.0);
        assertEquals(0.0, m.score(c), 1e-9);
        c.setScore(4.0);
        assertEquals(0.5, m.score(c), 1e-9);
        c.setScore(5.0);
        assertEquals(1.0, m.score(c), 1e-9);
        c.setScore(6.0);
        assertEquals(1.0, m.score(c), 1e-9);
        assertEquals("score", m.type());
    }

    @Test
    @DisplayName("越近得分越高")
    void nearerScoresHigher() {

        DriverMetric m = new DistanceMetric();

        assertTrue(m.score(candidate(100, 0)) > m.score(candidate(800, 0)));
    }
}
