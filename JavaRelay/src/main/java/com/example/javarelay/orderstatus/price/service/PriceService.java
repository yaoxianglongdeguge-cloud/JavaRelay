package com.example.javarelay.orderstatus.price.service;

import com.example.javarelay.orderstatus.entity.OrderDetail;
import com.example.javarelay.orderstatus.mapper.OrderDetailMapper;
import com.example.javarelay.orderstatus.mqtask.messagecells.ComputeMoneyMessage;
import com.example.javarelay.orderstatus.price.PriceConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Slf4j
@Service
public class PriceService {

    @Autowired
    OrderDetailMapper orderDetailMapper;

    @Autowired
    ApplicationEventPublisher eventPublisher;

    // 预计算：从库里读距离和时长再算，不依赖 InfoCollector
    public BigDecimal preCompute(Long orderId) {

        OrderDetail detail = orderDetailMapper.selectByOrderId(orderId);

        if (detail == null) {
            return null;
        }

        return compute(detail.getDistanceKm(), detail.getDurationMin());
    }

    // 实际金额 = 预计算金额
    public BigDecimal settle(Long orderId) {

        OrderDetail detail = orderDetailMapper.selectByOrderId(orderId);

        if (detail == null) {
            return null;
        }

        return detail.getEstimatedPrice();
    }

    public void requestSettle(Long orderId) {
        eventPublisher.publishEvent(new ComputeMoneyMessage(orderId));
    }

    BigDecimal compute(BigDecimal distanceKm, Integer durationMinutes) {

        BigDecimal km = distanceKm == null ? BigDecimal.ZERO : distanceKm;
        int minutes = durationMinutes == null ? 0 : durationMinutes;

        BigDecimal extraKm = km.subtract(PriceConstants.FREE_KM).max(BigDecimal.ZERO);

        BigDecimal price = PriceConstants.BASE_PRICE
                .add(extraKm.multiply(PriceConstants.PER_KM))
                .add(BigDecimal.valueOf(minutes).multiply(PriceConstants.PER_MINUTE));

        return price.setScale(2, RoundingMode.HALF_UP);
    }
}