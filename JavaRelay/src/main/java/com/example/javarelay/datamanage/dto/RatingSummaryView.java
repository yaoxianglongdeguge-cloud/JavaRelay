package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

// 评价汇总：综合分用于派单权重，维度均值用于展示
@Data
public class RatingSummaryView {

    // 综合分（差评率平滑后），0~5，派单权重就看这个
    private Double overall;

    // 最近 30 天被评价次数
    private Integer ratingCount;

    // 差评率，仅展示
    private Double badRate;

    // 各维度均值
    private List<Dimension> dimensions;

    private LocalDateTime updatedAt;

    @Data
    public static class Dimension {

        private String dimension;

        private String label;

        private Double avg;

        public Dimension(String dimension, Double avg) {
            this.dimension = dimension;
            this.label = com.example.javarelay.datamanage.constants.RatingTags.label(dimension);
            this.avg = avg;
        }
    }
}
