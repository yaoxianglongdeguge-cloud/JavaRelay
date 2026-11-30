package com.example.javarelay.unit;

import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.PassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl.DefaultPassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl.ScorePassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.impl.TripPassengerMetric;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.pojo.PassengerCandidate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PassengerMetricTest {

    private static PassengerCandidate candidate(double tripKm, double score) {

        PassengerCandidate c = new PassengerCandidate();
        c.setOrderId(1L);
        c.setPassengerId(2L);
        c.setTripKm(tripKm);
        c.setScore(score);
        return c;
    }

    @Test
    @DisplayName("默认：恒 1，不影响乘客侧排序")
    void defaultMetric() {

        PassengerMetric m = new DefaultPassengerMetric();

        assertEquals(1.0, m.score(candidate(0, 1.0)), 1e-9);
        assertEquals(1.0, m.score(candidate(50, 5.0)), 1e-9);
        assertEquals("default", m.type());
    }

    @Test
    @DisplayName("长途：20 公里封顶")
    void tripMetric() {

        TripPassengerMetric m = new TripPassengerMetric();

        assertEquals(0.0, m.score(candidate(0, 5.0)), 1e-9);
        assertEquals(0.5, m.score(candidate(10, 5.0)), 1e-9);
        assertEquals(1.0, m.score(candidate(20, 5.0)), 1e-9);
        // 超长不再加分
        assertEquals(1.0, m.score(candidate(50, 5.0)), 1e-9);
        assertEquals("trip", m.type());
    }

    @Test
    @DisplayName("好乘客：低于 3 分不可用")
    void scoreMetric() {

        ScorePassengerMetric m = new ScorePassengerMetric();

        assertEquals(0.0, m.score(candidate(5, 2.9)), 1e-9);
        assertEquals(0.0, m.score(candidate(5, 3.0)), 1e-9);
        assertEquals(0.5, m.score(candidate(5, 4.0)), 1e-9);
        assertEquals(1.0, m.score(candidate(5, 5.0)), 1e-9);
        assertEquals("score", m.type());
    }

    @Test
    @DisplayName("乘积不可补偿：司机侧 0 分直接把边打成 0")
    void productIsNotCompensatory() {

        ScorePassengerMetric m = new ScorePassengerMetric();

        double passengerSide = 1.0;   // 乘客侧满分
        double driverSide = m.score(candidate(5, 2.0));   // 司机很不满意

        assertEquals(0.0, passengerSide * driverSide, 1e-9);
        // 换成加和就会被补掉，所以这里必须用乘积
        assertTrue(0.7 * passengerSide + 0.3 * driverSide > 0);
    }
}
