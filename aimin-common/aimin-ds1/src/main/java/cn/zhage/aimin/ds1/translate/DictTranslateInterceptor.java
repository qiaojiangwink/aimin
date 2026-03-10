package cn.zhage.aimin.ds1.translate;


import cn.zhage.aimin.ds1.annotation.DictTranslate;
import cn.zhage.aimin.ds1.entity.Dict;
import cn.zhage.aimin.ds1.mapper.DictMapper;
import cn.zhage.aimin.ds1.service.DictService;
import lombok.RequiredArgsConstructor;
import org.apache.ibatis.executor.resultset.ResultSetHandler;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;

import java.lang.reflect.Field;
import java.sql.Statement;
import java.util.List;

@Intercepts({@Signature(type = ResultSetHandler.class, method = "handleResultSets", args = {Statement.class})})

@RequiredArgsConstructor
public class DictTranslateInterceptor implements Interceptor {

    private final DictService dictService;
    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        //1.查询出数据来
        //2.遍历字段是否有@DictTranslate注解
        //3.有就获取注解的valueTo的key
        //4.在dict表中查询valueTo的value
        System.out.println("拦截器执行了");
        Object result = invocation.proceed();
        if (result instanceof List){
            for (Object object : (List<?>)result){
                Class<?> Clazz = object.getClass();
                for (Field field : Clazz.getDeclaredFields()) {
                    if (field.isAnnotationPresent(DictTranslate.class)) {
                        DictTranslate annotation = field.getAnnotation(DictTranslate.class);
                        String targetField = annotation.valueTo();
                        field.setAccessible(true);
                        Object value = field.get(object);
                        Field declaredField = Clazz.getDeclaredField(targetField);
                        Dict byId = dictService.getById((int) value);
                        if (null != byId) {
                            String dictName = byId.getDictName();
                            declaredField.setAccessible(true);
                            declaredField.set(object, dictName);
                        }

                    }
                }
            }
        }

        return result;
    }


}
