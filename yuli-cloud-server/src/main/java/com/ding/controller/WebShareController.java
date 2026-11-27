package com.ding.controller;

import com.ding.annotaion.GlobalInterceptor;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.DownloadFileDto.Scope;
import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.po.Info;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.vo.FileInfoVO;
import com.ding.entity.vo.FolderVo;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.vo.ResponseVo;
import com.ding.entity.vo.ShareInfoVO;
import com.ding.enums.FileDelFlagEnum;
import com.ding.enums.FileFolderTypeEnums;
import com.ding.enums.ResponseCodeEnum;
import com.ding.exception.BusinessException;
import com.ding.service.FileInfoService;
import com.ding.service.FileShareService;
import com.ding.service.InfoService;
import com.ding.service.ShareAccessService;
import com.ding.utils.CopyTools;
import com.ding.utils.StringTools;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.List;

@RestController("webShareController")
@RequestMapping("/showShare")
public class WebShareController extends CommonFileController {
    @Resource
    private FileShareService fileShareService;
    @Resource
    private FileInfoService fileInfoService;
    @Resource
    private InfoService infoService;
    @Resource
    private ShareAccessService shareAccess;

    @ModelAttribute
    public void preventSharedResponseCaching(HttpServletResponse response) {
        response.setHeader("Cache-Control", "private, no-store");
    }

    private FileShare verifiedShare(HttpSession session, String shareId) throws BusinessException {
        return shareAccess.requireVerifiedShare(shareId, getSessionShareFromSession(session, shareId));
    }

    private FileInfo sharedFile(HttpSession session, String shareId, String fileId) throws BusinessException {
        return shareAccess.requireFile(verifiedShare(session, shareId), fileId);
    }

    @RequestMapping("/getShareLoginInfo")
    public ResponseVo getShareLoginInfo(HttpSession session, String shareId) throws BusinessException {
        if (getSessionShareFromSession(session, shareId) == null) {
            return getSuccessResponseVo(null);
        }
        ShareInfoVO summary = summary(verifiedShare(session, shareId));
        SessionWebUserDto viewer = getUserInfoFromSession(session);
        summary.setCurrenUser(viewer != null && viewer.getUserId().equals(summary.getUserId()));
        return getSuccessResponseVo(summary);
    }

    @RequestMapping("/getShareInfo")
    public ResponseVo getShareInfo(String shareId) throws BusinessException {
        return getSuccessResponseVo(summary(shareAccess.requireActiveShare(shareId)));
    }

    private ShareInfoVO summary(FileShare share) throws BusinessException {
        ShareInfoVO result = CopyTools.copy(share, ShareInfoVO.class);
        FileInfo root = shareAccess.requireFile(share, share.getFileId());
        Info owner = infoService.getInfoByUserId(share.getUserId());
        if (owner == null) {
            throw new BusinessException(ResponseCodeEnum.CODE_902);
        }
        result.setFileName(root.getFileName());
        result.setNickName(owner.getNickName());
        result.setAvatar(owner.getQqAvatar());
        return result;
    }

    @RequestMapping("/checkShareCode")
    public ResponseVo checkShareCode(HttpSession session, String shareId, String code) throws BusinessException {
        SessionShareDto verified = fileShareService.checkShareCode(shareId, code);
        session.setAttribute(Constants.SESSION_SHARE_KEY + shareId, verified);
        return getSuccessResponseVo(null);
    }

    @RequestMapping("/loadFileList")
    public ResponseVo loadFileList(HttpSession session, String shareId, String filePid) throws BusinessException {
        FileShare share = verifiedShare(session, shareId);
        FileInfoQuery query = new FileInfoQuery();
        if (StringTools.isEmpty(filePid) || Constants.ZERO_STR.equals(filePid)) {
            query.setFileId(share.getFileId());
        } else {
            requireFolder(shareAccess.requireFile(share, filePid));
            query.setFilePid(filePid);
        }
        query.setUserId(share.getUserId());
        query.setDleFlag(FileDelFlagEnum.USING.getFlag());
        query.setOrderBy("last_update_time desc");
        PaginationResultVo<FileInfoVO> page = convert2PaginationVo(fileInfoService.findListByPage(query), FileInfoVO.class);
        for (FileInfoVO item : page.getList()) {
            item.setFileCover(null);
        }
        return getSuccessResponseVo(page);
    }

    @RequestMapping("/getFolderInfo")
    public ResponseVo getFolderInfo(HttpSession session, String shareId, String path) throws BusinessException {
        FileShare share = verifiedShare(session, shareId);
        if (StringTools.isEmpty(path)) {
            throw new BusinessException(ResponseCodeEnum.CODE_600);
        }
        List<FolderVo> folders = new ArrayList<>();
        for (String id : path.split("/", -1)) {
            FileInfo folder = shareAccess.requireFile(share, id);
            requireFolder(folder);
            folders.add(CopyTools.copy(folder, FolderVo.class));
        }
        return getSuccessResponseVo(folders);
    }

    private void requireFolder(FileInfo file) throws BusinessException {
        if (!FileFolderTypeEnums.FOLDER.getType().equals(file.getFolderType())) {
            throw new BusinessException(ResponseCodeEnum.CODE_902);
        }
    }

    @RequestMapping({"/getFile/{shareId}/{fileId}", "/ts/getVideoInfo/{shareId}/{fileId}"})
    public void getSharedFile(HttpServletResponse response, HttpSession session,
                              @PathVariable("shareId") String shareId, @PathVariable("fileId") String fileId) throws Exception {
        writePreview(response, sharedFile(session, shareId, fileId));
    }

    @RequestMapping({"/getFile/{shareId}/{fileId}/segments/{segmentName}",
                     "/ts/getVideoInfo/{shareId}/{fileId}/segments/{segmentName}"})
    public void getSegment(HttpServletResponse response, HttpSession session, @PathVariable("shareId") String shareId,
                           @PathVariable("fileId") String fileId, @PathVariable("segmentName") String segmentName) throws Exception {
        writeVideoSegment(response, sharedFile(session, shareId, fileId), segmentName);
    }

    @RequestMapping("/cover/{shareId}/{fileId}")
    public void getCover(HttpServletResponse response, HttpSession session,
                         @PathVariable("shareId") String shareId, @PathVariable("fileId") String fileId) throws Exception {
        writeCover(response, sharedFile(session, shareId, fileId));
    }

    @RequestMapping("/createDownloadUrl/{shareId}/{fileId}")
    @GlobalInterceptor
    public ResponseVo createDownloadUrl(HttpSession session, @PathVariable("shareId") String shareId,
                                        @PathVariable("fileId") String fileId) throws BusinessException {
        requireUser(session);
        return issueDownload(sharedFile(session, shareId, fileId), Scope.SHARE, shareId);
    }

    @RequestMapping("/download/{code}")
    public void downloadSharedFile(HttpServletResponse response, HttpServletRequest request,
                                   @PathVariable("code") String code) throws Exception {
        redeemDownload(response, request, code, Scope.SHARE);
    }

    @RequestMapping("/saveShare")
    @GlobalInterceptor
    public ResponseVo saveShare(HttpSession session, String shareId, String shareFileIds, String myFolderId) throws BusinessException {
        SessionWebUserDto viewer = requireUser(session);
        FileShare share = verifiedShare(session, shareId);
        fileInfoService.saveShare(share, shareFileIds, myFolderId, viewer.getUserId());
        return getSuccessResponseVo(null);
    }

    private SessionWebUserDto requireUser(HttpSession session) throws BusinessException {
        SessionWebUserDto viewer = getUserInfoFromSession(session);
        if (viewer == null || StringTools.isEmpty(viewer.getUserId())) {
            throw new BusinessException(ResponseCodeEnum.CODE_901);
        }
        return viewer;
    }
}
