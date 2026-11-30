package com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver;

public final class DriverMatchConstants {

    private DriverMatchConstants() {
    }

    public static final int CAPACITY = 5000;

    public static final int BATCH_SIZE = 20;

    public static final long INTERVAL_MS = 500L;

    // 在队列里超过这个时间还没匹配上，判定为没匹配到
    public static final long MATCH_DEADLINE_MS = 60_000L;

    // 候选司机查询半径（米）
    public static final double CANDIDATE_RADIUS_METERS = 5000;

    // 单个订单最多取多少个附近司机
    public static final int CANDIDATE_LIMIT = 200;

    // 司机拒单后，该乘客在这段时间内不再派给他
    public static final long AVOID_TTL_MS = 5 * 60 * 1000L;

    // 派单落库遇到暂时性失败（司机被占用等）时最多重试几次
    // 每轮重试间隔约等于引擎的 500ms 批处理周期
    public static final int MAX_RETRY = 6;

    // 顺路派单：司机有目的地时，多绕超过这个距离就不派给他
    public static final double ONWAY_MAX_DETOUR_METERS = 2000;
}