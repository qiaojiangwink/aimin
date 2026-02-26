package cn.zhage.aimin.auth1.controller;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import cn.zhage.aimin.auth1.common.Result;
import cn.zhage.aimin.auth1.pojo.Jscode2sessionResult;
import cn.zhage.aimin.auth1.service.WxService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/public/wx")
@RequiredArgsConstructor// 生成构造函数，需要 final 修饰的字段
public class WxController {


    private final WxService wxService;

    @RequestMapping("/token")
    public Result token(String code){
        Jscode2sessionResult jscode2sessionResult = wxService.WxLogin(code);
        //数据库存储 先跳过 成功

        // 登录
        StpUtil.login(1);
        // 获取 token
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        // 获取 token 名称
        String tokenName = tokenInfo.getTokenName();
        // 获取 token 值
        String tokenValue = tokenInfo.getTokenValue();
        if (tokenName == null || tokenValue == null){
            return Result.error("token获取失败");
        }
        return Result.success(tokenInfo);

    }
}
