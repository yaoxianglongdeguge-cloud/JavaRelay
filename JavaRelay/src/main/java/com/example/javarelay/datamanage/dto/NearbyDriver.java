package com.example.javarelay.datamanage.dto;

import lombok.Data;

// 附近司机的一项结果：只告诉调用方"谁在附近、多远"，
// 具体坐标由引擎从 Redis GEO 批量取，避免重复传输
@Data
public class NearbyDriver {

    private Long driverId;

    private double distanceMeters;
}
