package com.ding.controller;

import com.ding.annotaion.GlobalInterceptor;
import com.ding.annotaion.VerifyParam;
import com.ding.componet.RedisComponent;
import com.ding.entity.dto.DownloadFileDto;
import com.ding.entity.dto.SysSettingsDto;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.query.InfoQuery;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.vo.ResponseVo;
import com.ding.entity.vo.UserInfoVO;
import com.ding.exception.BusinessException;
import com.ding.mapper.FileShareMapper;
import com.ding.service.FileInfoService;
import com.ding.service.InfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*管理员*/
@RestController("adminController")
@RequestMapping(value = "/admin")
@CrossOrigin()
public class AdminController extends CommonFileController {
    @Resource
    FileInfoService fileInfoService;
    @Resource
    RedisComponent redisComponent;
    @Resource
    private InfoService infoService;
    @Autowired
    private FileShareMapper fileShareMapper;

    /*获取系统设置*/
    @RequestMapping("/getSysSettings")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo getSysSettings() {
        return getSuccessResponseVo(redisComponent.getSysSettingDto());
    }
    /*保存系统设置*/
    @RequestMapping("/saveSysSettings")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo saveSysSettings(@VerifyParam(required = true) String registerEmailTitle,
                                      @VerifyParam(required = true) String registerEmailContent,
                                      @VerifyParam(required = true) Integer userInitUseSpace) {
        SysSettingsDto sysSettingsDto = new SysSettingsDto();
        sysSettingsDto.setRegisterEmailTitle(registerEmailTitle);
        sysSettingsDto.setRegisterEmailContent(registerEmailContent);
        sysSettingsDto.setUserInitUseSpace(userInitUseSpace);
        redisComponent.saveSysSettingsDto(sysSettingsDto);
        return getSuccessResponseVo(null);
    }
    /*获取用户列表*/
    @RequestMapping("/loadUserList")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo loadUserList(InfoQuery infoQuery) {
        infoQuery.setOrderBy("join_time desc");
        PaginationResultVo resultVo = infoService.findListByPage(infoQuery);
        return getSuccessResponseVo(convert2PaginationVo(resultVo, UserInfoVO.class));
    }
    /*修改用户状态启用和禁用*/
    @RequestMapping("/updateUserStatus")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo updateUserStatus(@VerifyParam(required = true) String userId,
                                       @VerifyParam(required = true) Integer status) throws BusinessException {
        infoService.updateUserStatus(userId,status);
        return getSuccessResponseVo(null);
    }
    /*修改用户空间*/
    @RequestMapping("/updateUserSpace")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo updateUserSpace(@VerifyParam(required = true) String userId,
                                       @VerifyParam(required = true) Integer changeSpace) throws BusinessException {
        infoService.changeUserSpace(userId,changeSpace);
        return getSuccessResponseVo(null);
    }
    /*获取所有文件*/
    @RequestMapping("/loadFileList")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo loadFileList(FileInfoQuery query) {
        query.setOrderBy("last_update_time desc");
        query.setQueryNickName(true);
        PaginationResultVo resultVo = fileInfoService.findListByPage(query);
        return getSuccessResponseVo(resultVo);
    }
    /*获取当前目录信息*/
    @RequestMapping("/getFolderInfo")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo getFolderInfo(HttpSession session,@VerifyParam(required = true) String path) {
        return super.getFolderInfo(path,null);
    }
    @RequestMapping("/cover/{userId}/{fileId}")
    @GlobalInterceptor(checkLogin = true, checkAdmin = true)
    public void getCover(HttpServletResponse response, @PathVariable("userId") String userId,
                         @PathVariable("fileId") String fileId) throws BusinessException, IOException {
        writeCover(response, findFile(userId, fileId));
    }

    @RequestMapping({"/getFile/{userId}/{fileId}", "/ts/getVideoInfo/{userId}/{fileId}"})
    @GlobalInterceptor(checkLogin = true, checkAdmin = true)
    public void getFile(HttpServletResponse response, @PathVariable("userId") String userId,
                        @PathVariable("fileId") String fileId) throws BusinessException, IOException {
        writePreview(response, findFile(userId, fileId));
    }

    @RequestMapping({"/getFile/{userId}/{fileId}/segments/{segmentName}",
                     "/ts/getVideoInfo/{userId}/{fileId}/segments/{segmentName}"})
    @GlobalInterceptor(checkLogin = true, checkAdmin = true)
    public void getSegment(HttpServletResponse response, @PathVariable("userId") String userId,
                           @PathVariable("fileId") String fileId, @PathVariable("segmentName") String segmentName)
            throws BusinessException, IOException {
        writeVideoSegment(response, findFile(userId, fileId), segmentName);
    }

    /*创建下载链接*/
    @RequestMapping("/createDownloadUrl/{userId}/{fileId}")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo createDownloadUrl(
                               @PathVariable("userId") String userId,
                               @PathVariable("fileId") String fileId) throws BusinessException {
      return issueDownload(findFile(userId, fileId), DownloadFileDto.Scope.ADMIN, null);
    }
    /*下载文件*/
    @RequestMapping("/download/{code}")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public void download( HttpServletResponse response,
                               HttpServletRequest request,
                         @VerifyParam(required = true) @PathVariable("code") String code) throws Exception {
       redeemDownload(response, request, code, DownloadFileDto.Scope.ADMIN);
    }
    /*删除文件*/
    @RequestMapping("/delFile")
    @GlobalInterceptor(checkLogin = true,checkAdmin = true)
    public ResponseVo delFile(String fileIdAndUserIds) throws Exception {
       String[] fileIdAndUserIdArray = fileIdAndUserIds.split(",");
       for (String fileIdAndUserId : fileIdAndUserIdArray) {
           String[] itemArray = fileIdAndUserId.split("_");
           fileInfoService.delFileBatch(itemArray[0],itemArray[1],true);
       }
       return getSuccessResponseVo(null);
    }
}
