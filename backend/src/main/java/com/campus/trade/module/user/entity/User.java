package com.campus.trade.module.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String passwordHash;
    private String nickname;
    private String avatar;
    private String phone;
    private String email;
    private String campus;
    private String college;
    /** 0 未认证 / 1 审核中 / 2 已认证 / 3 驳回 */
    private Integer certStatus;
    /** 0 学生 / 1 管理员 */
    private Integer role;
    /** 0 正常 / 1 禁用 / 2 限制发布 */
    private Integer status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
