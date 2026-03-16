package cn.zhage.aimin.auth1.entity;

import cn.zhage.aimin.ds1.annotation.DictTranslate;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.github.yulichang.annotation.EntityMapping;
import lombok.Data;

import java.util.List;

@Data
@TableName("t_user1")
public class User {

    private int id;

    @TableField("username")
    private String username;

    @TableField("password")
    private String password;

    @TableField("pid")
    private int pid;

    @TableField("sex")
    @DictTranslate(valueTo = "sexName")
    private int sex;

    private String sexName;

    @TableField(exist = false)
    @EntityMapping(thisField = "pid", joinField = "id")
    private User parent;

    /**
     * 查询地址 (一对多)
     */
    @TableField(exist = false)
    @EntityMapping(thisField = "id", joinField = "userId")
    private List<Address> addressList;

    @TableLogic
    private String deleted;

}
