package cn.zhage.aimin.auth1.controller;


import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.zhage.aimin.auth1.common.Result;
import cn.zhage.aimin.auth1.dto.UserDTO;
import cn.zhage.aimin.auth1.entity.User;
import cn.zhage.aimin.auth1.service.UserService;
import cn.zhage.aimin.satoken1.admin.AdminStpUtil;
import cn.zhage.aimin.satoken1.user.UserStpUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    //测试user用户 登陆和验证
    @GetMapping("/login")
    public String log(){
        String openId ="abd";//假设小程序传递过来的值
        SaTokenInfo saTokenInfo = UserStpUtil.miniLogin(openId);
//        List<String> list = userService.getAllPermission();
//        redisTemplate.opsForList().leftPushAll("permission", list);

        return saTokenInfo.getTokenValue();
    }

    @GetMapping("/loginOut")
    public Result<?> loginOut(){
        String loginId = (String) UserStpUtil.stpLogic.getLoginId();
        redisTemplate.delete(loginId);
        UserStpUtil.stpLogic.logout();


        return Result.success();
    }



    @GetMapping("/checkLogin")
    public String checkLogin(){
        return "登录成功";
    }


    // 测试admin用户 登陆和验证
    @GetMapping("/adminLogin")
    public String adminLogin(){
        SaTokenInfo saTokenInfo = AdminStpUtil.login("1");
        return saTokenInfo.getTokenValue();
    }

    @GetMapping("/checkAdminLogin")
    public String checkAdminLogin(){
        return "登录成功";
    }

    @GetMapping("/permission1")
    @SaCheckPermission("user:add")
    public String permission1(){
        UserStpUtil.stpLogic.checkPermission("permission1");
        UserStpUtil.stpLogic.checkRole("admin");

        return "Success";
    }

    @GetMapping("/delete")
    public String delete(){
        userService.removeById(1);
        return "Success";
    }

}
