package com.sws.ojbackendserviceclient.service;

import com.sws.backendmodel.model.entity.User;
import com.sws.backendmodel.model.enums.UserRoleEnum;
import com.sws.backendmodel.model.vo.UserVO;
import com.sws.swsbackendcommon.common.ErrorCode;
import com.sws.swsbackendcommon.exception.BusinessException;
import com.sws.swsbackendcommon.utils.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Collection;
import java.util.List;

/**
 * 用户服务
 */
@FeignClient(name = "oj-backend-user-service", path = "/api/user/inner")
public interface UserFeignClient {

    /**
     * 根据id获取用户
     */
    @GetMapping("/get/id")
    User getById(@RequestParam("userId") long userId);

    /**
     * 根据id获取用户列表
     */
    @GetMapping("/get/ids")
    List<User> listByIds(@RequestParam("idList") Collection<Long> idList);

    /**
     * 获取当前登录用户
     */
    default User getLoginUser(HttpServletRequest request) {
        //先判断是否已登录
        Long userId = JwtUtils.getUserIdFromRequest(request);
        if (userId == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return this.getById(userId);
    }

    /**
     * 是否为管理员
     */
    default boolean isAdmin(User user) {
        return user.getUserRole().equals(UserRoleEnum.ADMIN.getValue());
    }

    /**
     * 获取脱敏的用户信息
     */
    default UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }


}
