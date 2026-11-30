package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.datafinder;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.DriverMatchJob;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassengerFinderTest {

    private static final PassengerFinder finder = new PassengerFinder();

    private static DriverMatchJob job(double startLng, double startLat) {

        DriverMatchJob job = new DriverMatchJob();
        job.setOrderId(1L);
        job.setPassengerId(2L);
        job.setStartLng(startLng);
        job.setStartLat(startLat);
        return job;
    }

    private static PassengerCandidate candidate(String snapshot, double score) {

        PassengerCandidate c = new PassengerCandidate();
        c.setOrderId(1L);
        c.setPassengerId(2L);
        c.setRouteSnapshot(snapshot);
        c.setScore(score);
        return c;
    }

    @Test
    @DisplayName("行程长度用起终点直线距离算，算完把快照清掉")
    void tripKmFromStraightLine() {

        // 起点 (122.15, 37.50)，终点往东 0.01 度，约 0.9 公里
        PassengerCandidate c = candidate(
                "{\"startLng\":122.15,\"startLat\":37.50,\"endLng\":122.16,\"endLat\":37.50}", 5.0);

        finder.complete(job(122.15, 37.50), c);

        assertTrue(c.getTripKm() > 0.5 && c.getTripKm() < 1.5, "直线距离算出来 " + c.getTripKm());
        assertNull(c.getRouteSnapshot(), "快照只用来算一次，不留着");
        assertEquals(5.0, c.getScore(), 1e-9);
    }

    @Test
    @DisplayName("快照缺失时行程长度按 0 算，不影响其他指标")
    void missingSnapshot() {

        PassengerCandidate c = candidate(null, 4.0);

        finder.complete(job(122.15, 37.50), c);

        assertEquals(0.0, c.getTripKm(), 1e-9);
        assertEquals(4.0, c.getScore(), 1e-9);
    }

    @Test
    @DisplayName("快照是坏 JSON 不抛异常")
    void brokenSnapshot() {

        PassengerCandidate c = candidate("{not json", 5.0);

        finder.complete(job(122.15, 37.50), c);

        assertEquals(0.0, c.getTripKm(), 1e-9);
    }
}