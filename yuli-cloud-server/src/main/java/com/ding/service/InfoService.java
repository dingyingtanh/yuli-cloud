package com.ding.service;

import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.Info;
import com.ding.entity.query.InfoQuery;
import com.ding.exception.BusinessException;
import org.apache.ibatis.annotations.Param;

import java.util.List;
/**
 * @Description:Service
*
 * @auther: 丁颖
 * @date:2024/09/13
 */
public interface InfoService{

	/**
	 * 根据条件查询列表
	*/
	List<Info> findListByParam(InfoQuery query);

	/**
	 * 根据条件查询数量
	*/
	Integer findCountByParam(InfoQuery query);

	/**
	 * 分页查询
	*/
	PaginationResultVo<Info> findListByPage(InfoQuery query);

	/**
	 * 新增
	*/
	Integer add(Info bean);

	/**
	 * 批量新增
	*/
	Integer addBatch(List<Info> listBean);

	/**
	 * 批量新增或修改
	*/
	Integer addOrUpdateBatch(List<Info> listBean);

	/**
	 * 根据UserId查询
	*/
	Info getInfoByUserId(String userId);

	/**
	 * 根据UserId更新
	*/
	Integer updateInfoByUserId(Info bean, String userId);

	/**
	 * 根据UserId删除
	*/
	Integer deleteInfoByUserId(String userId);

	/**
	 * 根据Email查询
	*/
	Info getInfoByEmail(String email);

	/**
	 * 根据Email更新
	*/
	Integer updateInfoByEmail(Info bean, String email);

	/**
	 * 根据Email删除
	*/
	Integer deleteInfoByEmail(String email);

	/**
	 * 根据QqAvatar查询
	*/
	Info getInfoByQqAvatar(String qqAvatar);

	/**
	 * 根据QqAvatar更新
	*/
	Integer updateInfoByQqAvatar(Info bean, String qqAvatar);

	/**
	 * 根据QqAvatar删除
	*/
	Integer deleteInfoByQqAvatar(String qqAvatar);

	/**
	 * 根据NickName查询
	*/
	Info getInfoByNickName(String nickName);

	/**
	 * 根据NickName更新
	*/
	Integer updateInfoByNickName(Info bean, String nickName);

	/**
	 * 根据NickName删除
	*/
	Integer deleteInfoByNickName(String nickName);

	/*
	* 注册用户
	* */
	void register(String email, String nickName,String password,String emailCode ) throws BusinessException;
	/*
	* 登录用户
	* */
	SessionWebUserDto login(String email, String password) throws BusinessException;
	/*
	* 用户忘记密码找回
	* */
	void resetPwd(String email,String password,String emailCode) throws BusinessException;
	/*
	* qq登录返回数据
	* */
	SessionWebUserDto qqLogin(String code) throws BusinessException;
	/*修改用户状态*/
	void updateUserStatus(String userId, Integer status) throws BusinessException;
	/*修改用户空间*/
	void changeUserSpace(String userId, Integer changeSpace) throws BusinessException;
}