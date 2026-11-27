package com.ding.service.impl;

import com.ding.componet.RedisComponent;
import com.ding.componet.RedisUtils;
import com.ding.entity.config.AppConfig;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SysSettingsDto;
import com.ding.entity.po.Info;
import com.ding.entity.query.SimplePage;
import com.ding.enums.PageSize;
import com.ding.entity.vo.PaginationResultVo;
import com.ding.entity.po.Code;
import com.ding.entity.query.CodeQuery;
import com.ding.exception.BusinessException;
import com.ding.mapper.CodeMapper;
import com.ding.mapper.InfoMapper;
import com.ding.service.CodeService;
import com.ding.utils.StringTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.util.Date;
import java.util.List;

/**
 * @Description:邮箱验证码Service
*
 * @auther: 丁颖
 * @date:2024/09/14
 */
@Service("codeService")
public class CodeServiceImpl implements CodeService {
	private static final Logger logger = LoggerFactory.getLogger(CodeServiceImpl.class);
	@Resource
	private CodeMapper<Code,CodeQuery> codeMapper;
	@Resource
	private InfoMapper<Info,CodeQuery> infoMapper;

	@Resource
	private JavaMailSender mailSender;
	@Resource
	private AppConfig appConfig;
	@Resource
	private RedisComponent redisComponent;
	/**
	 * 根据条件查询列表
	*/
	public List<Code> findListByParam(CodeQuery query){
		return this.codeMapper.selectList(query);
	}

	/**
	 * 根据条件查询数量
	*/
	public Integer findCountByParam(CodeQuery query){
		return this.codeMapper.selectCount(query);
	}

	/**
	 * 分页查询
	*/
	public PaginationResultVo<Code> findListByPage(CodeQuery query) {
		Integer count = this.findCountByParam(query);
		Integer pageSize = query.getPageSize() == null ? PageSize.SIZE15.getSize() : query.getPageSize();
		SimplePage page = new SimplePage(query.getPageNo(),count,pageSize);
		query.setSimplePage(page);
		List<Code> list = this.findListByParam(query);
		PaginationResultVo<Code> result = new PaginationResultVo(count, page.getPageSize(), page.getPageNo(), page.getPageTotal(), list);
		return result;
	}

	/**
	 * 新增
	*/
	public Integer add(Code bean){
		return this.codeMapper.insert(bean);
	}

	/**
	 * 批量新增
	*/
	public Integer addBatch(List<Code> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.codeMapper.insertBatch(listBean);
	}

	/**
	 * 批量新增或修改
	*/
	public Integer addOrUpdateBatch(List<Code> listBean){
		if (listBean == null || listBean.isEmpty()) {
			return 0;
		}
		return this.codeMapper.insertOrUpdateBatch(listBean);
	}

	/**
	 * 根据EmailAndCode查询
	*/
	public Code getCodeByEmailAndCode(String email, String code) {
		return this.codeMapper.selectByEmailAndCode(email, code);
	}

	/**
	 * 根据EmailAndCode更新
	*/
	public Integer updateCodeByEmailAndCode(Code bean, String email, String code) {
		return this.codeMapper.updateByEmailAndCode(bean,email, code);
	}

	/**
	 * 根据EmailAndCode删除
	*/
	public Integer deleteCodeByEmailAndCode(String email, String code) {
		return this.codeMapper.deleteByEmailAndCode(email, code);
	}
/*
* 添加邮箱到数据库
* */
	@Override
	@Transactional(rollbackFor = Exception.class)
//	rollbackFor = Exception.class的含义
//通常情况下，Spring 的事务管理默认只对运行时异常（RuntimeException）和 Error 进行回滚。
// 但是在实际应用中，可能会抛出检查异常（Checked Exception），这些异常也可能导致事务失败，需要进行回滚。
//通过设置rollbackFor = Exception.class，可以指定事务在遇到任何类型的异常（包括检查异常和运行时异常）时都进行回滚。
// 这样可以更灵活地控制事务的回滚行为，确保数据的一致性。
	public void sendCode(String email, Integer type) throws BusinessException {
		if (type == Constants.ZERO ){
			Info info = infoMapper.selectByEmail(email);
			if (info != null) {
				throw new BusinessException("邮箱已存在");
			}
		}
		String code = StringTools.getRandomNumber(Constants.LENGTH_5);
		//发送验证码

		//将之前的验证码值为无效
		codeMapper.disableEmailCode(email);

		sedMailCode(email,code);

		Code eamilCode = new Code();
		eamilCode.setCode(code);
		eamilCode.setEmail(email);
		eamilCode.setStatus(Constants.ZERO);
		eamilCode.setCreateTime(new Date());
		codeMapper.insert(eamilCode);

	}
	/*
	 * 校验发送邮箱验证码
	 * */
	@Override
	public void checkCode(String email, String code) throws BusinessException {
		Code eamilCode = this.codeMapper.selectByEmailAndCode(email, code);
		if (eamilCode == null) {
			throw new BusinessException("邮箱验证码不正确");
		}
		if (eamilCode.getStatus() == 1 || System.currentTimeMillis() - eamilCode.getCreateTime().getTime() > Constants.LENGTH_15 * 1000 * 60) {
			throw new BusinessException("邮箱验证码失效");
		}
		codeMapper.disableEmailCode(email);
	}
	/*
	* 向注册邮箱发送短信
	* */
	private void  sedMailCode(String toEmail, String code) throws BusinessException {
		try {
			MimeMessage message = mailSender.createMimeMessage();
			//通过MimeMessageHelper可以方便地设置邮件的各个属性，例如：
			//setFrom：设置发件人地址。
			//setTo：设置收件人地址，可以是单个地址或多个地址的集合。
			//setSubject：设置邮件主题。
			//setText：设置邮件正文内容，可以指定文本格式（纯文本或 HTML）
			MimeMessageHelper helper = new MimeMessageHelper(message ,true);
			//MimeMessageHelper这是一个辅助类，它简化了对MimeMessage对象的操作，
			// 特别是在设置邮件的各种属性（如收件人、发件人、主题、正文、附件等）方面提供了更方便的方法。
			//true：这个布尔值参数表示是否支持创建包含复杂内容（如内联资源和附件）的邮件。如果设置为true，
			//则允许在邮件中添加附件和内联资源（例如，在 HTML 邮件中嵌入图片）；
			//如果设置为false，则在调用与附件或内联资源相关的方法时会抛出MessagingException异常。
			helper.setFrom(appConfig.getSendUserName());
			helper.setTo(toEmail);
			SysSettingsDto sysSettingsDto = redisComponent.getSysSettingDto();
			helper.setSubject(sysSettingsDto.getRegisterEmailTitle());
			helper.setText(String.format(sysSettingsDto.getRegisterEmailContent(),code));
			helper.setSentDate(new Date());
			//调用send方法发送构建好的MimeMessage对象，该方法会根据配置的邮件服务器信息和消息内容，将邮件发送到指定的收件人
			mailSender.send(message);
		} catch (Exception e) {
			logger.error("邮件发送失败",e);
			throw new BusinessException("邮箱发送失败");
		}
	}


}