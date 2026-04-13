package com.example.demo.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("login_user")
public class User {
    @TableId
    private Long id;
    private String loginName;
    private String password;
}
