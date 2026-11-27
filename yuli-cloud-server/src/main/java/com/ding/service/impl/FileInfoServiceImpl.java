package com.ding.service.impl;

import com.ding.componet.RedisComponent;
import com.ding.entity.config.AppConfig;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.UploadResultDto;
import com.ding.entity.dto.UserSpaceDto;
import com.ding.entity.po.Info;
import com.ding.entity.query.InfoQuery;
import com.ding.entity.query.SimplePage;
import com.ding.enums.*;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.FileInfo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileInfoQuery;
import com.ding.exception.BusinessException;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.InfoMapper;
import com.ding.service.FileInfoService;
import com.ding.service.ShareAccessService;
import com.ding.utils.CopyTools;
import com.ding.utils.DateUtils;
import com.ding.utils.ProcessUtils;
import com.ding.utils.ScaleFiler;
import com.ding.utils.StringTools;
import org.apache.commons.io.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.lang.model.element.NestingKind;
import java.io.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @Description:文件信息Service
 *
 * @auther: 丁颖
 * @date:2024/09/21
 */
@Service("fileInfoService")
public class FileInfoServiceImpl implements FileInfoService {
	public static final Logger logger = LoggerFactory.getLogger(FileInfoServiceImpl.class);
	@Resource
	private FileInfoMapper<FileInfo,FileInfoQuery> fileInfoMapper;
	@Resource
	private RedisComponent redisComponent;
	@Resource
	private InfoMapper<Info, InfoQuery> infoMapper;
	@Resource
	private AppConfig appConfig;
	@Resource
	private ShareAccessService shareAccess;
	@Resource /*为了调用异步方法而创建的*/
	@Lazy  /*去除循环依赖*/
	@Qualifier("applicationTaskExecutor")
	private FileInfoServiceImpl fileInfoService;
	/**
	 * 根据条件查询列表
	 */
	public List<FileInfo> findListByParam(FileInfoQuery query){
		if (query.getSimplePage() != null && query.getSimplePage().getStart() < 0) {
			query.getSimplePage().setStart(0);
		}
		return this.fileInfoMapper.selectList(query);
	}

	/**
	 * 根据条件查询数量
	 */
	public Integer findCountByParam(FileInfoQuery query){
		return this.fileInfoMapper.selectCount(query);
	}

	/**
	 * 分页查询
	 */
	public PaginationResultVo<FileInfo> findListByPage(FileInfoQuery query) {
		Integer count = this.findCountByParam(query);
		Integer pageSize = query.getPageSize() == null ? PageSize.SIZE15.getSize() : query.getPageSize();
		SimplePage page = new SimplePage(query.getPageNo(),count,pageSize);
		query.setSimplePage(page);
		List<FileInfo> list = this.findListByParam(query);
		PaginationResultVo<FileInfo> result = new PaginationResultVo(count, page.getPageSize(), page.getPageNo(), page.getPageTotal(), list);
		return result;
	}

	/**
	 * 新增
	 */
	public Integer add(FileInfo bean){
		return this.fileInfoMapper.insert(bean);
	}

	/**
	 * 批量新增
	 */
	public Integer addBatch(List<FileInfo> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.fileInfoMapper.insertBatch(listBean);
	}

	/**
	 * 批量新增或修改
	 */
	public Integer addOrUpdateBatch(List<FileInfo> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.fileInfoMapper.insertOrUpdateBatch(listBean);
	}

	/**
	 * 根据FileIdAndUserId查询
	 */
	public FileInfo getFileInfoByFileIdAndUserId(String fileId, String userId) {
		return this.fileInfoMapper.selectByFileIdAndUserId(fileId, userId);
	}

	/**
	 * 根据FileIdAndUserId更新
	 */
	public Integer updateFileInfoByFileIdAndUserId(FileInfo bean, String fileId, String userId) {
		return this.fileInfoMapper.updateByFileIdAndUserId(bean,fileId, userId);
	}

	/**
	 * 根据FileIdAndUserId删除
	 */
	public Integer deleteFileInfoByFileIdAndUserId(String fileId, String userId) {
		return this.fileInfoMapper.deleteByFileIdAndUserId(fileId, userId);
	}
	/*
	文件上传
	* */
	@Override
	@Transactional/*添加事务保证数据更新*/
	public UploadResultDto uploadFile(SessionWebUserDto webUserDto, String fileId, MultipartFile file, String fileName, String filePid, String fileMd5, Integer chunkIndex, Integer chunks) throws BusinessException {
		UploadResultDto resultDto = new UploadResultDto();
		Boolean uploadSuccess = true;
		File tempFileFolder = null;
		try {
			if (StringTools.isEmpty(fileId)) {
				fileId = StringTools.getRandomString(Constants.LENGTH_10);
			}
			resultDto.setFileId(fileId);
			Date curDate = new Date();
			//已使用的空间
			UserSpaceDto userSpaceDto = redisComponent.getUserSpaceUse(webUserDto.getUserId());
			if (chunkIndex == 0) {
				FileInfoQuery infoQuery = new FileInfoQuery();
				infoQuery.setFileMd5(fileMd5);
				//分页查1条数据
				infoQuery.setSimplePage(new SimplePage(0, 1));
				infoQuery.setStatus(FileStatusEnum.USING.getStatus());
				List<FileInfo> dbFileList = this.fileInfoMapper.selectList(infoQuery);
				/*秒传*/
				if (!dbFileList.isEmpty()) {
					FileInfo fileInfo = dbFileList.get(0);
					if (fileInfo.getFileSize() + userSpaceDto.getUserSpace() > userSpaceDto.getTotalSpace()) {
						throw new BusinessException(ResponseCodeEnum.CODE_904);
					}
					fileInfo.setFileId(fileId);
					fileInfo.setFilePid(filePid);
					fileInfo.setUserId(webUserDto.getUserId());
					fileInfo.setCreateTime(curDate);
					fileInfo.setLastUpdateTime(curDate);
					fileInfo.setStatus(FileStatusEnum.USING.getStatus());
					fileInfo.setDleFlag(FileDelFlagEnum.USING.getFlag());
					fileInfo.setFileMd5(fileMd5);
					//文件重命名
					fileName = autoRename(filePid, fileInfo.getUserId(), fileName);
					fileInfo.setFileName(fileName);
					this.fileInfoMapper.insert(fileInfo);
					resultDto.setStatus(UploadStatusEnums.UPLOAD_SECONDS.getCode());
					//更新用户使用空间
					//如果空间不足这一步要抛异常,然后 fileInfo.setFileName(fileName);这一步要事务回滚,所有要在事务里
					updateUserSpace(webUserDto, fileInfo.getFileSize());
					return resultDto;
				}
			}
			//判断磁盘空间
			//因为是分片上传所以先把上传了的存储到Redis
			Long currentTempSize = redisComponent.getFileTempSize(webUserDto.getUserId(), fileId);
			if (file.getSize() + currentTempSize + userSpaceDto.getUserSpace() > userSpaceDto.getTotalSpace()) {
				throw new BusinessException(ResponseCodeEnum.CODE_904);
			}
			//暂存临时目录
			String tempFolderName = appConfig.getProjectFolder() + Constants.FILE_FOLDER_TEMP;
			String currentUserFolderName = webUserDto.getUserId() + fileId;

			tempFileFolder = new File(tempFolderName + currentUserFolderName);
			if (!tempFileFolder.exists()) {
				tempFileFolder.mkdirs();
			}
			File newFile = new File(tempFileFolder.getPath() + "/" + chunkIndex);
			file.transferTo(newFile);
			//保存临时文件
			if (chunkIndex < chunks - 1) {
				resultDto.setStatus(UploadStatusEnums.UPLOADING.getCode());
				redisComponent.saveFileTempSize(webUserDto.getUserId(),fileId, file.getSize());
				return resultDto;
			}
			redisComponent.saveFileTempSize(webUserDto.getUserId(), fileId, file.getSize());
			//最后一个分片上传完毕，记录数据库，异步合并分片
			//和都提到 DateUtils 类提供了 format 方法，用于格式化日期。明确指出 format 方法的第二个参数是 dateFormat，即日期格式字符串。
			//提到 DateTimePatternEnum 类定义了常用的日期时间格式模式，其中包括 YYYY_MM_DD 格式。
			String month = DateUtils.format(new Date(), DateTimePatternEnum.YYYYMM.getPattern());
			//文件后缀
			String fileSuffix = StringTools.getFileSuffix(fileName);
			//真实文件名
			String redisFileName = currentUserFolderName + fileSuffix;
			FileTypeEnums fileTypeEnums = FileTypeEnums.getFileTypeBySuffix(fileSuffix);
			//自动重名名
			fileName = autoRename(filePid, webUserDto.getUserId(), fileName);
			FileInfo fileInfo = new FileInfo();
			fileInfo.setFileId(fileId);
			fileInfo.setUserId(webUserDto.getUserId());
			fileInfo.setFileName(fileName);
			fileInfo.setFileMd5(fileMd5);
			fileInfo.setFilePath(month + "/" + redisFileName);
			fileInfo.setFilePid(filePid);
			fileInfo.setCreateTime(curDate);
			fileInfo.setLastUpdateTime(curDate);
//			文件分类
			fileInfo.setFileCategory(fileTypeEnums.getCategory().getCategory());
			fileInfo.setFileType(fileTypeEnums.getType());
			fileInfo.setStatus(FileStatusEnum.TRANSFER.getStatus());
			fileInfo.setFolderType(FileFolderTypeEnums.FILE.getType());
			fileInfo.setDleFlag(FileDelFlagEnum.USING.getFlag());
			this.fileInfoMapper.insert(fileInfo);
			Long totalSize = redisComponent.getFileTempSize(webUserDto.getUserId(), fileId);
			updateUserSpace(webUserDto, totalSize);
			resultDto.setStatus(UploadStatusEnums.UPLOAD_FINISH.getCode());
			// 还要异步处理
/*			在Spring框架中，TransactionSynchronizationManager.registerSynchronization方法用于注册事务同步器，以便在事务提交、
			回滚或完成时执行特定的操作。根据搜索结果中的，我们可以看到registerSynchronization方法的定义和用途。*/
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					/*异步方法要交给spring管理不能直接调用不然异步无效*/
					fileInfoService.transferFile(fileInfo.getFileId(), webUserDto);
				}
			});
			return resultDto;
		} catch (BusinessException e) {
			logger.error("文件上传失败", e);
			uploadSuccess = false;
			throw e;
		} catch (Exception e) {
			logger.error("文件上传失败", e);
			uploadSuccess = false;
		} finally {
			if (!uploadSuccess && tempFileFolder != null) {
				try {
					/*FileUtils.deleteDirectory(tempFileFolder); 这行代码的作用是删除指定的文件夹及其所有内容。具体来说，
					FileUtils.deleteDirectory 方法会递归地删除文件夹中的所有文件和子文件夹，直到整个文件夹被完全删除。
					是org.apache.commons.io 报下的*/
					FileUtils.deleteDirectory(tempFileFolder);
				} catch (IOException e) {
					logger.error("删除临时目录失败", e);
				}
			}
		}

		return resultDto;
	}


	/*文件重命名*/
	private String autoRename(String filePid, String userId , String fileName) {
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setFilePid(filePid);
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setDleFlag(FileDelFlagEnum.USING.getFlag());
		fileInfoQuery.setFileName(fileName);
		Integer count = this.fileInfoMapper.selectCount(fileInfoQuery);
		if (count > 0) {
			fileName =StringTools.rename(fileName);
		}
		return fileName;
	}
	//		更新Redis用户百度网盘空间大小
	private void updateUserSpace(SessionWebUserDto webUserDto,/*上传文件大小*/Long useSpace) throws BusinessException {
		Integer count = infoMapper.updateUserSpace(webUserDto.getUserId(),useSpace,null);
		if (count == 0) {
			throw  new BusinessException(ResponseCodeEnum.CODE_904);
		}

		UserSpaceDto userSpaceDto = redisComponent.getUserSpaceUse(webUserDto.getUserId());
		userSpaceDto.setUserSpace(userSpaceDto.getUserSpace()+useSpace);
		redisComponent.saveUserSpaceDto(webUserDto.getUserId(),userSpaceDto);
	}
	/*转码*/
	/*此注解为开启异步*/
	@Async
	public void transferFile(String fileId,SessionWebUserDto webUserDto) {
		Boolean transferSuccess = true;
		String targetFilePath = null;
		String cover =null;
		FileTypeEnums fileTypeEnums = null;
		FileInfo fileInfo = this.fileInfoMapper.selectByFileIdAndUserId(fileId,webUserDto.getUserId());
		try {
			if (fileInfo == null || !FileStatusEnum.TRANSFER.getStatus().equals(fileInfo.getStatus())){
				return;
			}
			//临时目录
			String tempFolderName = appConfig.getProjectFolder()+Constants.FILE_FOLDER_TEMP;
			String currentUserFolderName = webUserDto.getUserId()+fileId;
			File fileFolder = new File(tempFolderName+currentUserFolderName);

			String fileSuffix =StringTools.getFileSuffix(fileInfo.getFileName());
			String month =DateUtils.format(fileInfo.getCreateTime(),DateTimePatternEnum.YYYYMM.getPattern());
			//目标目录
			String targetFolderName = appConfig.getProjectFolder()+Constants.FILE_FOLDER_FILE;
			File targetFolder = new File(targetFolderName+"/"+month);
			if (!targetFolder.exists()){
				targetFolder.mkdirs();
			}
			//真实的文件名
			String realFileName = currentUserFolderName+fileSuffix;
			targetFilePath = targetFolder.getPath()+"/"+realFileName;

			//合并文件
			 unison(fileFolder.getPath(),targetFilePath,fileInfo.getFileName(),true);
			 //视频和音频文件的切割
			fileTypeEnums = FileTypeEnums.getFileTypeBySuffix(fileSuffix);
			if (FileTypeEnums.VIDEO==fileTypeEnums){
					cutFile4Vide(fileId,targetFilePath);
				//视频生成缩略图
				cover = month+"/"+currentUserFolderName+Constants.IMAGE_PNG_SUFFIX;
				String coverPath = targetFolderName+"/"+cover;
				ScaleFiler.createCover4Video(new File(targetFilePath),Constants.LENGTH_150,new File(coverPath));
			}else if (FileTypeEnums.IMAGE==fileTypeEnums){
				//图片生成缩略图
				cover = month+"/"+realFileName.replace(".","_.");
				String coverPath = targetFolderName+"/"+cover;
				Boolean created = ScaleFiler.createThumbnailWidthFFmpeg(new File(targetFilePath),Constants.LENGTH_150,new File(coverPath),false);
				if (!created){
					//如果失败就将原文件复制一下;
					FileUtils.copyFile(new File(targetFilePath),new File(coverPath));
				}
			}
		} catch (Exception e) {
			logger.error("文件转码失败,文件ID:{},userId:{}",fileId,webUserDto.getUserId(),e);
			transferSuccess = false;
		}finally {
				FileInfo updateInfo = new FileInfo();
//				文件大小
				updateInfo.setFileSize(new File(targetFilePath).length());
//				文件封面
				updateInfo.setFileCover(cover);
				updateInfo.setStatus(transferSuccess?FileStatusEnum.USING.getStatus() : FileStatusEnum.TRANSFER_FALL.getStatus());
				fileInfoMapper.updateFileStatusWithOldStatus(fileId,webUserDto.getUserId(),updateInfo,FileStatusEnum.TRANSFER.getStatus());
		}
	}
	//合并文件
	/*dirPath 路径 toFilePath   fileName  delSource 是否删除源文件*/
	private void unison(String dirPath,String toFilePath ,String fileName,Boolean delSource) throws BusinessException {
		File dir = new File(dirPath);
		if (!dir.exists()) {
			throw new BusinessException("目录不存在");
		}
		/*lustFiles 该方法用于列出一个目录下的所有文件和子目录。它返回一个File数组，每个元素代表目录中的一个文件或子目录。*/
		File[] fileList  = dir.listFiles();
		File targetFile = new File(toFilePath);
		/*随机访问：可以在文件的任意位置进行读取和写入操作，而不像传统的输入输出流只能顺序访问。这使得它非常适合需要对文件进行随机读写的场景，例如数据库文件、索引文件等。
		支持读写：可以同时进行文件的读取和写入操作，通过不同的构造方法可以指定文件的访问模式为只读、只写或读写。
		方法丰富：提供了一系列方法来操作文件，如seek()方法用于定位文件指针到特定位置，read()和write()方法分别用于读取和写入数据等。*/
		RandomAccessFile writeFile = null;
		try {
			writeFile = new RandomAccessFile(targetFile,"rw");
			byte[] b = new byte[1024*10];
			for (int i = 0; i < fileList.length; i++) {
				int len = -1;
				File chunkFile = new File(dirPath+"/"+i);
				RandomAccessFile readFile = null;
				try {
					readFile = new RandomAccessFile(chunkFile,"r");
					while ((len = readFile.read(b))!=-1){
						writeFile.write(b,0,len);
					}
				} catch (IOException e) {
					logger.error("合并分片失败",e);
					throw new BusinessException("合并分片失败");
				}finally {
					readFile.close();
				}
			}
		} catch (Exception e) {
			logger.error("合并文件:{}失败",fileName,e);
			throw new BusinessException("合并文件"+fileName+"出错了");
		}finally {
			if (null!=writeFile){
                try {
                    writeFile.close();
                } catch (IOException e) {
                  e.printStackTrace();
                }
            }
			if (delSource&&dir.exists()){
                try {
                    FileUtils.deleteDirectory(dir);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
		}
	}

	private void  cutFile4Vide(String fileId,String videFilePath) throws BusinessException {
		//创建同名切片目录
		File tsFolder = new File(videFilePath.substring(0, videFilePath.lastIndexOf(".")));
		if (!tsFolder.exists()) {
			tsFolder.mkdirs();
		}
//		final String CMD_TRANSFER_2TS = "D:\\ffmpeg\\bin\\ffmpeg -y -i %s -vcodec copy -acodec copy -vbsf h264_mp4toannexb %s";
//		final String CMD_CUT_TS = "D:\\ffmpeg\\bin\\ffmpeg -i %s -c copy -map 0 -f segment -segment_list %s -segment_time 30 %s/%s_%%4d.ts";
		final String CMD_TRANSFER_2TS = "ffmpeg -y -i %s -vcodec copy -acodec copy -vbsf h264_mp4toannexb %s";
		final String CMD_CUT_TS = "ffmpeg -i %s -c copy -map 0 -f segment -segment_list %s -segment_time 30 %s/%s_%%4d.ts";
		String tsPath = tsFolder+"/"+Constants.TS_NAME;
		//生成.ts文件
		String cmd = String.format(CMD_TRANSFER_2TS,videFilePath,tsPath);
		//第二个参数表是是否打印控制台数据
		ProcessUtils.executeCommand(cmd,false);

		//生成索引文件.m3u8和切片.ts
		cmd = String.format(CMD_CUT_TS, tsPath,tsFolder.getPath()+"/"+Constants.M3UB_NAME,tsFolder.getPath(),fileId);
		ProcessUtils.executeCommand(cmd,false);

		//删除index.tx
		new File(tsPath).delete();
	}
	/*创建新目录*/
	@Override
	public FileInfo newFolder(String filePid, String userId, String folderName) throws BusinessException {
		checkFileName(filePid,userId,folderName,FileFolderTypeEnums.FOLDER.getType());
		FileInfo fileInfo = new FileInfo();
		Date date = new Date();
		fileInfo.setFileId(StringTools.getRandomString(Constants.LENGTH_10));
		fileInfo.setUserId(userId);
		fileInfo.setFilePid(filePid);
		fileInfo.setFileName(folderName);
		fileInfo.setFolderType(FileFolderTypeEnums.FOLDER.getType());
		fileInfo.setCreateTime(date);
		fileInfo.setLastUpdateTime(date);
		fileInfo.setStatus(FileStatusEnum.USING.getStatus());
		fileInfo.setDleFlag(FileDelFlagEnum.USING.getFlag());
		this.fileInfoMapper.insert(fileInfo);
		return fileInfo;
	}

	/*判断通目录下文件名重复校验*/
	private void checkFileName(String filePid,String userId,String fileName,Integer folderType) throws BusinessException {
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setFilePid(filePid);
		fileInfoQuery.setFolderType(folderType);
		fileInfoQuery.setFileName(fileName);
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setDleFlag(FileDelFlagEnum.USING.getFlag());
		Integer count = this.fileInfoMapper.selectCount(fileInfoQuery);
		if (count>0){
			throw new BusinessException("此目录下已经存在同名文件，请修改名称");
		}
	}
	/*文件重命名*/
	@Override
	@Transactional(rollbackFor = Exception.class)
	public FileInfo rename(String fileId, String userId, String fileName) throws BusinessException {
		/*先从数据库查出数据*/
		FileInfo fileInfo = this.fileInfoMapper.selectByFileIdAndUserId(fileId,userId);
		if (null == fileInfo){
			throw new BusinessException("文件不存在");
		}
		String filePid = fileInfo.getFilePid();
		checkFileName(filePid,userId,fileName,fileInfo.getFolderType());
		//获取文件后缀
		if (FileFolderTypeEnums.FILE.getType().equals(fileInfo.getFolderType())){
			fileName = fileName+StringTools.getFileSuffix(fileInfo.getFileName());
		}
		Date curDate = new Date();
		FileInfo dbFileInfo = new FileInfo();
		dbFileInfo.setFileName(fileName);
		dbFileInfo.setLastUpdateTime(curDate);
		this.fileInfoMapper.updateByFileIdAndUserId(dbFileInfo, fileId, userId);

		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setFilePid(filePid);
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setFileName(fileName);
		Integer i  = this.fileInfoMapper.selectCount(fileInfoQuery);
		if (i>1){
			throw new BusinessException("文件"+fileName+"已经存在");
		}
		fileInfo.setFileName(fileName);
		fileInfo.setLastUpdateTime(curDate);
		return fileInfo;
	}

	@Override
	public void changeFileFolder(String fileIds, String filePid, String userId) throws BusinessException {
		if (fileIds.equals(filePid)){
			throw new BusinessException(ResponseCodeEnum.CODE_600);
		}
		/*判断是否在根目录*/
//		如果传入的 fileIds 不为特定的零值字符串，
//		就会对其进行解析并处理每个文件 ID；如果是零值字符串，则输出提示信息表示没有提供文件 ID。
		if (!Constants.ZERO_STR.equals(fileIds)){
			FileInfo fileInfo = this.getFileInfoByFileIdAndUserId(filePid,userId);
			if (fileInfo==null||!FileDelFlagEnum.USING.getFlag().equals(fileInfo.getDleFlag())){
				throw new BusinessException(ResponseCodeEnum.CODE_600);
			}
		}
		String[] fileIdArray = fileIds.split(",");
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setFilePid(filePid);
		fileInfoQuery.setUserId(userId);
		//查询要移动到的目录的文件是否有和移入的文件有重复名字 有就对传入的文件重命名
		List<FileInfo> dbFileList = this.findListByParam(fileInfoQuery);
		/**
		 * FileInfo::getFileName：这是一个方法引用，作为第一个参数传递给 Collectors.toMap。
		 * 它指定了如何从流中的每个 FileInfo 对象中提取键，即通过调用 FileInfo 对象的 getFileName 方法获取文件名作为键。
		 * Function.identity()：作为第二个参数，它表示如何从流中的每个元素中提取值，这里使用了 Function.identity()，
		 * 即直接将流中的每个 FileInfo 对象作为值。
		 * (data1, data2) -> data2：这是一个合并函数，用于处理当有重复键（即文件名重复）时的情况。在这个例子中，
		 * 选择了 data2，表示当出现重复文件名时，保留最后一个出现的 FileInfo 对象。
		**/
		Map<String,FileInfo> dbFileNameMap = dbFileList.stream().collect(Collectors.toMap(FileInfo::getFileName, Function.identity(),(data1,data2)->data2));

		//查询选中的文件
		fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setFileIdArray(fileIdArray);
		List<FileInfo> selectFileList = this.findListByParam(fileInfoQuery);

		//将所选文件重命名
		for (FileInfo item : selectFileList) {
			FileInfo rootFileInfo = dbFileNameMap.get(item.getFileName());
			//文件名已经存在，重命名被还原文件名
			FileInfo updateInfo = new FileInfo();
			if (rootFileInfo!=null){
				String fileName = StringTools.rename(item.getFileName());
				updateInfo.setFileName(fileName);
			}
			updateInfo.setFilePid(filePid);
			this.fileInfoMapper.updateByFileIdAndUserId(updateInfo,item.getFileId(),userId);
		}
	}
	/*删除文件*/
	@Override
	public void removeFile2RecycleBatch(String userId, String fileIds) {
		String[] fileIdArray = fileIds.split(",");
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setFileIdArray(fileIdArray);
		fileInfoQuery.setDleFlag(FileDelFlagEnum.USING.getFlag());
		List<FileInfo> dbFileList = this.findListByParam(fileInfoQuery);
		if (dbFileList.isEmpty()){
			return;
		}
		List<String> delFilePidList = new ArrayList<>();
		for (FileInfo fileInfo : dbFileList){
			findAllSubFolderFileList(delFilePidList,userId,fileInfo.getFileId(),FileDelFlagEnum.USING.getFlag());
		}
		/*删除目录下面的*/
		if (!delFilePidList.isEmpty()){
			FileInfo userFileInfo = new FileInfo();
			userFileInfo.setDleFlag(FileDelFlagEnum.DEL.getFlag());
			/*delFilePidList是当前目录下的所有的目录id也是FilePid*/
			this.fileInfoMapper.updateFileDelFlagBatch(userFileInfo,userId,delFilePidList,null,FileDelFlagEnum.USING.getFlag());
		}
		/*将选中的文件更新成回收站状态*/
		List<String> delFileIdList = Arrays.asList(fileIdArray);
		FileInfo fileInfo = new FileInfo();
		fileInfo.setRecoveryTime(new Date());
		fileInfo.setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
		this.fileInfoMapper.updateFileDelFlagBatch(fileInfo,userId,null,delFileIdList,FileDelFlagEnum.USING.getFlag());
	}
	/*
	* 递归遍历
	* */
	private void findAllSubFolderFileList(List<String> fileIdList,String userId,String fileId,Integer delFlag) {
		fileIdList.add(fileId);
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setFilePid(fileId);
		fileInfoQuery.setDleFlag(delFlag);
		fileInfoQuery.setFolderType(FileFolderTypeEnums.FOLDER.getType());
		List<FileInfo> dbFileList = this.findListByParam(fileInfoQuery);
		for (FileInfo fileInfo : dbFileList){
			findAllSubFolderFileList(fileIdList,userId,fileInfo.getFileId(),delFlag);
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	/*查询不开启事务，而修改开启事务*/
	public void recoverFileBatch(String userId, String fileIds) {
		String[] fileIdArray = fileIds.split(",");
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setFileIdArray(fileIdArray);
		fileInfoQuery.setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
		List<FileInfo> dbFileList = this.fileInfoMapper.selectList(fileInfoQuery);
		List<String> delFileSubFloderFileIdList = new ArrayList<>();
		for (FileInfo fileInfo : dbFileList) {
			if (FileFolderTypeEnums.FOLDER.getType().equals(fileInfo.getFolderType())){
				findAllSubFolderFileList(delFileSubFloderFileIdList,userId,fileInfo.getFileId(),FileDelFlagEnum.DEL.getFlag());
			}
		}
		//查询所有根目录的文件
		fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setDleFlag(FileDelFlagEnum.USING.getFlag());
		fileInfoQuery.setFilePid(Constants.ZERO_STR);
		List<FileInfo> fileInfoList = this.findListByParam(fileInfoQuery);

		Map<String,FileInfo> rootFileMap = fileInfoList.stream().collect(Collectors.toMap(FileInfo::getFileName,Function.identity(),(data1,data2)->data2));

		//查询所有所选文件，将目录下的所有删除的文件给更新为使用中
		if (!delFileSubFloderFileIdList.isEmpty()){
			FileInfo fileInfo = new FileInfo();
			fileInfo.setDleFlag(FileDelFlagEnum.USING.getFlag());
			this.fileInfoMapper.updateFileDelFlagBatch(fileInfo,userId,delFileSubFloderFileIdList,null,FileDelFlagEnum.DEL.getFlag());
		}
		//将选中的文件更新为常，且父级目录到根目录
		List<String> delFileIdList = Arrays.asList(fileIdArray);
		FileInfo fileInfo = new FileInfo();
		fileInfo.setDleFlag(FileDelFlagEnum.USING.getFlag());
		fileInfo.setFilePid(Constants.ZERO_STR);
		fileInfo.setLastUpdateTime(new Date());
		this.fileInfoMapper.updateFileDelFlagBatch(fileInfo,userId,null,delFileIdList,FileDelFlagEnum.RECYCLE.getFlag());
		//将所选文件重命名
		for(FileInfo  item: fileInfoList ){
			FileInfo rootFileInfo =rootFileMap.get(item.getFileName());
			if (rootFileInfo==null){
				String fileName = StringTools.rename(item.getFileName());
				FileInfo userFileInfo = new FileInfo();
				userFileInfo.setFileName(fileName);
				this.fileInfoMapper.updateByFileIdAndUserId(userFileInfo,item.getFileId(),userId);
			}
		}
	}

	@Override
	@Transactional(rollbackFor = Exception.class)
	public void delFileBatch(String userId, String fileIds, Boolean adminOp) {
		String[] fileIdArray = fileIds.split(",");
		FileInfoQuery fileInfoQuery = new FileInfoQuery();
		fileInfoQuery.setUserId(userId);
		fileInfoQuery.setFileIdArray(fileIdArray);
		fileInfoQuery.setDleFlag(FileDelFlagEnum.RECYCLE.getFlag());
		List<FileInfo> dbFileList = this.fileInfoMapper.selectList(fileInfoQuery);

		List<String> delFileSubFloderFileIdList = new ArrayList<>();
		//找到所选文件子目录文件id
		for (FileInfo fileInfo : dbFileList) {
			if (FileFolderTypeEnums.FOLDER.getType().equals(fileInfo.getFolderType())){
				findAllSubFolderFileList(delFileSubFloderFileIdList,userId,fileInfo.getFileId(),FileDelFlagEnum.DEL.getFlag());
			}
		}
		//删除所有文件，子目录中的文件
		if (!delFileSubFloderFileIdList.isEmpty()){
			this.fileInfoMapper.delFileBatch(userId,delFileSubFloderFileIdList,null,adminOp?null:FileDelFlagEnum.DEL.getFlag());
		}
		//删除所选文件
		this.fileInfoMapper.delFileBatch(userId,null,Arrays.asList(fileIdArray),adminOp?null:FileDelFlagEnum.RECYCLE.getFlag());
		/*更新用户可使用的空间大小*/
		Long useSpace = this.fileInfoMapper.selectUseSpace(userId);
		Info info = new Info();
		info.setUseSpace(useSpace);

		this.infoMapper.updateByUserId(info,userId);

		/*设置redis缓存*/
		UserSpaceDto userSpaceDto = new UserSpaceDto();
		userSpaceDto.setUserSpace(useSpace);
        Info info1 = this.infoMapper.selectByUserId(userId);
        userSpaceDto.setTotalSpace(info1.getTotalSpace());
		redisComponent.saveUserSpaceDto(userId,userSpaceDto);
	}
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void saveShare(FileShare share, String shareFileIds, String myFolderId, String currentUserId) throws BusinessException {
		if (StringTools.isEmpty(shareFileIds) || StringTools.isEmpty(myFolderId) || StringTools.isEmpty(currentUserId)) {
			throw new BusinessException(ResponseCodeEnum.CODE_600);
		}
		if (share.getUserId().equals(currentUserId)) {
			throw new BusinessException("不能将自己的分享转存到自己的网盘");
		}
		validateDestination(currentUserId, myFolderId);
		List<FileInfo> copies = new ArrayList<>();
		Date now = new Date();
		for (String id : new LinkedHashSet<>(Arrays.asList(shareFileIds.split(",", -1)))) {
			FileInfo source = shareAccess.requireFile(share, id);
			copyTree(source, currentUserId, myFolderId, now, copies);
		}
		fileInfoMapper.insertBatch(copies);
	}

	private void validateDestination(String userId, String folderId) throws BusinessException {
		Set<String> visited = new HashSet<>();
		while (!Constants.ZERO_STR.equals(folderId)) {
			if (StringTools.isEmpty(folderId) || !visited.add(folderId)) {
				throw new BusinessException(ResponseCodeEnum.CODE_600);
			}
			FileInfo folder = fileInfoMapper.selectByFileIdAndUserId(folderId, userId);
			if (folder == null || !FileFolderTypeEnums.FOLDER.getType().equals(folder.getFolderType())
					|| !FileDelFlagEnum.USING.getFlag().equals(folder.getDleFlag())) {
				throw new BusinessException(ResponseCodeEnum.CODE_600);
			}
			folderId = folder.getFilePid();
		}
	}

	/** 每次按已验证的父节点、分享人和有效状态查询子项，复制后仍指向同一物理文件。 */
	private void copyTree(FileInfo root, String userId, String folderId, Date now, List<FileInfo> copies) throws BusinessException {
		Deque<FileInfo> pending = new ArrayDeque<>();
		Map<String, String> copiedIds = new HashMap<>();
		pending.add(root);
		while (!pending.isEmpty()) {
			FileInfo source = pending.removeFirst();
			boolean folder = FileFolderTypeEnums.FOLDER.getType().equals(source.getFolderType());
			if (!folder && !FileFolderTypeEnums.FILE.getType().equals(source.getFolderType())) {
				throw new BusinessException(ResponseCodeEnum.CODE_902);
			}
			String newId = StringTools.getRandomNumber(Constants.LENGTH_10);
			if (copiedIds.put(source.getFileId(), newId) != null) {
				throw new BusinessException(ResponseCodeEnum.CODE_902);
			}
			FileInfo copy = CopyTools.copy(source, FileInfo.class);
			boolean topLevel = source == root;
			copy.setFileId(newId);
			copy.setUserId(userId);
			copy.setFilePid(topLevel ? folderId : copiedIds.get(source.getFilePid()));
			if (topLevel) {
				copy.setFileName(autoRename(folderId, userId, source.getFileName()));
			}
			copy.setCreateTime(now);
			copy.setLastUpdateTime(now);
			copies.add(copy);
			if (folder) {
				FileInfoQuery children = new FileInfoQuery();
				children.setUserId(source.getUserId());
				children.setFilePid(source.getFileId());
				children.setDleFlag(FileDelFlagEnum.USING.getFlag());
				pending.addAll(findListByParam(children));
			}
		}
	}
}

