package com.ding.mapper;

import org.apache.ibatis.annotations.Param;


/**
 * @Description:邮箱验证码Mapper
*
 * @auther: 丁颖
 * @date:2024/09/14
 */
 public interface CodeMapper<T, P> extends BaseMapper {
	/**
	 * 根据EmailAndCode查询
	*/
	T selectByEmailAndCode(@Param("email") String email, @Param("code") String code);

	/**
	 * 根据EmailAndCode更新
	*/
	Integer updateByEmailAndCode(@Param("bean") T t, @Param("email") String email, @Param("code") String code);

	/**
	 * 根据EmailAndCode删除
	*/
	Integer deleteByEmailAndCode(@Param("email") String email, @Param("code") String code);
/*	将之前的验证码值为无效*/
	void disableEmailCode(@Param("email") String email);
}