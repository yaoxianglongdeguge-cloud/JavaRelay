package com.example.javarelay.datamanage.controller;

import com.example.javarelay.datamanage.dto.ProfileView;
import com.example.javarelay.datamanage.service.ProfileService;
import com.example.javarelay.dto.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class ProfileController {

    @Autowired
    ProfileService profileService;

    @GetMapping("/passenger/profile")
    public Result passengerProfile(@RequestAttribute("userId") Long passengerId) {

        ProfileView view = profileService.passengerProfile(passengerId);

        if (view == null) {
            return Result.fail("账号不存在");
        }
        return Result.success("查询成功", view);
    }

    @GetMapping("/driver/profile")
    public Result driverProfile(@RequestAttribute("userId") Long driverId) {

        ProfileView view = profileService.driverProfile(driverId);

        if (view == null) {
            return Result.fail("账号不存在");
        }
        return Result.success("查询成功", view);
    }

    // 只允许改昵称，手机号/密码不在这里改
    @PostMapping("/passenger/profile/nickname")
    public Result updatePassengerNickname(@RequestAttribute("userId") Long passengerId,
                                          @RequestBody Map<String, String> body) {

        String nickname = body == null ? null : body.get("nickname");

        if (nickname == null || nickname.trim().isEmpty()) {
            return Result.fail("昵称不能为空");
        }
        if (!profileService.updatePassengerNickname(passengerId, nickname)) {
            return Result.fail("修改失败");
        }
        return Result.success("已保存", null);
    }

    @PostMapping("/driver/profile/nickname")
    public Result updateDriverNickname(@RequestAttribute("userId") Long driverId,
                                       @RequestBody Map<String, String> body) {

        String nickname = body == null ? null : body.get("nickname");

        if (nickname == null || nickname.trim().isEmpty()) {
            return Result.fail("昵称不能为空");
        }
        if (!profileService.updateDriverNickname(driverId, nickname)) {
            return Result.fail("修改失败");
        }
        return Result.success("已保存", null);
    }

    // 司机选乘客指标类型，写 drivers.type
    @PostMapping("/driver/prefer-type")
    public Result updateDriverPreferType(@RequestAttribute("userId") Long driverId,
                                         @RequestBody Map<String, String> body) {

        String type = body == null ? null : body.get("type");

        if (type == null || type.trim().isEmpty()) {
            return Result.fail("类型不能为空");
        }
        if (!profileService.updateDriverPreferType(driverId, type.trim())) {
            return Result.fail("不支持的类型: " + type.trim());
        }
        return Result.success("已保存", profileService.preferTypes());
    }
}