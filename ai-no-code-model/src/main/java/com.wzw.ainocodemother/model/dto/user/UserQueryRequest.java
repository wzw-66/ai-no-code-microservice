package com.wzw.ainocodemother.model.dto.user;

import com.wzw.ainocodemother.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 用户更新
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class UserQueryRequest extends PageRequest implements Serializable {

    /**
     * id
     */
    private Long id;
    /**
     * 用户昵称
     */
    private String userName;
    /**
     * 账号
     */
     private String userAccount;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户简历
     */
    private String userProfile;
    /**
     * 用户角色：user,admin
     */
    private String userRole;




}
