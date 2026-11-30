package com.example.javarelay.datamanage.service.impl;

import com.example.javarelay.datamanage.dto.OrderView;
import com.example.javarelay.datamanage.mapper.OrderQueryMapper;
import com.example.javarelay.orderstatus.entity.Order;
import com.example.javarelay.orderstatus.entity.OrderDetail;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderQueryServiceBatchTest {

    private static Order order(long id) {
        // Order 只有带 passengerId 的构造器
        Order o = new Order(1L);
        o.setId(id);
        o.setStatus(7);
        return o;
    }

    private static OrderDetail detail(long orderId, Long routeId) {
        OrderDetail d = new OrderDetail();
        d.setOrderId(orderId);
        d.setRouteId(routeId);
        return d;
    }

    private static OrderQueryServiceImpl service(OrderQueryMapper mapper) {
        OrderQueryServiceImpl service = new OrderQueryServiceImpl();
        service.orderQueryMapper = mapper;
        return service;
    }

    @Test
    @DisplayName("历史列表固定 3 次查询，不随条数增长")
    void historyUsesFixedQueryCount() {

        OrderQueryMapper mapper = mock(OrderQueryMapper.class);

        List<Order> orders = new ArrayList<>();
        List<OrderDetail> details = new ArrayList<>();

        for (long i = 1; i <= 30; i++) {
            orders.add(order(i));
            details.add(detail(i, i));
        }

        when(mapper.selectHistoryByPassenger(1L, 30)).thenReturn(orders);
        when(mapper.selectDetailByOrderIds(anyList())).thenReturn(details);
        when(mapper.selectRouteByIds(anyList())).thenReturn(List.of());

        List<OrderView> views = service(mapper).passengerHistory(1L, 30);

        assertEquals(30, views.size());

        verify(mapper, times(1)).selectHistoryByPassenger(1L, 30);
        verify(mapper, times(1)).selectDetailByOrderIds(anyList());
        verify(mapper, times(1)).selectRouteByIds(anyList());

        // 绝不能逐条查
        verify(mapper, never()).selectDetail(anyLong());
        verify(mapper, never()).selectRoute(anyLong());
    }

    @Test
    @DisplayName("没有订单时不拼 IN () 空列表")
    void emptyHistory() {

        OrderQueryMapper mapper = mock(OrderQueryMapper.class);
        when(mapper.selectHistoryByPassenger(1L, 20)).thenReturn(List.of());

        assertEquals(0, service(mapper).passengerHistory(1L, 20).size());

        verify(mapper, never()).selectDetailByOrderIds(anyList());
        verify(mapper, never()).selectRouteByIds(anyList());
    }

    @Test
    @DisplayName("routeId 为空的订单不会去查路线")
    void orderWithoutRoute() {

        OrderQueryMapper mapper = mock(OrderQueryMapper.class);
        when(mapper.selectHistoryByPassenger(1L, 20)).thenReturn(List.of(order(1)));
        when(mapper.selectDetailByOrderIds(anyList())).thenReturn(List.of(detail(1, null)));

        List<OrderView> views = service(mapper).passengerHistory(1L, 20);

        assertEquals(1, views.size());
        verify(mapper, never()).selectRouteByIds(anyList());
    }
}