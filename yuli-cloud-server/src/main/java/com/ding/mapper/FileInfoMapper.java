package com.ding.mapper;

import com.ding.entity.po.FileInfo;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * @Description:文件信息Mapper
*
 * @auther: 丁颖
 * @date:2024/09/21
 */
 public interface FileInfoMapper<T, P> extends BaseMapper {
	/**
	 * 根据FileIdAndUserId查询
	*/
	T   selectByFileIdAndUserId(@Param("fileId") String fileId, @Param("userId") String userId);

	/**
	 * 根据FileIdAndUserId更新
	*/
	Integer updateByFileIdAndUserId(@Param("bean") T t, @Param("fileId") String fileId, @Param("userId") String userId);

	/**
	 * 根据FileIdAndUserId删除
	*/
	Integer deleteByFileIdAndUserId(@Param("fileId") String fileId, @Param("userId") String userId);
	/*
	*根据userId查询file_size文件大小总和
	* */
	Long selectUseSpace(@Param("userId") String userId);
	/*乐观锁 oldStatus老状态*/
	void updateFileStatusWithOldStatus(@Param("fileId") String fileId, @Param("userId") String userId,@Param("bean") T t,@Param("oldStatus") Integer oldStatus);
	/*批量跟新数据让文件到回收站*/
	void updateFileDelFlagBatch(
			@Param("bean") FileInfo fileInfo,
			@Param("userId")String userId,
			@Param("filePidList") List<String> filePidList,
			@Param("fileIdList")List<String> fileIdList,
			@Param("oldDelFlag")Integer oldDelFlag);
	/*彻底删除*/
	void delFileBatch(@Param("userId") String userId,
					  @Param("filePidList")List<String> filePidList,
					  @Param("fileIdList")List<String> fileIdList,
					  @Param("oldDelFlag")Integer oldDelFlag);
	//禁用用户并把相关文件删除
	void deleteFileByUserId(@Param("userId") String userId);
}