package com.sws.ojbackenduserservice.controller.inner;

import com.sws.backendmodel.model.entity.User;
import com.sws.ojbackendserviceclient.service.UserFeignClient;
import com.sws.ojbackenduserservice.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import java.util.Collection;
import java.util.List;

/**
 * 该服务仅用于内部调用
 */

@RestController
@RequestMapping("/inner")
public class UserInnerController implements UserFeignClient{

    @Resource
    private UserService userService;

    @Override
    @GetMapping("/get/id")
    public User getById(long userId) {
        return userService.getById(userId);
    }

    @Override
    @GetMapping("/get/ids")
    public List<User> listByIds(Collection<Long> idList) {
        return userService.listByIds(idList);
    }
}
