package com.example.javarelay.datamanage.service;

import com.example.javarelay.datamanage.dto.PlaceView;
import com.example.javarelay.datamanage.dto.ReverseView;

import java.util.List;

public interface PlaceService {

    // 关键字搜索地点，返回带坐标的候选
    List<PlaceView> search(String keywords, String city, int limit);

    // 坐标反查城市，用于「我的位置」确定所属城市
    ReverseView reverse(String lng, String lat);
}