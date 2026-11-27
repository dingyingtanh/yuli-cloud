package com.ding.entity.vo;

import com.ding.enums.DateTimePatternEnum;
import com.ding.utils.DateUtils;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
public class FileInfoVO implements Serializable{
    /**
     * 文件id
     */
    private String fileId;
    /**
     * 父级id
     */
    private String filePid;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 文件封面
     */
    private String fileCover;
    /**
     * 文件最后更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastUpdateTime;
    /**
     * 0:文件 1:目录
     */
    private Integer folderType;

    /**
     * 文件分类 1:视频 2:音频 3:图片 4:文本 5:其他
     */
    private Integer fileCategory;

    /**
     * 1:视频 2:音频 3:图片 4:pdf 5:doc 6:excel 7:txt 8:code 9:zip 10: 其他
     */
    private Integer fileType;

    /**
     * 0:转码中 1:转码失败 2:转成功
     */
//    @JsonIgnore就是让特定的字段在 JSON 的序列化和反序列化操作中被 “忽略” 掉，起到了一种控制数据展示和交互的作用。
    private Integer status;

    // 回收站删除时间
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date recoveryTime;
    public Date getRecoveryTime() {
        return recoveryTime;
    }

    public void setRecoveryTime(Date recoveryTime) {
        this.recoveryTime = recoveryTime;
    }


    public String getFileId() {
        return fileId;
    }

    public void setFileId(String fileId) {
        this.fileId = fileId;
    }

    public String getFilePid() {
        return filePid;
    }

    public void setFilePid(String filePid) {
        this.filePid = filePid;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFileCover() {
        return fileCover;
    }

    public void setFileCover(String fileCover) {
        this.fileCover = fileCover;
    }

    public Date getLastUpdateTime() {
        return lastUpdateTime;
    }

    public void setLastUpdateTime(Date lastUpdateTime) {
        this.lastUpdateTime = lastUpdateTime;
    }

    public Integer getFolderType() {
        return folderType;
    }

    public void setFolderType(Integer folderType) {
        this.folderType = folderType;
    }

    public Integer getFileCategory() {
        return fileCategory;
    }

    public void setFileCategory(Integer fileCategory) {
        this.fileCategory = fileCategory;
    }

    public Integer getFileType() {
        return fileType;
    }

    public void setFileType(Integer fileType) {
        this.fileType = fileType;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return "文件id:" + (fileId == null ? "空" : fileId) +  ",父级id:" + (filePid == null ? "空" : filePid) + ",文件大小:" + (fileSize == null ? "空" : fileSize) + ",文件名称:" + (fileName == null ? "空" : fileName) + ",文件封面:" + (fileCover == null ? "空" : fileCover) + ",文件最后更新时间:" + (lastUpdateTime == null ? "空" : DateUtils.format(lastUpdateTime,DateTimePatternEnum.YYYY_MM_DD_HH_MM_SS.getPattern())) + ",0:文件 1:目录:" + (folderType == null ? "空" : folderType) + ",文件分类 1:视频 2:音频 3:图片 4:文本 5:其他:" + (fileCategory == null ? "空" : fileCategory) + ",1:视频 2:音频 3:图片 4:pdf 5:doc 6:excel 7:txt 8:code 9:zip 10: 其他:" + (fileType == null ? "空" : fileType) + ",0:转码中 1:转码失败 2:转成功:" + (status == null ? "空" : status) ;
    }
}
