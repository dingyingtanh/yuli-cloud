package com.ding.service;

import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.UploadResultDto;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileInfoQuery;
import com.ding.exception.BusinessException;
import org.apache.ibatis.annotations.Param;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;
/**
 * @Description:文件信息Service
*
 * @auther: 丁颖
 * @date:2024/09/21
 */
public interface FileInfoService{

	/**
	 * 根据条件查询列表
	*/
	List<FileInfo> findListByParam(FileInfoQuery query);

	/**
	 * 根据条件查询数量
	*/
	Integer findCountByParam(FileInfoQuery query);

	/**
	 * 分页查询
	*/
	PaginationResultVo<FileInfo> findListByPage(FileInfoQuery query);

	/**
	 * 新增
	*/
	Integer add(FileInfo bean);

	/**
	 * 批量新增
	*/
	Integer addBatch(List<FileInfo> listBean);

	/**
	 * 批量新增或修改
	*/
	Integer addOrUpdateBatch(List<FileInfo> listBean);

	/**
	 * 根据FileIdAndUserId查询
	*/
	FileInfo getFileInfoByFileIdAndUserId(String fileId, String userId);

	/**
	 * 根据FileIdAndUserId更新
	*/
	Integer updateFileInfoByFileIdAndUserId(FileInfo bean, String fileId, String userId);

	/**
	 * 根据FileIdAndUserId删除
	*/
	Integer deleteFileInfoByFileIdAndUserId(String fileId, String userId);
	/*
	* 文件上传
	* */
	UploadResultDto uploadFile(SessionWebUserDto webUserDto, String fileId, MultipartFile file
			, String fileName, String filePid , String fileMd5, Integer chunkIndex, Integer chunks) throws BusinessException;
	/*获取当前路径*/
	FileInfo  newFolder(String filePid,String userId,String folderName) throws BusinessException;
	/*文件重命名*/
	FileInfo rename(String fileId,String userId,String fileName) throws BusinessException;
	/*修改文件目录，移动文件*/
	void changeFileFolder(String fileIds,String filePid,String userId) throws BusinessException;
	/*删除文件*/
	void removeFile2RecycleBatch(String userId,String fileIds);

	/*还原回收站数据*/
	void recoverFileBatch(String userId,String fileIds);

	/*彻底删除*/
	void delFileBatch(String userId,String fileIds,Boolean adminOp );
	/** 将有效分享内的文件复制到当前用户有权写入的目录。 */
	void saveShare(FileShare share, String shareFileIds, String myFolderId, String currentUserId) throws BusinessException;
}
