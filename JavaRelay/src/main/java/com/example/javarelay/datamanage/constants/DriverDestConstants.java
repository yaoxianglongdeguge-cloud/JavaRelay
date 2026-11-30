package com.example.javarelay.datamanage.constants;

// 顺路目的地的生命周期参数：谁来清、什么时候算到、多久过期
public final class DriverDestConstants {

    private DriverDestConstants() {
    }

    // 目的地设了多久自动失效，避免司机忘了清一直只接终点附近的单
    public static final long DEST_TTL_MS = 2 * 60 * 60 * 1000L;

    // 离目的地这么近就认为已经到了
    public static final double DEST_ARRIVED_METERS = 300;
}
