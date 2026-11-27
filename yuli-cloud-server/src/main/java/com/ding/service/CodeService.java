package com.ding.service;

import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.Code;
import com.ding.entity.query.CodeQuery;
import com.ding.exception.BusinessException;

import java.util.List;
/**
 * @Description:邮箱验证码Service
*
 * @auther: 丁颖
 * @date:2024/09/14
 */
public interface CodeService{

	/**
	 * 根据条件查询列表
	*/
	List<Code> findListByParam(CodeQuery query);

	/**
	 * 根据条件查询数量
	*/
	Integer findCountByParam(CodeQuery query);

	/**
	 * 分页查询
	*/
	PaginationResultVo<Code> findListByPage(CodeQuery query);

	/**
	 * 新增
	*/
	Integer add(Code bean);

	/**
	 * 批量新增
	*/
	Integer addBatch(List<Code> listBean);

	/**
	 * 批量新增或修改
	*/
	Integer addOrUpdateBatch(List<Code> listBean);

	/**
	 * 根据EmailAndCode查询
	*/
	Code getCodeByEmailAndCode(String email, String code);

	/**
	 * 根据EmailAndCode更新
	*/
	Integer updateCodeByEmailAndCode(Code bean, String email, String code);

	/**
	 * 根据EmailAndCode删除
	*/
	Integer deleteCodeByEmailAndCode(String email, String code);
	/*
	*发送邮箱验证码
	* */
	void sendCode(String email, Integer type) throws BusinessException;
	/*
	* 校验发送邮箱验证码
	* */
	void checkCode(String email, String code)throws BusinessException;
}