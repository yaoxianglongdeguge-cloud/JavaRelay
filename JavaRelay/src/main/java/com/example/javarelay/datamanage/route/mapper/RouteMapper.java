package com.example.javarelay.datamanage.route.mapper;

import com.example.javarelay.datamanage.route.entity.Route;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;

@Mapper
public interface RouteMapper {

    @Select("SELECT * FROM route WHERE start_lng = #{sLng} AND start_lat = #{sLat} " +
            "AND end_lng = #{eLng} AND end_lat = #{eLat}")
    Route selectByCoords(@Param("sLng") BigDecimal sLng, @Param("sLat") BigDecimal sLat,
                         @Param("eLng") BigDecimal eLng, @Param("eLat") BigDecimal eLat);

    @Insert("INSERT INTO route (start_lng, start_lat, end_lng, end_lat, distance_km, duration_min, polyline, source) " +
            "VALUES (#{startLng}, #{startLat}, #{endLng}, #{endLat}, #{distanceKm}, #{durationMin}, #{polyline}, #{source})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Route route);
}