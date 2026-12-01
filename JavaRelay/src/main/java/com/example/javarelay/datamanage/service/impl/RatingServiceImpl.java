package com.example.javarelay.datamanage.service.impl;

import com.example.javarelay.data.entity.DriverDetail;
import com.example.javarelay.data.entity.Passenger;
import com.example.javarelay.datamanage.constants.RatingScore;
import com.example.javarelay.datamanage.constants.RatingTags;
import com.example.javarelay.datamanage.dto.RatingRequest;
import com.example.javarelay.datamanage.dto.RatingSummaryView;
import com.example.javarelay.datamanage.entity.OrderRating;
import com.example.javarelay.datamanage.mapper.OrderQueryMapper;
import com.example.javarelay.datamanage.mapper.RatingMapper;
import com.example.javarelay.datamanage.service.RatingService;
import com.example.javarelay.dto.Result;
import com.example.javarelay.orderstatus.constants.statusenum.OrderStatusEnum;
import com.example.javarelay.orderstatus.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// 评价：写原始表，不在这里算聚合（聚合成 24 小时一次的定时任务，见 RatingAggregateTask）
@Slf4j
@Service
public class RatingServiceImpl implements RatingService {

    private static final int COMMENT_MAX = 200;

    @Autowired
    RatingMapper ratingMapper;

    @Autowired
    OrderQueryMapper orderQueryMapper;

    @Override
    public Result rateDriver(Long passengerId, Long orderId, RatingRequest request) {
        return rate(passengerId, orderId, request, RatingTags.RATER_PASSENGER);
    }

    @Override
    public Result ratePassenger(Long driverId, Long orderId, RatingRequest request) {
        return rate(driverId, orderId, request, RatingTags.RATER_DRIVER);
    }

    private Result rate(Long raterId, Long orderId, RatingRequest request, String raterType) {

        if (raterId == null || orderId == null) {
            return Result.fail("参数不全");
        }

        Order order = orderQueryMapper.selectOrder(orderId);

        if (order == null) {
            return Result.fail("订单不存在");
        }
        if (order.getStatus() == null
                || order.getStatus() != OrderStatusEnum.FINISHED.getCode()) {
            return Result.fail("订单未完成，不能评价");
        }

        // 校验评价人身份，并确定被评价人
        Long targetId;
        Long rater;
        Long target;

        if (RatingTags.RATER_PASSENGER.equals(raterType)) {
            rater = order.getPassengerId();
            target = order.getDriverId();
            if (!raterId.equals(rater)) {
                return Result.fail("不是你的订单");
            }
            if (target == null) {
                return Result.fail("订单没有司机");
            }
        } else {
            rater = order.getDriverId();
            target = order.getPassengerId();
            if (!raterId.equals(rater)) {
                return Result.fail("不是你的订单");
            }
        }

        // 维度打分校验：必须恰好覆盖该方向的全部维度，且每项 1-5
        Map<String, Integer> scores = request == null ? null : request.getScores();

        if (scores == null) {
            return Result.fail("请填写评价");
        }

        List<String> dimensions = RatingTags.of(raterType);

        for (String dimension : dimensions) {
            Integer stars = scores.get(dimension);

            if (stars == null) {
                return Result.fail("请给「" + RatingTags.label(dimension) + "」打分");
            }
            if (stars < RatingTags.MIN_STARS || stars > RatingTags.MAX_STARS) {
                return Result.fail("分数只能是 1~5");
            }
        }

        OrderRating rating = new OrderRating();
        rating.setOrderId(orderId);
        rating.setRaterType(raterType);
        rating.setRaterId(raterId);
        rating.setTargetId(target);
        rating.setComment(cleanComment(request.getComment()));

        if (RatingTags.RATER_PASSENGER.equals(raterType)) {
            rating.setPClean(scores.get("clean"));
            rating.setPSmooth(scores.get("smooth"));
            rating.setPPolite(scores.get("polite"));
            rating.setPRoute(scores.get("route"));
        } else {
            rating.setDPunctual(scores.get("punctual"));
            rating.setDComm(scores.get("comm"));
            rating.setDPickup(scores.get("pickup"));
            rating.setDStable(scores.get("stable"));
        }

        try {
            ratingMapper.insert(rating);
        } catch (DuplicateKeyException e) {
            // uk_order_rater 兜底：并发重复提交也只会写一行
            return Result.fail("这单已经评价过了");
        }

        log.info("评价已记录 orderId={} raterType={} rater={} target={}",
                orderId, raterType, raterId, target);

        // 汇总由定时任务统一算，这里只提示
        return Result.success("评价已提交", null);
    }

    @Override
    public OrderRating myRating(Long orderId, String raterType) {

        if (orderId == null) {
            return null;
        }
        return ratingMapper.selectByOrder(orderId, raterType);
    }

    @Override
    public RatingSummaryView driverSummary(Long driverId) {

        DriverDetail detail = ratingMapper.selectDriverDetail(driverId);

        if (detail == null) {
            return null;
        }

        return build(detail.getScore(), detail.getRatingCount(), detail.getRatingBad(),
                detail.getRatingTime(), RatingTags.FOR_DRIVER,
                detail.getAvgClean(), detail.getAvgSmooth(),
                detail.getAvgPolite(), detail.getAvgRoute());
    }

    @Override
    public RatingSummaryView passengerSummary(Long passengerId) {

        Passenger passenger = ratingMapper.selectPassenger(passengerId);

        if (passenger == null) {
            return null;
        }

        return build(passenger.getScore() == null ? null : passenger.getScore().doubleValue(),
                passenger.getRatingCount(), passenger.getRatingBad(),
                passenger.getRatingTime(), RatingTags.FOR_PASSENGER,
                passenger.getAvgPunctual(), passenger.getAvgComm(),
                passenger.getAvgPickup(), passenger.getAvgStable());
    }

    private RatingSummaryView build(Double overall, Integer count, Integer bad,
                                    java.time.LocalDateTime updatedAt,
                                    List<String> labels,
                                    BigDecimal a1, BigDecimal a2, BigDecimal a3, BigDecimal a4) {

        RatingSummaryView view = new RatingSummaryView();
        int total = count == null ? 0 : count;
        int badCount = bad == null ? 0 : bad;

        view.setOverall(overall);
        view.setRatingCount(total);
        view.setBadRate(total == 0 ? 0D : (double) badCount / total);
        view.setUpdatedAt(updatedAt);

        List<RatingSummaryView.Dimension> dimensions = new ArrayList<>(4);

        dimensions.add(new RatingSummaryView.Dimension(labels.get(0), toDouble(a1)));
        dimensions.add(new RatingSummaryView.Dimension(labels.get(1), toDouble(a2)));
        dimensions.add(new RatingSummaryView.Dimension(labels.get(2), toDouble(a3)));
        dimensions.add(new RatingSummaryView.Dimension(labels.get(3), toDouble(a4)));

        view.setDimensions(dimensions);
        return view;
    }

    private Double toDouble(BigDecimal value) {

        if (value == null) {
            return null;
        }
        return value.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private String cleanComment(String comment) {

        if (comment == null) {
            return null;
        }

        String text = comment.trim();

        if (text.isEmpty()) {
            return null;
        }
        return text.length() > COMMENT_MAX ? text.substring(0, COMMENT_MAX) : text;
    }
}
