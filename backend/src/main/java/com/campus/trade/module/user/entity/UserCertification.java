package com.campus.trade.module.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_certification")
public class UserCertification {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String studentNo;
    private String email;
    /** 0 待审核 / 1 通过 / 2 驳回 */
    private Integer status;
    private LocalDateTime submitAt;
    private LocalDateTime auditAt;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
