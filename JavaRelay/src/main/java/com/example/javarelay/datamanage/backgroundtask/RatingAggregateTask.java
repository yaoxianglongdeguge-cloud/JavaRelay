package com.example.javarelay.datamanage.backgroundtask;

import com.example.javarelay.datamanage.constants.RatingScore;
import com.example.javarelay.datamanage.dto.RatingAggRow;
import com.example.javarelay.datamanage.mapper.RatingMapper;
import com.example.javarelay.infra.redis.RedisUtil;
import com.example.javarelay.infra.redis.rediscommon.RedisPefix;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;


@Slf4j
@Component
public class RatingAggregateTask {

    @Autowired
    RatingMapper ratingMapper;

    @Autowired
    RedisUtil redisUtil;

    // 启动后 1 分钟跑一次，避免部署完要等一整天才有数据
    @Scheduled(initialDelay = 60_000, fixedDelay = 24 * 60 * 60 * 1000L)
    public void sweep() {

        String token = UUID.randomUUID().toString();

        if (!redisUtil.tryLock(RedisPefix.RATING_AGG_LOCK_KEY, token,
                RedisPefix.RATING_AGG_LEADER_TTL)) {
            log.debug("rating-aggregate 由其他实例执行中，跳过");
            return;
        }

        try {

            LocalDateTime runAt = LocalDateTime.now().withNano(0);

            int drivers = aggregateDrivers(runAt);
            int passengers = aggregatePassengers(runAt);

            log.info("评价汇总完成：司机 {} 人，乘客 {} 人，窗口 {} 天",
                    drivers, passengers, RatingScore.WINDOW_DAYS);
        } finally {
            redisUtil.tryunLock(RedisPefix.RATING_AGG_LOCK_KEY, token);
        }
    }

    private int aggregateDrivers(LocalDateTime runAt) {

        List<RatingAggRow> rows = ratingMapper.aggregateForDriver(RatingScore.WINDOW_DAYS);
        int done = 0;

        for (RatingAggRow row : rows) {
            double score = RatingScore.smoothedScore(row.getBad(), row.getTotal());
            ratingMapper.saveDriverAggregate(row.getTargetId(), score, row.getTotal(), row.getBad(),
                    row.getAvg1(), row.getAvg2(), row.getAvg3(), row.getAvg4(), runAt);
            done++;
        }

        // 窗口内没有评价的，清回默认值
        int reset = ratingMapper.resetStaleDriverAggregate(runAt);

        if (reset > 0) {
            log.info("司机评价过期清理 {} 人", reset);
        }
        return done;
    }

    private int aggregatePassengers(LocalDateTime runAt) {

        List<RatingAggRow> rows = ratingMapper.aggregateForPassenger(RatingScore.WINDOW_DAYS);
        int done = 0;

        for (RatingAggRow row : rows) {
            double score = RatingScore.smoothedScore(row.getBad(), row.getTotal());
            ratingMapper.savePassengerAggregate(row.getTargetId(), score, row.getTotal(), row.getBad(),
                    row.getAvg1(), row.getAvg2(), row.getAvg3(), row.getAvg4(), runAt);
            done++;
        }

        int reset = ratingMapper.resetStalePassengerAggregate(runAt);

        if (reset > 0) {
            log.info("乘客评价过期清理 {} 人", reset);
        }
        return done;
    }
}
