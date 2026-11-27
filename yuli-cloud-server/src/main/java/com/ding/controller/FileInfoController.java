package com.ding.controller;


import com.ding.annotaion.GlobalInterceptor;
import com.ding.annotaion.VerifyParam;
import com.ding.entity.dto.DownloadFileDto;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.UploadResultDto;
import com.ding.entity.vo.FileInfoVO;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.vo.ResponseVo;
import com.ding.entity.po.FileInfo;
import com.ding.entity.query.FileInfoQuery;
import com.ding.enums.FileCategoryEnums;
import com.ding.enums.FileDelFlagEnum;
import com.ding.enums.FileFolderTypeEnums;
import com.ding.enums.ResponseCodeEnum;
import com.ding.exception.BusinessException;
import com.ding.service.FileInfoService;

import com.ding.utils.CopyTools;
import com.ding.utils.StringTools;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;

/**
 * @Description:文件信息Controller
*
 * @auther: 丁颖
 * @date:2024/09/21
 */
@RestController("fileInfoController")
@RequestMapping("/file")
public class FileInfoController extends CommonFileController {

	@Resource
	private FileInfoService fileInfoService;

	/*
	* 根据条件分页查询
	* */
	@RequestMapping("/loadDataList")
 	@GlobalInterceptor
	public ResponseVo loadDataList(HttpSession session, FileInfoQuery query,String category) throws BusinessException {
		FileCategoryEnums categoryEnums = FileCategoryEnums.getByCode(category);
		if (null != categoryEnums) {
			query.setFileCategory(categoryEnums.getCategory());
		}
		SessionWebUserDto userInfoFromSession = getUserInfoFromSession(session);
		if(userInfoFromSession == null){
			return getErrorResponseVo(null);
		}

		query.setUserId(userInfoFromSession.getUserId());
		query.setOrderBy("last_update_time desc");
		query.setDleFlag(FileDelFlagEnum.USING.getFlag());

		PaginationResultVo result = fileInfoService.findListByPage(query);
		return getSuccessResponseVo(convert2PaginationVo(result, FileInfoVO.class));

	}
	/*
	* 文件上传
	* 分片上传
	* */
	@RequestMapping("/uploadFile")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo uploadFile(HttpSession session,
								 String fileId,
								 MultipartFile file,/*传的文件*/
								 @VerifyParam(required = true) String fileName,
								 @VerifyParam(required = true) String filePid,
								 @VerifyParam(required = true) String fileMd5,
								 @VerifyParam(required = true) Integer chunkIndex,/*传的是第几个分片*/
								 @VerifyParam(required = true) Integer chunks,/*总共有机个分片  前端做的分片*/
								 FileInfoVO query,String category) throws BusinessException {

		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		UploadResultDto resultDto = fileInfoService.uploadFile(webUserDto,fileId,file,fileName,filePid,fileMd5,chunkIndex,chunks);
		return getSuccessResponseVo(resultDto);
	}
	@RequestMapping("/cover/{fileId}")
	@GlobalInterceptor
	public void getCover(HttpServletResponse response, HttpSession session, @PathVariable("fileId") String fileId)
			throws BusinessException, IOException {
		writeCover(response, getPersonalFile(session, fileId));
	}

	@RequestMapping({"/getFile/{fileId}", "/ts/getVideoInfo/{fileId}"})
	@GlobalInterceptor
	public void getFile(HttpServletResponse response, HttpSession session, @PathVariable("fileId") String fileId)
			throws BusinessException, IOException {
		writePreview(response, getPersonalFile(session, fileId));
	}

	@RequestMapping({"/getFile/{fileId}/segments/{segmentName}", "/ts/getVideoInfo/{fileId}/segments/{segmentName}"})
	@GlobalInterceptor
	public void getSegment(HttpServletResponse response, HttpSession session, @PathVariable("fileId") String fileId,
			@PathVariable("segmentName") String segmentName) throws BusinessException, IOException {
		writeVideoSegment(response, getPersonalFile(session, fileId), segmentName);
	}

	private FileInfo getPersonalFile(HttpSession session, String fileId) throws BusinessException {
		SessionWebUserDto viewer = getUserInfoFromSession(session);
		if (viewer == null || StringTools.isEmpty(viewer.getUserId())) {
			throw new BusinessException(ResponseCodeEnum.CODE_901);
		}
		return findFile(viewer.getUserId(), fileId);
	}
	/*创建新目录*/
	@RequestMapping("/newFolder")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo newFolder(HttpSession session,
						   @VerifyParam(required = true) String filePid,
						   @VerifyParam(required = true) String fileName) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		FileInfo fileInfo = fileInfoService.newFolder(filePid, webUserDto.getUserId(), fileName);
		return getSuccessResponseVo(CopyTools.copy(fileInfo, FileInfoVO.class));
	}
	/*获取当前路径*/
	@RequestMapping("/getFolderInfo")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo getFolderInfo(HttpSession session,
						   @VerifyParam(required = true) String path) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		return super.getFolderInfo(path,webUserDto.getUserId());
	}
	/*文件重命名*/
	@RequestMapping("/rename")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo rename(HttpSession session,
						   @VerifyParam(required = true) String fileId,
							 @VerifyParam(required = true) String fileName) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		FileInfo fileInfo = fileInfoService.rename(fileId,webUserDto.getUserId(),fileName);
		return getSuccessResponseVo(CopyTools.copy(fileInfo, FileInfoVO.class));
	}
	/*查询所有目录*/
	@RequestMapping("/loadAllFolder")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo loadAllFolder(HttpSession session,
						   @VerifyParam(required = true) String filePid,
							String currentFileIds) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		FileInfoQuery infoQuery = new FileInfoQuery();
		infoQuery.setUserId(webUserDto.getUserId());
		infoQuery.setFilePid(filePid);
		infoQuery.setFolderType(FileFolderTypeEnums.FOLDER.getType());
		if (!StringTools.isEmpty(currentFileIds)){
			infoQuery.setExcludeFileIdArray(currentFileIds.split(","));
		}
		infoQuery.setDleFlag(FileDelFlagEnum.USING.getFlag());
		infoQuery.setOrderBy("create_time desc");
		List<FileInfo> fileInfoList = fileInfoService.findListByParam(infoQuery);
		return getSuccessResponseVo(CopyTools.copyList(fileInfoList, FileInfoVO.class));
	}
	/*修改文件目录，移动文件*/
	@RequestMapping("/changeFileFolder")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo changeFileFolder(HttpSession session,
									@VerifyParam(required = true) String fileIds,
									@VerifyParam(required = true) String filePid) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		fileInfoService.changeFileFolder(fileIds, filePid, webUserDto.getUserId());
		return getSuccessResponseVo(null);
	}
	/*创建下载链接
	* 是要校验是否登录的
	* */
	@RequestMapping("ts/createDownloadUrl/{fileId}")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo createDownloadUrl(HttpSession session,
									   @VerifyParam(required = true) @PathVariable("fileId") String fileId ) throws BusinessException {
		return issueDownload(getPersonalFile(session, fileId), DownloadFileDto.Scope.PERSONAL, null);
	}
	/*下载文件*/
	@RequestMapping("/download/{code}")
	@GlobalInterceptor(checkParams = true ,checkLogin = false)
	public void download(HttpServletResponse response, HttpServletRequest request,@VerifyParam(required = true) @PathVariable("code") String code) throws Exception {
		 redeemDownload(response, request, code, DownloadFileDto.Scope.PERSONAL);
	}
	/*删除文件*/
	@RequestMapping("/delFile")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo deFile(HttpSession session,
										@VerifyParam(required = true)  String fileIds ) throws BusinessException {
		SessionWebUserDto webUserDto = getUserInfoFromSession(session);
		fileInfoService.removeFile2RecycleBatch(webUserDto.getUserId(),fileIds);
		return getSuccessResponseVo(null);
	}
}