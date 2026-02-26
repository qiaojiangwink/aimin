package cn.zhage.aimin.auth1.service;


import cn.zhage.aimin.auth1.WxApiUrlConstants;
import cn.zhage.aimin.auth1.pojo.Jscode2sessionResult;
import cn.zhage.aimin.auth1.properties.WXProperties;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.nacos.shaded.com.google.common.base.Joiner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

import static java.lang.StringTemplate.STR;


@Service
@RequiredArgsConstructor// 生成构造函数，需要 final 修饰的字段
public class WxService {
    private final RestTemplate restTemplate;
    private final WXProperties wxProperties;

    public static final String url = "https://api.weixin.qq.com/sns/jscode2session";
    public Jscode2sessionResult WxLogin(String code) {
        Map<String, Object> params =new HashMap<>(6);
        params.put("appid", wxProperties.getAppid());
        params.put("secret",wxProperties.getSecret());
        params.put("js_code",code);// 微信登录的 js_code
        params.put("grant_type","authorization_code");//官方固定值
        String paramStr = Joiner.on("&").withKeyValueSeparator("=").join(params);
        String url = STR."\{WxApiUrlConstants.Miniprogram.DO_LOGIN_URL}?\{paramStr}";
        String response = restTemplate.getForObject(url, String.class);
        return JSONObject.parseObject(response, Jscode2sessionResult.class);
    }

}
