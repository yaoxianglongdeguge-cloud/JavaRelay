package com.example.javarelay.datamanage.service.impl;

import com.example.javarelay.datamanage.dto.PlaceView;
import com.example.javarelay.datamanage.dto.ReverseView;
import com.example.javarelay.datamanage.provider.AmapPlaceProvider;
import com.example.javarelay.datamanage.service.PlaceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PlaceServiceImpl implements PlaceService {

    private static final int MAX_LIMIT = 20;

    @Autowired
    AmapPlaceProvider amapPlaceProvider;

    @Override
    public List<PlaceView> search(String keywords, String city, int limit) {

        if (keywords == null || keywords.isBlank()) {
            return List.of();
        }

        int size = limit <= 0 ? 10 : Math.min(limit, MAX_LIMIT);

        return amapPlaceProvider.search(keywords.trim(), city, size);
    }

    @Override
    public ReverseView reverse(String lng, String lat) {

        if (lng == null || lat == null) {
            return null;
        }
        return amapPlaceProvider.reverse(lng, lat);
    }
}