package com.example.javarelay.datamanage.constants;

// 评价口径：差评率 + 贝叶斯平滑
//
// 为什么不用平均分：真实场景 95% 以上是 5 星，直接取均值所有人都是 4.9+，没有区分度。
// 为什么先验坏评数是 0：如果给 0.05 的先验，没被评过的新司机是 4.75，
// 比"被评过 20 单全是 5 星"的老司机（5.0）还低，等于惩罚"获得评价"这件事。
public final class RatingScore {

    private RatingScore() {
    }

    // 先验样本量：分母加 10，意味着前 10 条评价的影响力被削弱
    private static final int PRIOR_N = 10;

    // 分数上限，与 driver_detail.score / passengers.score 的量纲一致
    private static final double MAX_SCORE = 5.0;

    // 差评判定：四个维度的打分求和 <= 12，等价于"四维平均 <= 3"
    // 用整数求和比较而不是算平均，避免浮点误差；SQL 里直接引用这个常量，口径只有一处
    public static final int BAD_SUM_LIMIT = 12;

    // 统计窗口：最近 30 天
    public static final int WINDOW_DAYS = 30;

    /**
     * @param bad   窗口内差评条数（stars <= 3）
     * @param total 窗口内评价总条数
     * @return 0~5 的评分，没评价过返回 5.0（与默认值一致，不吃亏）
     */
    public static double smoothedScore(int bad, int total) {

        if (total <= 0) {
            return MAX_SCORE;
        }

        int safeBad = Math.max(0, Math.min(bad, total));

        double smoothedBadRate = (double) safeBad / (PRIOR_N + total);

        double score = MAX_SCORE * (1 - smoothedBadRate);

        // 差评极多时理论上不会为负，这里仍是保险
        return Math.max(0D, Math.min(MAX_SCORE, score));
    }
}
