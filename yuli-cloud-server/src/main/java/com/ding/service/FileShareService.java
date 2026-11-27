package com.ding.service;

import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileShareQuery;
import com.ding.exception.BusinessException;

import java.util.List;
/**
 * @Description:Service
*
 * @auther: 丁颖
 * @date:2024/09/26
 */
public interface FileShareService{

	/**
	 * 根据条件查询列表
	*/
	List<FileShare> findListByParam(FileShareQuery query);

	/**
	 * 根据条件查询数量
	*/
	Integer findCountByParam(FileShareQuery query);

	/**
	 * 分页查询
	*/
	PaginationResultVo<FileShare> findListByPage(FileShareQuery query);

	/**
	 * 新增
	*/
	Integer add(FileShare bean);

	/**
	 * 批量新增
	*/
	Integer addBatch(List<FileShare> listBean);

	/**
	 * 批量新增或修改
	*/
	Integer addOrUpdateBatch(List<FileShare> listBean);

	/**
	 * 根据ShareId查询
	*/
	FileShare getFileShareByShareId(String shareId);

	/**
	 * 根据ShareId更新
	*/
	Integer updateFileShareByShareId(FileShare bean, String shareId);

	/**
	 * 根据ShareId删除
	*/
	Integer deleteFileShareByShareId(String shareId);

	/*分享文件*/
	void savaShare(FileShare fileShare) throws BusinessException;
	/*取消分享*/
	void deleteFileShareBatch(String[] shareIdArray,String userId) throws BusinessException;
	/*校验分享码*/
	SessionShareDto checkShareCode(String shareId ,String code) throws BusinessException;
}