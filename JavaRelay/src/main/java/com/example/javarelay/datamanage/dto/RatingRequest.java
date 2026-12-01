package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.util.Map;

// 一次评价：4 个维度各 1-5 星
@Data
public class RatingRequest {

    // dimension -> stars，例如 {"clean":5,"smooth":4,"polite":5,"route":3}
    private Map<String, Integer> scores;

    private String comment;
}
