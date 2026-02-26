package cn.zhage.aimin.auth1.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("t_user1")
public class User {

    private int id;

    @TableField("username")
    private String username;

    @TableField("password")
    private String password;

}
