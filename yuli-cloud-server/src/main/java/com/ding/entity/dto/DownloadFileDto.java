package com.ding.entity.dto;

/** 短期下载凭证只记录逻辑文件及签发用途，下载时再查询当前文件。 */
public class DownloadFileDto {
    public enum Scope { PERSONAL, ADMIN, SHARE }

    private Scope scope;
    private String userId;
    private String fileId;
    private String shareId;

    public Scope getScope() {
        return scope;
    }

    public void setScope(Scope scope) {
        this.scope = scope;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFileId() {
        return fileId;
    }

    public void setFileId(String fileId) {
        this.fileId = fileId;
    }

    public String getShareId() {
        return shareId;
    }

    public void setShareId(String shareId) {
        this.shareId = shareId;
    }
}
