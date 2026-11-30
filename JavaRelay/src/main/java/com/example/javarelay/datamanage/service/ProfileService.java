package com.example.javarelay.datamanage.service;

import com.example.javarelay.datamanage.dto.ProfileView;

public interface ProfileService {

    // 乘客/司机资料同一套视图，按 userType 区分
    ProfileView passengerProfile(Long passengerId);

    ProfileView driverProfile(Long driverId);

    // 只改昵称，不动其他任何字段
    boolean updatePassengerNickname(Long passengerId, String nickname);

    boolean updateDriverNickname(Long driverId, String nickname);
}