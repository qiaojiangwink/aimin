package cn.zhage.aimin.satoken1.user;

import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpLogic;

public class UserStpUtil {
    public  static StpLogic stpLogic = new StpLogic("USER");

    public static final String PC = "PC";
    public static final String MINI = "MINI";

    //假设是小程序登陆
    public static SaTokenInfo miniLogin(String key){
        SaLoginModel config = new SaLoginModel();
        config.setIsWriteHeader(false);
        config.setDevice(MINI);
        stpLogic.login(key, config);
        return stpLogic.getTokenInfo();
    }
    //假设是web登陆
    public static void pcLogin(String key){
        SaLoginModel config = new SaLoginModel();
        config.setIsWriteHeader(false);
        config.setDevice(PC);
        stpLogic.login(key, config);
    }

}
