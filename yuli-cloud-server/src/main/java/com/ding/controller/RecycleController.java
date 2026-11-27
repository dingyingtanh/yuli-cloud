package com.ding.controller;

import com.ding.annotaion.GlobalInterceptor;
import com.ding.annotaion.VerifyParam;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.vo.FileInfoVO;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.vo.ResponseVo;
import com.ding.enums.FileCategoryEnums;
import com.ding.enums.FileDelFlagEnum;
import com.ding.service.FileInfoService;
import com.ding.utils.CopyTools;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpSession;
import java.util.Date;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*回收站里的逻辑*/
@RestController("recycleController")
@RequestMapping("/recycle")
public class RecycleController extends ABaseController {
    @Resource
    private FileInfoService fileInfoService;
    /*分页条件查询*/
    @RequestMapping("/loadRecycleList")
    @GlobalInterceptor
    public ResponseVo loadRecycleList(HttpSession session, Integer pageNo, Integer pageSize) {
       FileInfoQuery fileInfoQuery = new FileInfoQuery();
       fileInfoQuery.setPageNo(pageNo);
       fileInfoQuery.setPageSize(pageSize);
       fileInfoQuery.setOrderBy("recovery_time desc");
       fileInfoQuery.setUserId(getUserInfoFromSession(session).getUserId());

       fileInfoQuery.setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
        PaginationResultVo listByPage = fileInfoService.findListByPage(fileInfoQuery);
        return getSuccessResponseVo(convert2PaginationVo(listByPage, FileInfoVO.class));
    }
    /*还原回收站数据*/
    @RequestMapping("/recoverFile")
    @GlobalInterceptor
    public ResponseVo recoverFile(HttpSession session, @VerifyParam(required = true) String fileIds) {
        SessionWebUserDto webUserDto = getUserInfoFromSession(session);
        fileInfoService.recoverFileBatch(webUserDto.getUserId(),fileIds);
        return getSuccessResponseVo(null);
    }
    /**/
    @RequestMapping("/delFile")
    @GlobalInterceptor
    public ResponseVo delFile(HttpSession session, @VerifyParam(required = true) String fileIds) {
        SessionWebUserDto webUserDto = getUserInfoFromSession(session);
        fileInfoService.delFileBatch(webUserDto.getUserId(),fileIds,false);
        return getSuccessResponseVo(null);
    }

}
