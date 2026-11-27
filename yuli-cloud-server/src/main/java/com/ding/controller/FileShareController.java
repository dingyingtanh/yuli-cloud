package com.ding.controller;


import com.ding.annotaion.GlobalInterceptor;
import com.ding.annotaion.VerifyParam;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.vo.ResponseVo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileShareQuery;
import com.ding.exception.BusinessException;
import com.ding.service.FileShareService;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import javax.annotation.Resource;
import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * @Description:Controller
*
 * @auther: 丁颖
 * @date:2024/09/26
 */
@RestController
@RequestMapping("/share")
public class FileShareController extends ABaseController {

	@Resource
	private FileShareService fileShareService;
//	获取分享文件列表
	@RequestMapping("/loadShareList")
	@GlobalInterceptor
	public ResponseVo loadShareList(HttpSession session,  FileShareQuery query) {
		query.setOrderBy("share_time desc");
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		query.setUserId(webUserDto.getUserId());
		query.setQueryFileName(true);
		PaginationResultVo resultVo = fileShareService.findListByPage(query);
		return getSuccessResponseVo(resultVo);
	}
	/*分享文件*/
	@RequestMapping("/shareFile")
	@GlobalInterceptor
	public ResponseVo shareFile(HttpSession session,
								@VerifyParam(required = true)String fileId,
								@VerifyParam(required = true)Integer validType,
								String coder) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		FileShare fileShare = new FileShare();
		fileShare.setCode(coder);
		fileShare.setFileId(fileId);
		fileShare.setUserId(webUserDto.getUserId());
		fileShare.setValidType(validType);
		fileShareService.savaShare(fileShare);
		return getSuccessResponseVo(fileShare);
	}
	/*取消分享*/
	@RequestMapping("/cancelShare")
	@GlobalInterceptor
	public ResponseVo cancelShare(HttpSession session,
								@VerifyParam(required = true)String shareIds) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		fileShareService.deleteFileShareBatch(shareIds.split(","), webUserDto.getUserId());
		return getSuccessResponseVo(null);
	}

}