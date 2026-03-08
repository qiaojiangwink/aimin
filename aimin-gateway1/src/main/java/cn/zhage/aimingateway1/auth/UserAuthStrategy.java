package cn.zhage.aimingateway1.auth;

import cn.zhage.aimin.satoken1.user.UserStpUtil;

public class UserAuthStrategy implements LoginCheckStrategy{
    @Override
    public void checkAuth() {
        UserStpUtil.stpLogic.checkLogin();
    }
}
