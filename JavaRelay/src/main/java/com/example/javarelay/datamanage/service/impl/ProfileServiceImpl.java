package com.example.javarelay.datamanage.service.impl;

import com.example.javarelay.data.entity.Driver;
import com.example.javarelay.data.entity.DriverDetail;
import com.example.javarelay.data.entity.Passenger;
import com.example.javarelay.datamanage.dto.ProfileView;
import com.example.javarelay.datamanage.mapper.ProfileMapper;
import com.example.javarelay.datamanage.service.ProfileService;
import com.example.javarelay.orderstatus.dispatch.dispatchimpl.allocdriver.metric.judgepassenger.PassengerMetric;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ProfileServiceImpl implements ProfileService {

    private static final int NICKNAME_MAX = 20;

    // 精选色相：蓝 / 靛 / 紫 / 品红 / 橙 / 青，避开黄绿
    private static final int[] AVATAR_HUES = {214, 250, 285, 330, 18, 172};

    @Autowired
    ProfileMapper profileMapper;

    // 可选类型直接由指标实现类决定，新增一个指标就自动出现在这里
    @Autowired
    List<PassengerMetric> passengerMetrics;

    @Override
    public ProfileView passengerProfile(Long passengerId) {

        Passenger passenger = profileMapper.selectPassenger(passengerId);

        if (passenger == null) {
            return null;
        }

        ProfileView view = base(passengerId, "passenger", "乘客",
                passenger.getNickname(), passenger.getPhone(), passenger.getCreateTime());

        view.setTotalOrders(profileMapper.countPassengerOrders(passengerId));
        view.setFinishedOrders(profileMapper.countPassengerFinished(passengerId));
        view.setCancelledOrders(profileMapper.countPassengerCancelled(passengerId));
        return view;
    }

    @Override
    public ProfileView driverProfile(Long driverId) {

        DriverDetail detail = profileMapper.selectDriverDetail(driverId);

        if (detail == null) {
            return null;
        }

        Driver driver = profileMapper.selectDriver(driverId);

        ProfileView view = base(driverId, "driver", "司机",
                detail.getNickname(), detail.getPhone(), detail.getCreateTime());

        view.setTotalOrders(profileMapper.countDriverFinished(driverId));
        view.setFinishedOrders(profileMapper.countDriverFinished(driverId));
        view.setCancelledOrders(0);
        view.setScore(detail.getScore() == null ? null : BigDecimal.valueOf(detail.getScore()));

        if (driver != null) {
            view.setWorkStatus(driver.getStatus());
            view.setWorkStatusName(workStatusName(driver.getStatus()));
            // status != 0 表示正在接单/有进行中订单
            view.setHasActiveOrder(driver.getStatus() != null && driver.getStatus() != 0);
            view.setPreferType(driver.getType());
        }
        view.setPreferTypeOptions(preferTypes());
        return view;
    }

    @Override
    public boolean updateDriverPreferType(Long driverId, String type) {

        if (type == null || !preferTypes().contains(type)) {
            return false;
        }
        return profileMapper.updateDriverType(driverId, type) > 0;
    }

    @Override
    public List<String> preferTypes() {
        return passengerMetrics.stream().map(PassengerMetric::type).toList();
    }

    @Override
    public boolean updatePassengerNickname(Long passengerId, String nickname) {

        String name = clean(nickname);

        if (name == null) {
            return false;
        }

        Passenger passenger = profileMapper.selectPassenger(passengerId);

        if (passenger == null) {
            return false;
        }
        return profileMapper.updatePassengerNickname(passengerId, name) > 0;
    }

    @Override
    public boolean updateDriverNickname(Long driverId, String nickname) {

        String name = clean(nickname);

        if (name == null) {
            return false;
        }

        DriverDetail detail = profileMapper.selectDriverDetail(driverId);

        if (detail == null) {
            return false;
        }
        return profileMapper.updateDriverNickname(driverId, name) > 0;
    }

    private ProfileView base(Long userId, String type, String typeName,
                             String nickname, String phone, java.time.LocalDateTime createTime) {

        ProfileView view = new ProfileView();
        view.setUserId(userId);
        view.setUserType(type);
        view.setUserTypeName(typeName);
        view.setNickname(nickname == null ? "未命名" : nickname);
        view.setPhone(maskPhone(phone));
        view.setCreateTime(createTime);

        // 头像：昵称首字 + 由 id 决定的色相，同一账号永远同色
        String text = view.getNickname().trim();
        view.setAvatarText(text.isEmpty() ? "?" : text.substring(0, 1));
        int idx = (int) (Math.abs(userId == null ? 0 : userId) % AVATAR_HUES.length);
        view.setAvatarHue(AVATAR_HUES[idx]);
        return view;
    }

    private String maskPhone(String phone) {

        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private String clean(String nickname) {

        if (nickname == null) {
            return null;
        }

        String name = nickname.trim();

        if (name.isEmpty()) {
            return null;
        }
        if (name.length() > NICKNAME_MAX) {
            return name.substring(0, NICKNAME_MAX);
        }
        return name;
    }

    private String workStatusName(Integer status) {

        if (status == null) {
            return "未知";
        }

        return switch (status) {
            case 0 -> "空闲";
            case 1 -> "接单中";
            case 2 -> "行程中";
            default -> "状态 " + status;
        };
    }
}