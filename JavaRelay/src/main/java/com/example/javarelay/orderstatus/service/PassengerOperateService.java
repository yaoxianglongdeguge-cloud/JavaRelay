package com.example.javarelay.orderstatus.service;

import com.example.javarelay.orderstatus.dispatch.service.DispatchService;
import com.example.javarelay.orderstatus.dto.PassengerDto;
import com.example.javarelay.dto.Result;


public interface PassengerOperateService {

    public Result PutOrder(PassengerDto passengerDto);

    public Result ReComputeMoney(Long orderId);

    public Result CancelOrder(Long passengerId);

    public Result FinishOrder(Long passengerId);
}