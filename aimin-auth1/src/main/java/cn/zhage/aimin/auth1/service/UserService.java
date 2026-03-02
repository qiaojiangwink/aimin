package cn.zhage.aimin.auth1.service;

import cn.zhage.aimin.auth1.dto.UserDTO;
import cn.zhage.aimin.auth1.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.github.yulichang.extension.mapping.base.MPJDeepService;

import java.util.List;

public interface UserService extends MPJDeepService<User> {

     List<UserDTO> getUserListJoinAddress(int userId);
}
