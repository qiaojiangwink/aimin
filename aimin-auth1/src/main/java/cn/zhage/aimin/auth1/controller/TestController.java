package cn.zhage.aimin.auth1.controller;


import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.zhage.aimin.auth1.dto.UserDTO;
import cn.zhage.aimin.auth1.entity.User;
import cn.zhage.aimin.auth1.service.UserService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.Wrapper;
import java.util.List;

@RestController
@RequestMapping("/test")
@RequiredArgsConstructor//构造器注入
public class TestController {

    private final RedisTemplate<String, Object> redisTemplate;



    private final UserService userService;
    @GetMapping("/test")
    public String test() {
        try {
            StpUtil.checkLogin();
        }catch (Exception e) {
            return "请先登录";
        }
        return "登录成功";
    }

    @GetMapping("/getAll")
    public String getAll(){
        return userService.list().toString();
    }

    @GetMapping("/join")
    public String join(){
        List<UserDTO> list = userService.getUserListJoinAddress(2);
        for (Object userDTO : list){
            System.out.println(userDTO);
        }
        return "success";
    }

    @GetMapping("/join2")
    public String join2(){
        List<User> list = userService.listDeep(Wrappers.emptyWrapper());
        return "success";
    }

    @GetMapping("/redis")
    public String redis(){
        redisTemplate.opsForValue().set("name", "zhangsan");
        return "success";
    }

    @GetMapping("/login")
    public String log(){
        SaLoginModel saLoginModel = new SaLoginModel();
        saLoginModel.setIsWriteHeader(false);
        StpUtil.login(1,saLoginModel);
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        return tokenInfo.getTokenValue();
    }

    @GetMapping("/checkLogin")
    public String checkLogin(){
        return "登录成功";
    }
}
