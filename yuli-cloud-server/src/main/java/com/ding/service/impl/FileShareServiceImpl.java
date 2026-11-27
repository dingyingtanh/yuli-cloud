package com.ding.service.impl;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionShareDto;
import com.ding.entity.query.SimplePage;
import com.ding.enums.PageSize;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.FileShare;
import com.ding.entity.query.FileShareQuery;
import com.ding.enums.ResponseCodeEnum;
import com.ding.enums.ShareValidTypeEnums;
import com.ding.exception.BusinessException;
import com.ding.service.ShareAccessService;
import com.ding.mapper.FileShareMapper;
import com.ding.service.FileShareService;
import com.ding.utils.DateUtils;
import com.ding.utils.StringTools;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * @Description:Service
*
 * @auther: 丁颖
 * @date:2024/09/26
 */
@Service("fileShareService")
public class FileShareServiceImpl implements FileShareService {

	@Resource
	private FileShareMapper<FileShare,FileShareQuery> fileShareMapper;
	@Resource
	private ShareAccessService shareAccess;

	/**
	 * 根据条件查询列表
	*/
	public List<FileShare> findListByParam(FileShareQuery query){
		if (query.getSimplePage() != null && query.getSimplePage().getStart() < 0) {
			query.getSimplePage().setStart(0);
		}
		return this.fileShareMapper.selectList(query);
	}

	/**
	 * 根据条件查询数量
	*/
	public Integer findCountByParam(FileShareQuery query){
		return this.fileShareMapper.selectCount(query);
	}

	/**
	 * 分页查询
	*/
	public PaginationResultVo<FileShare> findListByPage(FileShareQuery query) {
		Integer count = this.findCountByParam(query);
		Integer pageSize = query.getPageSize() == null ? PageSize.SIZE15.getSize() : query.getPageSize();
		SimplePage page = new SimplePage(query.getPageNo(),count,pageSize);
		query.setSimplePage(page);
		List<FileShare> list = this.findListByParam(query);
		PaginationResultVo<FileShare> result = new PaginationResultVo(count, page.getPageSize(), page.getPageNo(), page.getPageTotal(), list);
		return result;
	}

	/**
	 * 新增
	*/
	public Integer add(FileShare bean){
		return this.fileShareMapper.insert(bean);
	}

	/**
	 * 批量新增
	*/
	public Integer addBatch(List<FileShare> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.fileShareMapper.insertBatch(listBean);
	}

	/**
	 * 批量新增或修改
	*/
	public Integer addOrUpdateBatch(List<FileShare> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.fileShareMapper.insertOrUpdateBatch(listBean);
	}

	/**
	 * 根据ShareId查询
	*/
	public FileShare getFileShareByShareId(String shareId) {
		return this.fileShareMapper.selectByShareId(shareId);
	}

	/**
	 * 根据ShareId更新
	*/
	public Integer updateFileShareByShareId(FileShare bean, String shareId) {
		return this.fileShareMapper.updateByShareId(bean,shareId);
	}

	/**
	 * 根据ShareId删除
	*/
	public Integer deleteFileShareByShareId(String shareId) {
		return this.fileShareMapper.deleteByShareId(shareId);
	}
	/*分享文件*/
	@Override
	public void savaShare(FileShare fileShare) throws BusinessException {
		ShareValidTypeEnums typeEnums = ShareValidTypeEnums.getByType(fileShare.getValidType());
		if (typeEnums == null){
			throw new BusinessException(ResponseCodeEnum.CODE_600);
		}
		if (ShareValidTypeEnums.FOREVER !=typeEnums){
			fileShare.setExpireTime(DateUtils.getDate(typeEnums.getDays()));
		}
		Date date = new Date();
		fileShare.setShareTime(date);
		if (StringTools.isEmpty(fileShare.getCode())){
			fileShare.setCode(StringTools.getRandomNumber(Constants.LENGTH_5));
		}
		fileShare.setShareId(StringTools.getRandomNumber(Constants.LENGTH_20));
		this.fileShareMapper.insert(fileShare);
	}
	/*取消分享*/
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void deleteFileShareBatch(String[] shareIdArray, String userId) throws BusinessException {
		Integer count = this.fileShareMapper.deleteFileShareBatch(shareIdArray,userId);
		if (count != shareIdArray.length){
			throw new BusinessException(ResponseCodeEnum.CODE_600);
		}
	}
	/*校验分享码*/
	@Override
	public SessionShareDto checkShareCode(String shareId, String code) throws BusinessException {
		FileShare fileShare = shareAccess.requireActiveShare(shareId);
		if (StringTools.isEmpty(code) || !code.equals(fileShare.getCode())){
			throw new BusinessException("分享码错误");
		}
		/*更浏览次数*/
		this.fileShareMapper.updateShareShowCount(shareId);
		SessionShareDto sessionShareDto = new SessionShareDto();
		sessionShareDto.setShareId(shareId);
		sessionShareDto.setFileId(fileShare.getFileId());
		sessionShareDto.setShareUserId(fileShare.getUserId());
		sessionShareDto.setExpireTime(fileShare.getExpireTime());
		return sessionShareDto;
	}
}
