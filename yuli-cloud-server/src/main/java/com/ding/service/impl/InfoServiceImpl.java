package com.ding.service.impl;

import com.ding.componet.RedisComponent;
import com.ding.entity.config.AppConfig;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.QQInfoDto;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.SysSettingsDto;
import com.ding.entity.dto.UserSpaceDto;
import com.ding.entity.po.FileInfo;
import com.ding.entity.query.FileInfoQuery;
import com.ding.entity.query.SimplePage;
import com.ding.enums.PageSize;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.Info;
import com.ding.entity.query.InfoQuery;
import com.ding.enums.UserStatusEnum;
import com.ding.exception.BusinessException;
import com.ding.mapper.FileInfoMapper;
import com.ding.mapper.InfoMapper;
import com.ding.service.CodeService;
import com.ding.service.FileInfoService;
import com.ding.service.InfoService;
import com.ding.utils.JsonUtils;
import com.ding.utils.OKHttUtils;
import com.ding.utils.StringTools;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.security.auth.message.callback.PrivateKeyCallback;
import java.net.URLEncoder;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @Description:Service
*
 * @auther: 丁颖
 * @date:2024/09/13
 */
@Service("infoService")
public class InfoServiceImpl implements InfoService {
	private static final Logger logger = LoggerFactory.getLogger(InfoServiceImpl.class);
	@Resource
	private InfoMapper<Info,InfoQuery> infoMapper;
	@Resource
	private CodeService codeService;
	@Resource
	private RedisComponent redisComponent;
	@Resource
	private AppConfig appConfig;
	@Resource
    private FileInfoMapper<FileInfo, FileInfoQuery> fileInfoMapper;

	/**
	 * 根据条件查询列表
	*/
	public List<Info> findListByParam(InfoQuery query){
		if (query.getSimplePage() != null && query.getSimplePage().getStart() < 0) {
			query.getSimplePage().setStart(0);
		}
		return this.infoMapper.selectList(query);
	}

	/**
	 * 根据条件查询数量
	*/
	public Integer findCountByParam(InfoQuery query){
		return this.infoMapper.selectCount(query);
	}

	/**
	 * 分页查询
	*/
	public PaginationResultVo<Info> findListByPage(InfoQuery query) {
		Integer count = this.findCountByParam(query);
		Integer pageSize = query.getPageSize() == null ? PageSize.SIZE15.getSize() : query.getPageSize();
		SimplePage page = new SimplePage(query.getPageNo(),count,pageSize);
		query.setSimplePage(page);
		List<Info> list = this.findListByParam(query);
		PaginationResultVo<Info> result = new PaginationResultVo(count, page.getPageSize(), page.getPageNo(), page.getPageTotal(), list);
		return result;
	}

	/**
	 * 新增
	*/
	public Integer add(Info bean){
		return this.infoMapper.insert(bean);
	}

	/**
	 * 批量新增
	*/
	public Integer addBatch(List<Info> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.infoMapper.insertBatch(listBean);
	}

	/**
	 * 批量新增或修改
	*/
	public Integer addOrUpdateBatch(List<Info> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.infoMapper.insertOrUpdateBatch(listBean);
	}

	/**
	 * 根据UserId查询
	*/
	public Info getInfoByUserId(String userId) {
		return this.infoMapper.selectByUserId(userId);
	}

	/**
	 * 根据UserId更新
	*/
	public Integer updateInfoByUserId(Info bean, String userId) {
		return this.infoMapper.updateByUserId(bean,userId);
	}

	/**
	 * 根据UserId删除
	*/
	public Integer deleteInfoByUserId(String userId) {
		return this.infoMapper.deleteByUserId(userId);
	}

	/**
	 * 根据Email查询
	*/
	public Info getInfoByEmail(String email) {
		return this.infoMapper.selectByEmail(email);
	}

	/**
	 * 根据Email更新
	*/
	public Integer updateInfoByEmail(Info bean, String email) {
		return this.infoMapper.updateByEmail(bean,email);
	}

	/**
	 * 根据Email删除
	*/
	public Integer deleteInfoByEmail(String email) {
		return this.infoMapper.deleteByEmail(email);
	}

	/**
	 * 根据QqAvatar查询
	*/
	public Info getInfoByQqAvatar(String qqAvatar) {
		return this.infoMapper.selectByQqAvatar(qqAvatar);
	}

	/**
	 * 根据QqAvatar更新
	*/
	public Integer updateInfoByQqAvatar(Info bean, String qqAvatar) {
		return this.infoMapper.updateByQqAvatar(bean,qqAvatar);
	}

	/**
	 * 根据QqAvatar删除
	*/
	public Integer deleteInfoByQqAvatar(String qqAvatar) {
		return this.infoMapper.deleteByQqAvatar(qqAvatar);
	}

	/**
	 * 根据NickName查询
	*/
	public Info getInfoByNickName(String nickName) {
		return this.infoMapper.selectByNickName(nickName);
	}

	/**
	 * 根据NickName更新
	*/
	public Integer updateInfoByNickName(Info bean, String nickName) {
		return this.infoMapper.updateByNickName(bean,nickName);
	}

	/**
	 * 根据NickName删除
	*/
	public Integer deleteInfoByNickName(String nickName) {
		return this.infoMapper.deleteByNickName(nickName);
	}
	/*
	 * 注册用户
	 * */
	@Override
	@Transactional(rollbackFor = Exception.class)
	/*
	* 防止验证码ok，下面的添加失败 导致验证能，所有要添加到通一个事务里面
	* */
	public void register(String email, String nickName, String password, String emailCode) throws BusinessException {
		Info info = this.infoMapper.selectByEmail(email);
		if ( null != info) {
			throw new BusinessException("邮箱账号已存在");
		}
		Info infoNameUser = this.infoMapper.selectByNickName(nickName);
		if (  null != infoNameUser) {
			throw new BusinessException("昵称号已存在");
		}
		//校验邮箱验证码
		codeService.checkCode(email,emailCode);
		String userId = StringTools.getRandomNumber(Constants.LENGTH_10);
		info = new Info();
		info.setUserId(userId);
		info.setEmail(email);
		info.setNickName(nickName);
		info.setPassword(StringTools.encodeByMd5(password));
		info.setJoinTime( new Date());
		info.setStatus(UserStatusEnum.ENABLE.getStatus());
		info.setUseSpace(0L);
		SysSettingsDto sysSettingsDto = redisComponent.getSysSettingDto();
		info.setTotalSpace(sysSettingsDto.getUserInitUseSpace()*Constants.MB);
		this.infoMapper.insert(info);
	}
/*
* 登录
* */
	@Override
	public SessionWebUserDto login(String email, String password) throws BusinessException {
		Info info = this.infoMapper.selectByEmail(email);
		if (null == info || !info.getPassword().equals(password)) {
			throw new BusinessException("账号或密码错误");
		}
		if (!UserStatusEnum.ENABLE.getStatus().equals(info.getStatus())){
			throw new BusinessException("账号已禁用");
		}
		Info newinfo = new Info();
		newinfo.setLastLoginTime(new Date());
		newinfo.setStatus(UserStatusEnum.ENABLE.getStatus());
		this.infoMapper.updateByUserId(newinfo,info.getUserId());
		SessionWebUserDto sessionWebUserDto = new SessionWebUserDto();
		sessionWebUserDto.setNickName(info.getNickName());
		sessionWebUserDto.setUserId(info.getUserId());
		if (ArrayUtils.contains(appConfig.getAdminEmails().split(","), email)){
				sessionWebUserDto.setIsAdmin(true) ;
		}else {
			sessionWebUserDto.setIsAdmin(false);
			System.out.println(sessionWebUserDto.getIsAdmin());
		}
//		用户空间
		UserSpaceDto userSpaceDto = new UserSpaceDto();
		//这里要根据文件表数据
		// 查询当前用户已经上传文件大小
		Long userSpace = fileInfoMapper.selectUseSpace(info.getUserId());
		userSpaceDto.setUserSpace(userSpace);
		userSpaceDto.setTotalSpace(info.getTotalSpace());
		redisComponent.saveUserSpaceDto(info.getUserId(),userSpaceDto);
		return sessionWebUserDto;
	}
	/*
	 * 用户忘记密码找回
	 * */
	@Transactional(rollbackFor = Exception.class)
	@Override
	public void resetPwd(String email, String password, String emailCode) throws BusinessException {
		Info info = infoMapper.selectByEmail(email);
		if (info == null){
			throw new BusinessException("邮箱不存在");
		}
		codeService.checkCode(email,emailCode);
		Info userInfo = this.infoMapper.selectByEmail(email);
		userInfo.setPassword(StringTools.encodeByMd5(password));
		this.infoMapper.updateByEmail(userInfo,email);
	}
	/*
	 * qq登录返回数据
	 * */
	@Override
	public SessionWebUserDto qqLogin(String code) throws BusinessException {
		//第一步 通过回调code 获取accessToken
		String accessToken =getQQAccessToken(code);
		//第二步 获取qq openId
		String openId = getQQOpenId(accessToken);
		Info info = this.infoMapper.selectByQqOpenId(openId);
		String avatar = null;
		if (null == info){
			//自动注册

			//第三步 获取用户的qq基本信息
			QQInfoDto qqInfoDto = getQQUserInfo(accessToken,openId);
			info = new Info();
			String nikName = qqInfoDto.getNickname();
			nikName = nikName.length()>Constants.LENGTH_20?nikName.substring(0,Constants.LENGTH_20):nikName;
			avatar = StringTools.isEmpty(qqInfoDto.getFigureurl_gg_2())?qqInfoDto.getFigureurl_gg_1():qqInfoDto.getFigureurl_gg_2();
			Date curDate = new Date();
			info.setQqOpenId(openId);
			info.setJoinTime(curDate);
			info.setNickName(nikName);
			info.setUserId(StringTools.getRandomNumber(Constants.LENGTH_10));
			info.setLastLoginTime(curDate);
			info.setTotalSpace(redisComponent.getSysSettingDto().getUserInitUseSpace()*Constants.MB);
			this.infoMapper.insert(info);
			info = infoMapper.selectByQqOpenId(openId);
		}else {
			Info userInfo = new Info();
			userInfo.setLastLoginTime(new Date());
			avatar = userInfo.getQqAvatar();
			this.infoMapper.updateByQqOpenId(userInfo,openId);
		}
		SessionWebUserDto sessionWebUserDto = new SessionWebUserDto();
		sessionWebUserDto.setAvatar(avatar);
		sessionWebUserDto.setNickName(info.getNickName());
		sessionWebUserDto.setUserId(info.getUserId());
		if (ArrayUtils.contains(appConfig.getAdminEmails().split(","), info.getEmail()==null?"":info.getEmail())){
			sessionWebUserDto.setIsAdmin(true);
		}else {
			sessionWebUserDto.setIsAdmin(false);
		}
		UserSpaceDto userSpaceDto = new UserSpaceDto();
		Long userSpace = fileInfoMapper.selectUseSpace(info.getUserId());
		userSpaceDto.setUserSpace(userSpace);
		userSpaceDto.setTotalSpace(info.getTotalSpace());
		redisComponent.saveUserSpaceDto(info.getUserId(),userSpaceDto);
		return sessionWebUserDto;
	}
	private String getQQAccessToken(String code) throws BusinessException {
		/*
		* 返回结果是字符串 access_token =*&expires_in=7776000&refresh_token =* 返回错误 callback({UcWebConstants.VIEW_OBJ_RESULT_KEY:111,error_description:"error msg"})
		* https://graph.qq.com/oauth2.0/authorize?response_type=code&client_id=%s&redirect_uri=%s&state=%s
		* */
		String accessToken = null;
		String url = null;
		try {
			url = String.format(appConfig.getQqUrlAuthorization(),appConfig.getQqAppId(),appConfig.getQqAppKey(),code,
					URLEncoder.encode(appConfig.getQqUrlRedirect()),"UTF-8");
		} catch (Exception e) {
			logger.error("encoder失败");
		}
		String tokenResult = OKHttUtils.getRequest(url);
		if (tokenResult == null || tokenResult.indexOf(Constants.VIEW_OBJ_RESULT_KEY)!=-1){
			logger.error("获取qqToken失败:{}",tokenResult);
			throw  new BusinessException("获取qqToken失败");
		}
		String[] params =tokenResult.split("&");
		if (params != null && params.length > 0){
			for (String param : params) {
				if (param.indexOf("access_token")!=-1){
					accessToken = param.split("=")[1];
					break;
				}
			}
		}
		return accessToken;
	}
	private String getQQOpenId(String accessToken) throws BusinessException {
		//获取openId
		String url =String.format(appConfig.getQqUrlOpenid(),accessToken);
		String openidResult = OKHttUtils.getRequest(url);
		String tmpJson = this.getQQResp(openidResult);
		if (tmpJson == null){
			logger.error("调qq接口获取openId失败:tmpJson{}",tmpJson);
			throw new BusinessException("调qq接口获取openId失败");
		}
		Map jsonData = JsonUtils.convertJson2Obj(tmpJson,Map.class);
		if (jsonData == null || jsonData.containsKey(Constants.VIEW_OBJ_RESULT_KEY)){
			logger.error("调qq接口获取openID失败:{}",jsonData);
			throw  new BusinessException("调qq接口获取openID失败");
		}
		return String.valueOf(jsonData.get("openid"));
	}

	private String getQQResp(String result) {
		if (StringUtils.isNotBlank(result)) {
			int index = result.indexOf("callback");
			if (index != -1) {
				int start = result.indexOf("(");
				int end = result.indexOf(")");
				String jsonStr = result.substring(start + 1, end-1);
				return jsonStr;
			}
		}
		return null;
	}
	private QQInfoDto getQQUserInfo(String accessToken, String qqOpenId) throws BusinessException{
		String url = String.format(appConfig.getQqUrlUserInfo(), accessToken , appConfig.getQqAppId(),qqOpenId);
		String response = OKHttUtils.getRequest(url);
		if (StringUtils.isNotBlank(response)) {
			QQInfoDto qqInfoDto = JsonUtils.convertJson2Obj(response, QQInfoDto.class);
			if (qqInfoDto.getRet() != 0) {
				logger.error("qqInfoDto:{}", response);
				throw new BusinessException("调qq接口获取用户信息异常");
			}
			return qqInfoDto;
		}
		throw  new BusinessException("调qq接口获取用户信息异常");
	}
	/*修改用户状态*/
	@Override
	@Transactional(rollbackFor = Exception.class)
	public void updateUserStatus(String userId, Integer status) throws BusinessException {
		Info userInfo = new Info();
		userInfo.setStatus(status);
		if (UserStatusEnum.DISABLE.getStatus().equals(status)){
			//禁用用户并把相关文件删除
			userInfo.setUseSpace(0L);
			fileInfoMapper.deleteFileByUserId(userId);
		}
		infoMapper.updateByUserId(userInfo,userId);
	}
	/*修改用户空间*/
	@Override
	public void changeUserSpace(String userId, Integer changeSpace) throws BusinessException {
		Long space = changeSpace*Constants.MB;
		infoMapper.updateUserSpace(userId,null,space);
		redisComponent.resetUserSpaceUse(userId);
	}
}