package cn.zhage.aimin.auth1.service.impl;

import cn.zhage.aimin.auth1.entity.User;
import cn.zhage.aimin.auth1.mapper.UserMapper;
import cn.zhage.aimin.auth1.service.UserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {


}
