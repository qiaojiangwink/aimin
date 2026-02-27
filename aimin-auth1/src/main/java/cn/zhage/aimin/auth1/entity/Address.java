package cn.zhage.aimin.auth1.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_address1")
public class Address {
    private Long id;
    private Long userId;
    private String name;
    private String city;
    private String address;
}
