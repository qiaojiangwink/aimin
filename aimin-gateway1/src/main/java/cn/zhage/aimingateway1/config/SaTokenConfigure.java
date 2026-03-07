package cn.zhage.aimingateway1.config;

import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import cn.zhage.aimin.satoken1.admin.AdminStpUtil;
import cn.zhage.aimin.satoken1.user.UserStpUtil;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * [Sa-Token 权限认证] 配置类
 * @author click33
 */
@Configuration
public class SaTokenConfigure {
    // 注册 Sa-Token全局过滤器
    @Bean
    public SaReactorFilter getSaReactorFilter() {
        return new SaReactorFilter()
                // 拦截地址
                .addInclude("/**")    /* 拦截全部path */
                // 开放地址  只有登陆接口才需要放行不验证
                .addExclude("/test/login")
                // 鉴权方法：每次访问进入
                .setAuth(obj -> {
//                    String url = SaHolder.getRequest().getUrl();
//                    String requestPath = SaHolder.getRequest().getRequestPath();
//                    System.out.println( url);
//                    System.out.println( requestPath);
//
//                    String s = extractPath(url);
//                    System.out.println("s: " + s);
                    System.out.println("---------- 进入Sa-Token全局认证 -----------");

                    // 登录校验 -- 拦截所有路由，并排除/test/login 用于开放登录
                    SaRouter.match("/test/checkLogin", () -> UserStpUtil.stpLogic.checkLogin());
                    SaRouter.match("/test/checkAdminLogin", () -> AdminStpUtil.stpLogic.checkLogin());

                    // 更多匹配 ...  */
                })
                // 异常处理方法：每次setAuth函数出现异常时进入
                .setError(e -> {
                    return SaResult.error(e.getMessage());
                })
                ;
    }

    /**
     *  截取路径中的path
     * 例如: /aimin-auth/test/login -> /test/login
     */
    private String extractPath(String urlString) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(urlString);
        String path = builder.build().getPath();
        assert path != null;
        if (path.startsWith("/")){
            path = path.substring(1);
        }
        return path;
    }
}