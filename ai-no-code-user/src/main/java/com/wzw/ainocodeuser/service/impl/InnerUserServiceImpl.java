package com.wzw.ainocodeuser.service.impl;

import com.wzw.ainocodemother.innerservice.InnerUserService;
import com.wzw.ainocodemother.model.vo.UserVO;
import com.wzw.ainocodeuser.service.UserService;
import jakarta.annotation.Resource;
import org.apache.dubbo.config.annotation.DubboService;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import com.wzw.ainocodemother.model.entity.User;
@DubboService
public class InnerUserServiceImpl implements InnerUserService {

    @Resource
    private UserService userService;

    @Override
    public List<User> listByIds(Collection<? extends Serializable> ids) {
        return userService.listByIds(ids);
    }

    @Override
    public User getById(Serializable id) {
        return userService.getById(id);
    }

    @Override
    public UserVO getUserVO(User user) {
        return userService.getUserVO(user);
    }

    @Override
    public boolean isAdmin(User user) {
        return userService.isAdmin(user);
    }
}
