package com.example.javarelay.datamanage.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

// 司机目的地：顺路派单用
@Mapper
public interface DriverDestMapper {

    @Update("UPDATE drivers SET dest_lng = #{lng}, dest_lat = #{lat}, dest_time = NOW() WHERE id = #{driverId}")
    int setDestination(@Param("driverId") Long driverId,
                       @Param("lng") BigDecimal lng,
                       @Param("lat") BigDecimal lat);

    @Update("UPDATE drivers SET dest_lng = NULL, dest_lat = NULL, dest_time = NULL WHERE id = #{driverId}")
    int clearDestination(@Param("driverId") Long driverId);

    @Select("SELECT dest_lng FROM drivers WHERE id = #{driverId}")
    BigDecimal selectDestLng(@Param("driverId") Long driverId);
}
