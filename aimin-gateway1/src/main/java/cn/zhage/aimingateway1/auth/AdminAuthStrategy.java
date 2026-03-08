package cn.zhage.aimingateway1.auth;


import cn.zhage.aimin.satoken1.admin.AdminStpUtil;

public class AdminAuthStrategy implements LoginCheckStrategy{
    @Override
    public void checkAuth() {
        AdminStpUtil.stpLogic.checkLogin();
    }
}
