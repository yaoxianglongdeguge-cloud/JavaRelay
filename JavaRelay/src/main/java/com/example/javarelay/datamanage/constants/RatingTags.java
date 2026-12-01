package com.example.javarelay.datamanage.constants;

import java.util.List;

// 评价维度：双向各 4 个，维度分存 order_rating 的独立列，聚合出均值后落到汇总列
// 只做展示统计，不参与派单权重（权重只认差评率平滑后的综合分）
public final class RatingTags {

    private RatingTags() {
    }

    public static final String RATER_PASSENGER = "PASSENGER";
    public static final String RATER_DRIVER = "DRIVER";

    // 乘客评司机
    public static final List<String> FOR_DRIVER = List.of("clean", "smooth", "polite", "route");

    // 司机评乘客
    public static final List<String> FOR_PASSENGER = List.of("punctual", "comm", "pickup", "stable");

    public static List<String> of(String raterType) {
        return RATER_DRIVER.equals(raterType) ? FOR_PASSENGER : FOR_DRIVER;
    }

    // 展示名，前端不用自己维护映射
    public static String label(String dimension) {
        return switch (dimension) {
            case "clean" -> "车内整洁";
            case "smooth" -> "驾驶平稳";
            case "polite" -> "服务态度";
            case "route" -> "路线合理";
            case "punctual" -> "准时到达";
            case "comm" -> "好沟通";
            case "pickup" -> "上车点好找";
            case "stable" -> "行程无变故";
            default -> dimension;
        };
    }

    public static final int MIN_STARS = 1;
    public static final int MAX_STARS = 5;
}
