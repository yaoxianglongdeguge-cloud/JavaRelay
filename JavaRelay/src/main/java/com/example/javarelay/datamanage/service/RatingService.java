package com.example.javarelay.datamanage.service;

import com.example.javarelay.datamanage.dto.RatingRequest;
import com.example.javarelay.datamanage.dto.RatingSummaryView;
import com.example.javarelay.datamanage.entity.OrderRating;
import com.example.javarelay.dto.Result;

public interface RatingService {

    // 乘客评司机
    Result rateDriver(Long passengerId, Long orderId, RatingRequest request);

    // 司机评乘客
    Result ratePassenger(Long driverId, Long orderId, RatingRequest request);

    // 回显自己在某单给出的评价，没评过返回 null
    OrderRating myRating(Long orderId, String raterType);

    // 汇总：司机收到的评价
    RatingSummaryView driverSummary(Long driverId);

    // 汇总：乘客收到的评价
    RatingSummaryView passengerSummary(Long passengerId);
}
