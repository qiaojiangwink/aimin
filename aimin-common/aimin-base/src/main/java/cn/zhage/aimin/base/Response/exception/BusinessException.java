package cn.zhage.aimin.base.Response.exception;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/*
 *
 * @author 渣哥
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)//继承父类属性
public class BusinessException extends RuntimeException{

    @Serial
    private static final long serialVersionUID = 1L;

    private String message;

    public static BusinessException of(String message) {
        return new BusinessException(message);
    }
    public BusinessException(String message) {
        this.message = message;
    }
}
