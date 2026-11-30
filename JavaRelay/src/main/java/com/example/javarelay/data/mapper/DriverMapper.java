package com.example.javarelay.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.javarelay.data.entity.Driver;
import com.example.javarelay.datamanage.dto.DriverIdle;
import com.example.javarelay.orderstatus.dispatch.dto.DriverRedis;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface DriverMapper extends BaseMapper<Driver> {

    @Update("UPDATE drivers SET status = 1, order_id = #{orderId}, update_time = NOW() " +
            "WHERE id = #{driverId} AND status = 0 AND order_id IS NULL")
    int occupy(@Param("driverId") Long driverId, @Param("orderId") Long orderId);

    @Update("UPDATE drivers SET status = 0, order_id = NULL, update_time = NOW() " +
            "WHERE order_id = #{orderId}")
    int releaseByOrder(@Param("orderId") Long orderId);

    @Select("select id ,status from drivers where id >= #{nextScan} limit #{num}")
    public List<DriverRedis> getDriverRedis(@Param("nextScan") int nextScan,@Param("num") int num);

    @Select("<script>" +
            "SELECT d.id AS driverId, d.update_time AS updateTime, dd.score AS score, d.`type` AS `type`, " +
            "d.dest_lng AS destLng, d.dest_lat AS destLat, d.dest_time AS destTime " +
            "FROM drivers d LEFT JOIN driver_detail dd ON dd.driver_id = d.id " +
            "WHERE d.status = 0 AND d.id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            "</script>")
    List<DriverIdle> selectIdleByIds(@Param("ids") List<Long> ids);
}