package com.ding.entity.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.Serializable;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
//用户空间
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserSpaceDto implements Serializable {
    /*已使用的空间*/
    private Long userSpace;
    /*总空间*/
    private Long totalSpace;

    public Long getUserSpace() {
        return userSpace;
    }

    public void setUserSpace(Long userSpace) {
        this.userSpace = userSpace;
    }

    public Long getTotalSpace() {
        return totalSpace;
    }

    public void setTotalSpace(Long totalSpace) {
        this.totalSpace = totalSpace;
    }
}
