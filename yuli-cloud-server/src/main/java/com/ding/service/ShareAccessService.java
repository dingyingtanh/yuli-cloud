package com.ding.service;

import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.query.FileShareQuery;
import com.ding.enums.FileDelFlagEnum;
import com.ding.enums.FileFolderTypeEnums;
import com.ding.enums.ResponseCodeEnum;
import com.ding.exception.BusinessException;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.FileShareMapper;
import com.ding.utils.StringTools;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Set;

/** 提取码会话证明验证过分享，资源可见性由读取时的数据库记录决定。 */
@Service
public class ShareAccessService {
    private final FileShareMapper<FileShare, FileShareQuery> shares;
    private final FileInfoMapper<FileInfo, FileInfoQuery> files;

    public ShareAccessService(FileShareMapper<FileShare, FileShareQuery> shares,
                              FileInfoMapper<FileInfo, FileInfoQuery> files) {
        this.shares = shares;
        this.files = files;
    }

    public FileShare requireActiveShare(String shareId) throws BusinessException {
        FileShare share = shares.selectByShareId(shareId);
        if (share == null || StringTools.isEmpty(share.getFileId()) || StringTools.isEmpty(share.getUserId())
                || (share.getExpireTime() != null && share.getExpireTime().getTime() <= System.currentTimeMillis())) {
            throw new BusinessException(ResponseCodeEnum.CODE_902);
        }
        // 分享本身也可能位于已回收的目录内，核对它到网盘根目录的完整路径。
        requirePath(share.getUserId(), share.getFileId(), Constants.ZERO_STR);
        return share;
    }

    public FileShare requireVerifiedShare(String shareId, SessionShareDto session) throws BusinessException {
        if (session == null || StringTools.isEmpty(shareId) || !shareId.equals(session.getShareId())) {
            throw new BusinessException(ResponseCodeEnum.CODE_903);
        }
        FileShare share = requireActiveShare(shareId);
        if (!share.getFileId().equals(session.getFileId()) || !share.getUserId().equals(session.getShareUserId())) {
            throw new BusinessException(ResponseCodeEnum.CODE_903);
        }
        return share;
    }

    /** 仅返回分享根自身或其有效子项，断链、非目录父节点及环均拒绝访问。 */
    public FileInfo requireFile(FileShare share, String fileId) throws BusinessException {
        return requirePath(share.getUserId(), fileId, share.getFileId());
    }

    private FileInfo requirePath(String userId, String fileId, String rootId) throws BusinessException {
        Set<String> visited = new HashSet<>();
        String currentId = fileId;
        FileInfo target = null;
        while (!StringTools.isEmpty(currentId) && !Constants.ZERO_STR.equals(currentId) && visited.add(currentId)) {
            FileInfo current = files.selectByFileIdAndUserId(currentId, userId);
            if (current == null || !currentId.equals(current.getFileId()) || !userId.equals(current.getUserId())
                    || !FileDelFlagEnum.USING.getFlag().equals(current.getDleFlag())) {
                break;
            }
            boolean folder = FileFolderTypeEnums.FOLDER.getType().equals(current.getFolderType());
            if (!folder && (target != null || !FileFolderTypeEnums.FILE.getType().equals(current.getFolderType()))) {
                break;
            }
            if (target == null) {
                target = current;
            }
            if (currentId.equals(rootId) || (Constants.ZERO_STR.equals(rootId) && rootId.equals(current.getFilePid()))) {
                return target;
            }
            currentId = current.getFilePid();
        }
        throw new BusinessException(ResponseCodeEnum.CODE_902);
    }
}
