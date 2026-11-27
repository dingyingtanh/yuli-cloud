package com.ding.mapper;

import com.ding.entity.po.FileInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * @Description:Mapper
*
 * @auther: 丁颖
 * @date:2024/09/13
 */
 public interface InfoMapper<T, P> extends BaseMapper {
	/**
	 * 根据UserId查询
	*/
	T selectByUserId(@Param("userId") String userId);

	/**
	 * 根据UserId更新
	*/
	Integer updateByUserId(@Param("bean") T t, @Param("userId") String userId);

	/**
	 * 根据UserId删除
	*/
	Integer deleteByUserId(@Param("userId") String userId);

	/**
	 * 根据Email查询
	*/
	T selectByEmail(@Param("email") String email);

	/**
	 * 根据Email更新
	*/
	Integer updateByEmail(@Param("bean") T t, @Param("email") String email);

	/**
	 * 根据Email删除
	*/
	Integer deleteByEmail(@Param("email") String email);

	/**
	 * 根据QqAvatar查询
	*/
	T selectByQqAvatar(@Param("qqAvatar") String qqAvatar);

	/**
	 * 根据QqAvatar更新
	*/
	Integer updateByQqAvatar(@Param("bean") T t, @Param("qqAvatar") String qqAvatar);

	/**
	 * 根据QqAvatar删除
	*/
	Integer deleteByQqAvatar(@Param("qqAvatar") String qqAvatar);

	/**
	 * 根据NickName查询
	*/
	T selectByNickName(@Param("nickName") String nickName);

	/**
	 * 根据NickName更新
	*/
	Integer updateByNickName(@Param("bean") T t, @Param("nickName") String nickName);

	/**
	 * 根据NickName删除
	*/
	Integer deleteByNickName(@Param("nickName") String nickName);

	/**
	* 根据qqOpenId查询
	* */
	T selectByQqOpenId(@Param("qqOpenId") String qqOpenId);
	/**
	 * 根据QqOpenId更新
	 */
	Integer updateByQqOpenId(@Param("bean") T t, @Param("qqOpenId") String qqOpenId);

	/**
	 * 根据QqOpenId删除
	 */
	Integer deleteByQqOpenId(@Param("qqOpenId") String qqOpenId);
	/**
	 * 更新用户使用空间
	 * */
	Integer updateUserSpace(@Param("userId") String userId,@Param("useSpace") Long useSpace,@Param("totalSpace") Long totalSpace);

}