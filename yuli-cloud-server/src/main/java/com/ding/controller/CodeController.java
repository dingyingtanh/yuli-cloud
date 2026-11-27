package com.ding.controller;


import com.ding.entity.vo.ResponseVo;
import com.ding.entity.po.Code;
import com.ding.entity.query.CodeQuery;
import com.ding.service.CodeService;

import javax.annotation.Resource;
import java.util.List;

/**
 * @Description:邮箱验证码Controller
*
 * @auther: 丁颖
 * @date:2024/09/14
 */
// 验证码记录仅在服务内部使用，此类不注册为 Spring MVC 控制器。
public class CodeController extends ABaseController {

	@Resource
	private CodeService codeService;

	public ResponseVo loadDataList(CodeQuery query) {
		return getSuccessResponseVo(codeService.findListByPage(query));
	}
	/**
	 * 新增
	*/

	public ResponseVo add(Code bean){
		this.codeService.add(bean);
		return getSuccessResponseVo(null);
	}

	/**
	 * 批量新增
	*/

	public ResponseVo addBatch(List<Code> listBean){
		this.codeService.addBatch(listBean);
		return getSuccessResponseVo(null);
	}

	/**
	 * 批量新增或修改
	*/

	public ResponseVo addOrUpdateBatch(List<Code> listBean){
		this.codeService.addOrUpdateBatch(listBean);
		return getSuccessResponseVo(null);
	}

	/**
	 * 根据EmailAndCode查询
	*/

	public ResponseVo getCodeByEmailAndCode(String email, String code) {
		return getSuccessResponseVo(this.codeService.getCodeByEmailAndCode(email, code));
	}

	/**
	 * 根据EmailAndCode更新
	*/

	public ResponseVo updateCodeByEmailAndCode(Code bean, String email, String code) {
		this.codeService.updateCodeByEmailAndCode(bean,email, code);
		return getSuccessResponseVo(null);
	}

	/**
	 * 根据EmailAndCode删除
	*/

	public ResponseVo deleteCodeByEmailAndCode(String email, String code) {
		this.codeService.deleteCodeByEmailAndCode(email, code);
		return getSuccessResponseVo(null);
	}


}
