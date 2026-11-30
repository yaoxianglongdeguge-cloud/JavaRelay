package com.example.javarelay.datamanage.mapper;

import com.example.javarelay.data.entity.Driver;
import com.example.javarelay.data.entity.DriverDetail;
import com.example.javarelay.data.entity.Passenger;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProfileMapper {

    @Select("SELECT * FROM passengers WHERE passenger_id = #{passengerId}")
    Passenger selectPassenger(@Param("passengerId") Long passengerId);

    @Select("SELECT * FROM driver_detail WHERE driver_id = #{driverId}")
    DriverDetail selectDriverDetail(@Param("driverId") Long driverId);

    @Select("SELECT * FROM drivers WHERE id = #{driverId}")
    Driver selectDriver(@Param("driverId") Long driverId);

    @Select("SELECT COUNT(*) FROM orders WHERE passenger_id = #{passengerId}")
    int countPassengerOrders(@Param("passengerId") Long passengerId);

    @Select("SELECT COUNT(*) FROM orders WHERE passenger_id = #{passengerId} AND status = 7")
    int countPassengerFinished(@Param("passengerId") Long passengerId);

    @Select("SELECT COUNT(*) FROM orders WHERE passenger_id = #{passengerId} AND frozen_at IS NOT NULL")
    int countPassengerCancelled(@Param("passengerId") Long passengerId);

    @Select("SELECT COUNT(*) FROM orders WHERE driver_id = #{driverId} AND status = 7")
    int countDriverFinished(@Param("driverId") Long driverId);

    @Update("UPDATE passengers SET nickname = #{nickname} WHERE passenger_id = #{passengerId}")
    int updatePassengerNickname(@Param("passengerId") Long passengerId, @Param("nickname") String nickname);

    @Update("UPDATE driver_detail SET nickname = #{nickname} WHERE driver_id = #{driverId}")
    int updateDriverNickname(@Param("driverId") Long driverId, @Param("nickname") String nickname);

    // 司机偏好哪种乘客指标
    @Update("UPDATE drivers SET `type` = #{type} WHERE id = #{driverId}")
    int updateDriverType(@Param("driverId") Long driverId, @Param("type") String type);
}