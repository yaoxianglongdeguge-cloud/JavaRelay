package com.example.javarelay.datamanage.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProfileView {

    private Long userId;

    // passenger / driver
    private String userType;

    private String userTypeName;

    private String nickname;

    // 中间四位打码
    private String phone;

    // 头像取昵称首字，颜色由 id 决定
    private String avatarText;

    private Integer avatarHue;

    private LocalDateTime createTime;

    private Integer totalOrders;

    private Integer finishedOrders;

    private Integer cancelledOrders;

    // 是否有进行中的订单
    private Boolean hasActiveOrder;

    // 司机才有
    private BigDecimal score;

    private Integer workStatus;

    private String workStatusName;

    // 司机选的乘客指标类型：default / trip / score
    private String preferType;

    // 可选的乘客指标，前端直接拿来渲染下拉
    private java.util.List<String> preferTypeOptions;
}