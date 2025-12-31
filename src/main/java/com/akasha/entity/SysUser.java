package com.akasha.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    private String username;

    private String password;

    private String nickname;

    private String email;

    private String avatar;

    @TableField("is_admin")
    private Integer isAdmin;

    @TableField("status")
    private Integer status;

    public boolean isAdmin() {
        return isAdmin != null && isAdmin == 1;
    }

    public boolean isEnabled() {
        return status != null && status == 1;
    }
}
