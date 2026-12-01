package com.example.javarelay.unit;

import com.example.javarelay.datamanage.constants.RatingScore;
import com.example.javarelay.datamanage.constants.RatingTags;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 评分口径：差评率 + 贝叶斯平滑
class RatingScoreTest {

    @Test
    @DisplayName("没评价过按满分算，不能比有 0 差评的老司机还低")
    void noRatingIsFullScore() {
        assertEquals(5.0, RatingScore.smoothedScore(0, 0), 1e-9);
    }

    @Test
    @DisplayName("20 单 0 差评仍是满分")
    void noBadKeepsFull() {
        assertEquals(5.0, RatingScore.smoothedScore(0, 20), 1e-9);
    }

    @Test
    @DisplayName("20 单 5 差评 → 4.17，有区分度但仍是好评")
    void someBadDropsSlightly() {
        assertEquals(5.0 * (1 - 5.0 / 30), RatingScore.smoothedScore(5, 20), 1e-9);
    }

    @Test
    @DisplayName("20 单 12 差评 → 3.0，刚好是 ScoreMetric 的不可用边界")
    void badRateFourtyPercentReachesThreshold() {
        double score = RatingScore.smoothedScore(12, 20);

        assertEquals(3.0, score, 1e-9);
        // ScoreMetric 的规则：低于 3.0 返回 0（不可派）
        assertTrue(score <= 3.0 + 1e-9);
    }

    @Test
    @DisplayName("10 单全差评 → 2.5，接不到单")
    void allBadIsUnavailable() {
        assertEquals(2.5, RatingScore.smoothedScore(10, 10), 1e-9);
    }

    @Test
    @DisplayName("平滑：1 单差评不会直接判死")
    void singleBadIsSmoothed() {
        double score = RatingScore.smoothedScore(1, 1);

        // 1/(10+1) 的坏评率 → 4.55，还是好评
        assertEquals(5.0 * (1 - 1.0 / 11), score, 1e-9);
        assertTrue(score > 3.0);
    }

    @Test
    @DisplayName("参数异常不越界")
    void clampUnsafeInput() {
        assertEquals(5.0, RatingScore.smoothedScore(0, 0), 1e-9);
        // bad > total 时按 total 算，不会算出负数
        assertTrue(RatingScore.smoothedScore(100, 5) >= 0);
    }

    @Test
    @DisplayName("两个方向的维度词表互不重叠，且都有展示名")
    void dimensionTables() {

        assertEquals(4, RatingTags.FOR_DRIVER.size());
        assertEquals(4, RatingTags.FOR_PASSENGER.size());

        for (String d : RatingTags.FOR_DRIVER) {
            assertTrue(!RatingTags.FOR_PASSENGER.contains(d), "两个方向不该共用维度名: " + d);
            assertTrue(!RatingTags.label(d).equals(d), "缺少展示名: " + d);
        }
        for (String d : RatingTags.FOR_PASSENGER) {
            assertTrue(!RatingTags.label(d).equals(d), "缺少展示名: " + d);
        }
    }
}
