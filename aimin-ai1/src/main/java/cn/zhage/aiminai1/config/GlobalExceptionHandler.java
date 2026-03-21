package cn.zhage.aiminai1.config;


import cn.zhage.aimin.base.Response.Result;
import cn.zhage.aimin.base.Response.exception.BusinessException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/*
 *
 * @author 
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public Result<?> businessException(BusinessException ex) {
        String message = ex.getMessage();
        return Result.error(message);
    }
}
