package com.example.javarelay.datamanage.controller;

import com.example.javarelay.datamanage.constants.RatingTags;
import com.example.javarelay.datamanage.dto.RatingRequest;
import com.example.javarelay.datamanage.dto.RatingSummaryView;
import com.example.javarelay.datamanage.entity.OrderRating;
import com.example.javarelay.datamanage.service.RatingService;
import com.example.javarelay.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 双向评价：乘客评司机、司机评乘客
@RestController
public class RatingController {

    @Autowired
    RatingService ratingService;

    // 乘客评司机
    @PostMapping("/passenger/order/{orderId}/rate")
    public Result rateDriver(@RequestAttribute("userId") Long passengerId,
                             @PathVariable("orderId") Long orderId,
                             @RequestBody RatingRequest request) {
        return ratingService.rateDriver(passengerId, orderId, request);
    }

    // 司机评乘客
    @PostMapping("/driver/order/{orderId}/rate")
    public Result ratePassenger(@RequestAttribute("userId") Long driverId,
                                @PathVariable("orderId") Long orderId,
                                @RequestBody RatingRequest request) {
        return ratingService.ratePassenger(driverId, orderId, request);
    }

    // 回显：这单我评过没有
    @GetMapping("/passenger/order/{orderId}/rating")
    public Result myRatingAsPassenger(@RequestAttribute("userId") Long passengerId,
                                      @PathVariable("orderId") Long orderId) {
        return view(orderId, RatingTags.RATER_PASSENGER);
    }

    @GetMapping("/driver/order/{orderId}/rating")
    public Result myRatingAsDriver(@RequestAttribute("userId") Long driverId,
                                   @PathVariable("orderId") Long orderId) {
        return view(orderId, RatingTags.RATER_DRIVER);
    }

    // 可评价的维度（前端渲染星星用）
    @GetMapping("/passenger/rating/dimensions")
    public Result driverDimensions() {
        return Result.success("查询成功", dimensions(RatingTags.FOR_DRIVER));
    }

    @GetMapping("/driver/rating/dimensions")
    public Result passengerDimensions() {
        return Result.success("查询成功", dimensions(RatingTags.FOR_PASSENGER));
    }

    // 我收到的评价汇总
    @GetMapping("/driver/rating/summary")
    public Result driverSummary(@RequestAttribute("userId") Long driverId) {

        RatingSummaryView view = ratingService.driverSummary(driverId);

        if (view == null) {
            return Result.fail("账号不存在");
        }
        return Result.success("查询成功", view);
    }

    @GetMapping("/passenger/rating/summary")
    public Result passengerSummary(@RequestAttribute("userId") Long passengerId) {

        RatingSummaryView view = ratingService.passengerSummary(passengerId);

        if (view == null) {
            return Result.fail("账号不存在");
        }
        return Result.success("查询成功", view);
    }

    private Result view(Long orderId, String raterType) {

        OrderRating rating = ratingService.myRating(orderId, raterType);

        if (rating == null) {
            return Result.success("还没评价", null);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rated", true);
        body.put("comment", rating.getComment());
        body.put("createTime", rating.getCreateTime());

        Map<String, Integer> scores = new HashMap<>();
        List<String> dimensions = RatingTags.of(raterType);

        if (RatingTags.RATER_PASSENGER.equals(raterType)) {
            scores.put(dimensions.get(0), rating.getPClean());
            scores.put(dimensions.get(1), rating.getPSmooth());
            scores.put(dimensions.get(2), rating.getPPolite());
            scores.put(dimensions.get(3), rating.getPRoute());
        } else {
            scores.put(dimensions.get(0), rating.getDPunctual());
            scores.put(dimensions.get(1), rating.getDComm());
            scores.put(dimensions.get(2), rating.getDPickup());
            scores.put(dimensions.get(3), rating.getDStable());
        }
        body.put("scores", scores);

        return Result.success("查询成功", body);
    }

    private List<Map<String, String>> dimensions(List<String> names) {

        return names.stream().map(name -> {
            Map<String, String> item = new LinkedHashMap<>();
            item.put("dimension", name);
            item.put("label", RatingTags.label(name));
            return item;
        }).toList();
    }
}
