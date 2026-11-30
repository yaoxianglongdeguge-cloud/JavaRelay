package com.example.javarelay.orderstatus.dispatch.record;

import com.example.javarelay.orderstatus.dispatch.record.entity.DispatchRecord;
import com.example.javarelay.orderstatus.dispatch.record.mapper.DispatchRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
public class DispatchRecordService {

    @Autowired
    DispatchRecordMapper dispatchRecordMapper;

    // 异步落库：不能占用派单线程（派单每 500ms 一轮）
    @Async
    @EventListener
    public void record(DispatchRecordEvent event) {

        if (event == null || event.getOrderId() == null) {
            return;
        }

        try {
            DispatchRecord record = new DispatchRecord();
            record.setOrderId(event.getOrderId());
            record.setEvent(event.getEvent());
            record.setDriverId(event.getDriverId());
            record.setMetricType(event.getMetricType());
            record.setDistanceM(event.getDistanceM());
            record.setWeight(event.getWeight());
            record.setWaitMs(event.getWaitMs());
            record.setCreateTime(LocalDateTime.now());
            dispatchRecordMapper.insert(record);
        } catch (Exception e) {
            // 埋点失败绝不能影响派单
            log.warn("派单埋点写入失败 event={} orderId={}", event.getEvent(), event.getOrderId(), e);
        }
    }
}