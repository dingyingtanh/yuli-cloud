package com.ding.controller;


import com.ding.annotaion.GlobalInterceptor;
import com.ding.annotaion.VerifyParam;
import com.ding.componet.RedisComponent;
import com.ding.componet.RedisUtils;
import com.ding.entity.config.AppConfig;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.CreateImageCode;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.UserSpaceDto;
import com.ding.entity.vo.ResponseVo;
import com.ding.entity.po.Info;
import com.ding.enums.VerifyRegexEnum;
import com.ding.exception.BusinessException;
import com.ding.service.CodeService;
import com.ding.service.InfoService;

import com.ding.utils.StringTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

/**
 * @Description:Controller
*
 * @auther: 丁颖
 * @date:2024/09/13
 */
@RestController
public class InfoController extends ABaseController {
	private static final Logger logger = LoggerFactory.getLogger(InfoController.class);
	@Resource
	private InfoService infoService;
	@Resource
	private CodeService codeService;
	@Resource
	private AppConfig appConfig;
	@Resource
	private RedisComponent redisComponent;
    @Resource
    private RedisUtils redisUtils;

	/*
	 * 获取验证码
	 * */
	@RequestMapping("/checkCode")
	@GlobalInterceptor(checkParams = true,checkLogin = false)
	public void checkCode(HttpServletResponse response, HttpSession session, Integer type) throws IOException {
		CreateImageCode vCode = new CreateImageCode(130, 38, 5, 10);
		//设置Pragma头信息为no - cache，这是一个 HTTP 1.0 的头信息，用于控制缓存。
		//这个设置告诉客户端不要缓存当前页面（在这个场景下，确保每次请求验证码图片时都获取最新的图片）。
		response.setHeader("Pragma", "no-cache");
		//设置Cache - Control头信息为no - cache，这是 HTTP 1.1 中控制缓存的头信息，
		//与Pragma的作用类似，确保响应不被缓存。
		response.setHeader("Cache-Control", "no-cache");
		//设置Expires头信息为0，这也是一个与缓存相关的头信息。
		//它指定了响应内容的过期时间，设置为0表示立即过期，同样是为了避免缓存。
		response.setDateHeader("Expires", 0);
		//设置Expires头信息为0，这也是一个与缓存相关的头信息。
		//它指定了响应内容的过期时间，设置为0表示立即过期，同样是为了避免缓存。
		response.setContentType("image/jpeg");
		//设置响应的内容类型为image/jpeg，这告诉客户端服务器返回的是一个 JPEG 格式的图片。
		String code = vCode.getCode();
		if (type == null || type == 0) {
			session.setAttribute(Constants.CHECK_CODE_KEY, code);
		} else {
			session.setAttribute(Constants.CHECK_CODE_KEY_EMAIL, code);
		}
		vCode.write(response.getOutputStream());
	}

	/*
	 * 发送邮箱验证码
	 * */
	@RequestMapping("/sendEmailCode")
	@GlobalInterceptor(checkParams = true,checkLogin = false)
	public ResponseVo sendEmailCode(HttpSession session,
									@VerifyParam(required = true, regex = VerifyRegexEnum.EMAIL, max = 150) String email,
									@VerifyParam(required = true) String checkCode,
									@VerifyParam(required = true) Integer type) throws BusinessException {
		try {
			if (!checkCode.equalsIgnoreCase((String) session.getAttribute(Constants.CHECK_CODE_KEY_EMAIL))) {
				throw new BusinessException("图片验证码不正确");
			}
			codeService.sendCode(email, type);
			return getSuccessResponseVo(null);
		} finally {
			session.removeAttribute(Constants.CHECK_CODE_KEY_EMAIL);
		}
	}

	/*
	 * 注册
	 * */
	@RequestMapping("/register")
	@GlobalInterceptor(checkParams = true,checkLogin = false)
	public ResponseVo register(HttpSession session,
							   @VerifyParam(required = true, regex = VerifyRegexEnum.EMAIL, max = 150) String email,
							   @VerifyParam(required = true) String nickName,
							   @VerifyParam(required = true, regex = VerifyRegexEnum.PASSWORD, min = 8, max = 18) String password,
							   @VerifyParam(required = true) String checkCode,
							   @VerifyParam(required = true) String emailCode) throws BusinessException {
		try {
			if (!checkCode.equalsIgnoreCase((String) session.getAttribute(Constants.CHECK_CODE_KEY))) {
				throw new BusinessException("图片验证码不正确");
			}
			infoService.register(email, nickName, password, emailCode);
			return getSuccessResponseVo(null);
		} finally {
			session.removeAttribute(Constants.CHECK_CODE_KEY);
		}
	}

	/*
	 * 登录
	 * */
	@RequestMapping("/login")
	@GlobalInterceptor(checkParams = true,checkLogin = false)
	public ResponseVo login(HttpSession session,
							@VerifyParam(required = true) String email,
							@VerifyParam(required = true) String password,
							@VerifyParam(required = true) String checkCode) throws BusinessException {
		try {
			if (!checkCode.equalsIgnoreCase((String) session.getAttribute(Constants.CHECK_CODE_KEY))) {
				throw new BusinessException("图片验证码不正确");
			}
			System.out.println(email+password);
			SessionWebUserDto sessionWebUserDto = infoService.login(email, password);
			session.setAttribute(Constants.SESSION_KEY, sessionWebUserDto);
			return getSuccessResponseVo(sessionWebUserDto);
		} finally {
			session.removeAttribute(Constants.CHECK_CODE_KEY);
		}
	}

	/*
	 * 找回密码
	 * */
	@RequestMapping("/resetPwd")
	@GlobalInterceptor(checkParams = true,checkLogin = false)
	public ResponseVo resetPwd(HttpSession session,
							   @VerifyParam(required = true, regex = VerifyRegexEnum.EMAIL, max = 150) String email,
							   @VerifyParam(required = true, regex = VerifyRegexEnum.PASSWORD, min = 8, max = 18) String password,
							   @VerifyParam(required = true) String checkCode,
							   @VerifyParam(required = true) String emailCode) throws BusinessException {
		try {
			if (!checkCode.equalsIgnoreCase((String) session.getAttribute(Constants.CHECK_CODE_KEY))) {
				throw new BusinessException("图片验证码不正确");
			}
			infoService.resetPwd(email, password, emailCode);
			return getSuccessResponseVo(null);
		} finally {
			session.removeAttribute(Constants.CHECK_CODE_KEY);
		}
	}

	/*
	 * 读取登录用户头像
	 * */
	@RequestMapping("/getAvatar/{userId}")
	@GlobalInterceptor(checkParams = true,checkLogin = false)
	public void getAvatar(HttpServletResponse response, HttpSession session,
			@VerifyParam(required = true) @PathVariable String userId) throws IOException {
		File avatarFolder = new File(appConfig.getProjectFolder() + Constants.FILE_FOLDER_FILE + Constants.FILE_FOLDER_AVATAR_NAME);
		File avatar = new File(avatarFolder, userId + Constants.AVATAR_SUFFIX);
		if (!avatar.isFile()) {
			avatar = new File(avatarFolder, Constants.AVATAR_DEFUALT);
		}
		response.setContentType(MediaType.IMAGE_JPEG_VALUE);
		if (avatar.isFile()) {
			readFile(response, avatar.getPath());
			return;
		}
		try (InputStream image = new ClassPathResource("images/default-avatar.jpg").getInputStream()) {
			StreamUtils.copy(image, response.getOutputStream());
		}
	}

	/*
	 * Session拿用户信息
	 * */
	@RequestMapping("/getUserInfo")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo getUserInfo(HttpSession session) throws BusinessException {
		SessionWebUserDto sessionWebUserDto = getUserInfoFromSession(session);
		return getSuccessResponseVo(sessionWebUserDto);
	}

	/*
	 * 获取用户空间的
	 * */
	@RequestMapping("/getUseSpace")
	@GlobalInterceptor
	public ResponseVo getUseSpace(HttpSession session) throws BusinessException {
		SessionWebUserDto sessionWebUserDto = getUserInfoFromSession(session);
		if(sessionWebUserDto == null){
			return getErrorResponseVo(null);
		}
		UserSpaceDto userSpaceDto = redisComponent.getUserSpaceUse(sessionWebUserDto.getUserId());
		return getSuccessResponseVo(userSpaceDto);
	}

	/*
	 * 退出登录
	 * */
	@RequestMapping("/logout")
	public ResponseVo logout(HttpSession session) throws BusinessException {
		session.invalidate();
		return getSuccessResponseVo(null);
	}

	/*
	 * 更新头像
	 * */
	@RequestMapping("/updateUserAvatar")
	@GlobalInterceptor
	/*
	MultipartFile 它使得在 Web 应用程序中接收和处理上传的文件变得更加方便。
	通常在控制器（Controller）的方法中，用于接收来自前端表单提交的文件数据
	*/
	public ResponseVo updateUserAvatar(HttpSession session, MultipartFile avatar) throws BusinessException {
		SessionWebUserDto sessionWebUserDto = getUserInfoFromSession(session);
		String baseFolder = appConfig.getProjectFolder() + Constants.FILE_FOLDER_FILE;
		File targetFileFolder = new File(baseFolder+Constants.FILE_FOLDER_AVATAR_NAME);
		File targetFile= new File(targetFileFolder.getPath()+"/" +sessionWebUserDto.getUserId()+Constants.AVATAR_SUFFIX);
		if (!targetFileFolder.exists()) {
			targetFileFolder.mkdirs();
		}
		try {
			/*将上传的文件保存到指定的目标文件中*/
			avatar.transferTo(targetFile);
		} catch (Exception e) {
			logger.error("上传头像失败", e);
		}
		Info info = new Info();
		info.setQqAvatar("");
		infoService.updateInfoByUserId(info, sessionWebUserDto.getUserId());
		sessionWebUserDto.setAvatar(null);
		session.setAttribute(Constants.SESSION_KEY, sessionWebUserDto);
		return getSuccessResponseVo(null);
	}

	/*
	 * 修改密码
	 * */
	@RequestMapping("/updatePassword")
	@GlobalInterceptor(checkParams = true)
	public ResponseVo updatePassword(HttpSession session,
									 @VerifyParam(required = true, regex = VerifyRegexEnum.PASSWORD, min = 8, max = 18) String password) throws BusinessException {
		SessionWebUserDto sessionWebUserDto = getUserInfoFromSession(session);
		Info info = new Info();
		info.setPassword(StringTools.encodeByMd5(password));
		infoService.updateInfoByUserId(info, sessionWebUserDto.getUserId());
		return getSuccessResponseVo(null);
	}
	/*qq登录*/
	@RequestMapping("/qqlogin")
	@GlobalInterceptor(checkParams = true, checkAdmin = false)
	public ResponseVo qqlogin(HttpSession session,String callbackUrl) throws UnsupportedEncodingException {
		String state = StringTools.getRandomNumber(Constants.LENGTH_30);
		if (!StringTools.isEmpty(callbackUrl)) {
			session.setAttribute(state,callbackUrl);
		}
		String url = String.format(appConfig.getQqUrlAuthorization(),appConfig.getQqAppId(), URLEncoder.encode(appConfig.getQqUrlRedirect(),"UTF-8"));
		return getSuccessResponseVo(null);
	}
	@RequestMapping("/qqlogin/callback")
	@GlobalInterceptor(checkParams = true, checkAdmin = false)
	public ResponseVo qqloginCallback(HttpSession session,@VerifyParam(required = true) String code,@VerifyParam(required = true) String state) throws UnsupportedEncodingException, BusinessException {
		SessionWebUserDto sessionWebUserDto = infoService.qqLogin(code);
		Map<String,Object> result = new HashMap<String,Object>();
		result.put("callbackUrl",session.getAttribute(state));
		result.put("userInfo",code);
		return getSuccessResponseVo(null);
	}
}