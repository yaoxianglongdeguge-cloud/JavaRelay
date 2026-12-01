package com.example.javarelay.datamanage.mapper;

import com.example.javarelay.datamanage.constants.RatingScore;
import com.example.javarelay.datamanage.dto.RatingAggRow;
import com.example.javarelay.datamanage.entity.OrderRating;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

// 评价读写。写是单行插入，读分两类：
//   1) 单条回显（判断是否已评）
//   2) 定时聚合（30 天窗口，按被评价人分组）
@Mapper
public interface RatingMapper {

    @Insert("INSERT INTO order_rating (order_id, rater_type, rater_id, target_id, " +
            "p_clean, p_smooth, p_polite, p_route, d_punctual, d_comm, d_pickup, d_stable, comment) " +
            "VALUES (#{orderId}, #{raterType}, #{raterId}, #{targetId}, " +
            "#{pClean}, #{pSmooth}, #{pPolite}, #{pRoute}, " +
            "#{dPunctual}, #{dComm}, #{dPickup}, #{dStable}, #{comment})")
    int insert(OrderRating rating);

    @Select("SELECT * FROM order_rating WHERE order_id = #{orderId} AND rater_type = #{raterType}")
    OrderRating selectByOrder(@Param("orderId") Long orderId, @Param("raterType") String raterType);

    // ==================== 聚合：乘客评司机 ====================

    // 差评判定：四维打分求和 <= BAD_SUM_LIMIT（等价于平均 <= 3），阈值只有一处定义
    @Select("SELECT target_id AS targetId, COUNT(*) AS total, " +
            "SUM(CASE WHEN (p_clean + p_smooth + p_polite + p_route) <= " +
            RatingScore.BAD_SUM_LIMIT + " THEN 1 ELSE 0 END) AS bad, " +
            "AVG(p_clean) AS avg1, AVG(p_smooth) AS avg2, AVG(p_polite) AS avg3, AVG(p_route) AS avg4 " +
            "FROM order_rating " +
            "WHERE rater_type = 'PASSENGER' AND create_time > DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "GROUP BY target_id")
    List<RatingAggRow> aggregateForDriver(@Param("days") int days);

    // ==================== 聚合：司机评乘客 ====================

    @Select("SELECT target_id AS targetId, COUNT(*) AS total, " +
            "SUM(CASE WHEN (d_punctual + d_comm + d_pickup + d_stable) <= " +
            RatingScore.BAD_SUM_LIMIT + " THEN 1 ELSE 0 END) AS bad, " +
            "AVG(d_punctual) AS avg1, AVG(d_comm) AS avg2, AVG(d_pickup) AS avg3, AVG(d_stable) AS avg4 " +
            "FROM order_rating " +
            "WHERE rater_type = 'DRIVER' AND create_time > DATE_SUB(NOW(), INTERVAL #{days} DAY) " +
            "GROUP BY target_id")
    List<RatingAggRow> aggregateForPassenger(@Param("days") int days);

    // ==================== 汇总落库 ====================

    @Update("UPDATE driver_detail SET score = #{score}, rating_count = #{count}, rating_bad = #{bad}, " +
            "avg_clean = #{a1}, avg_smooth = #{a2}, avg_polite = #{a3}, avg_route = #{a4}, " +
            "rating_time = #{runAt} WHERE driver_id = #{targetId}")
    int saveDriverAggregate(@Param("targetId") Long targetId,
                            @Param("score") double score,
                            @Param("count") int count, @Param("bad") int bad,
                            @Param("a1") Double a1, @Param("a2") Double a2,
                            @Param("a3") Double a3, @Param("a4") Double a4,
                            @Param("runAt") LocalDateTime runAt);

    @Update("UPDATE passengers SET score = #{score}, rating_count = #{count}, rating_bad = #{bad}, " +
            "avg_punctual = #{a1}, avg_comm = #{a2}, avg_pickup = #{a3}, avg_stable = #{a4}, " +
            "rating_time = #{runAt} WHERE passenger_id = #{targetId}")
    int savePassengerAggregate(@Param("targetId") Long targetId,
                               @Param("score") double score,
                               @Param("count") int count, @Param("bad") int bad,
                               @Param("a1") Double a1, @Param("a2") Double a2,
                               @Param("a3") Double a3, @Param("a4") Double a4,
                               @Param("runAt") LocalDateTime runAt);

    // 窗口内一条评价都没有的，把汇总清回默认值，避免几十天前的评价永久影响权重
    @Update("UPDATE driver_detail SET score = 5.0, rating_count = 0, rating_bad = 0, " +
            "avg_clean = NULL, avg_smooth = NULL, avg_polite = NULL, avg_route = NULL, rating_time = #{runAt} " +
            "WHERE rating_count > 0 AND (rating_time IS NULL OR rating_time < #{runAt})")
    int resetStaleDriverAggregate(@Param("runAt") LocalDateTime runAt);

    @Update("UPDATE passengers SET score = 5.00, rating_count = 0, rating_bad = 0, " +
            "avg_punctual = NULL, avg_comm = NULL, avg_pickup = NULL, avg_stable = NULL, rating_time = #{runAt} " +
            "WHERE rating_count > 0 AND (rating_time IS NULL OR rating_time < #{runAt})")
    int resetStalePassengerAggregate(@Param("runAt") LocalDateTime runAt);

    // ==================== 汇总查询（展示） ====================

    @Select("SELECT * FROM driver_detail WHERE driver_id = #{driverId}")
    com.example.javarelay.data.entity.DriverDetail selectDriverDetail(@Param("driverId") Long driverId);

    @Select("SELECT * FROM passengers WHERE passenger_id = #{passengerId}")
    com.example.javarelay.data.entity.Passenger selectPassenger(@Param("passengerId") Long passengerId);
}
