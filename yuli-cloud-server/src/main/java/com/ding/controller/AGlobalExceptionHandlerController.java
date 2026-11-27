package com.ding.controller;

import com.ding.entity.vo.ResponseVo;

import com.ding.enums.ResponseCodeEnum;

import com.ding.exception.BusinessException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.UndeclaredThrowableException;

@RestControllerAdvice
public class AGlobalExceptionHandlerController extends ABaseController{
    private static final Logger logger = LoggerFactory.getLogger(AGlobalExceptionHandlerController.class);
    @ExceptionHandler(value = Exception.class)
    Object handleException(Exception e, HttpServletRequest request){
        // Spring 代理会包装目标方法未声明的受检异常。
        if (e instanceof UndeclaredThrowableException && e.getCause() instanceof BusinessException) {
            e = (BusinessException) e.getCause();
        }
        Object handler = request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
        if (handler instanceof HandlerMethod) {
            HandlerMethod endpoint = (HandlerMethod) handler;
            if (WebShareController.class.isAssignableFrom(endpoint.getBeanType()) && endpoint.getMethod().getReturnType() == Void.TYPE) {
                // 媒体客户端按 HTTP 状态区分读取失败；错误响应不得返回文件字节或缓存。
                HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
                if (e instanceof BusinessException) {
                    Integer code = ((BusinessException) e).getCode();
                    status = ResponseCodeEnum.CODE_903.getCode().equals(code) ? HttpStatus.FORBIDDEN : HttpStatus.NOT_FOUND;
                } else {
                    logger.error("读取分享资源失败，处理方法 {}", endpoint.getMethod().getName(), e);
                }
                return ResponseEntity.status(status).header("Cache-Control", "private, no-store").build();
            }
        }
        logger.error("请求错误，路由 {}",request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE),e);
        ResponseVo responseVo = new ResponseVo();
        //404
        if(e instanceof NoHandlerFoundException){
            responseVo.setCode(ResponseCodeEnum.CODE_404.getCode());
            responseVo.setInfo(ResponseCodeEnum.CODE_404.getMsg());
            responseVo.setStatus(STATUS_Error);
        }else if(e instanceof BusinessException){
                //业务错误
            BusinessException biz = (BusinessException)e;
            responseVo.setCode(biz.getCode());
            responseVo.setInfo(biz.getMessage());
            responseVo.setStatus(STATUS_Error);
        }else if(e instanceof BindException){
            // 参数类型错误
            responseVo.setCode(ResponseCodeEnum.CODE_600.getCode());
            responseVo.setInfo(ResponseCodeEnum.CODE_600.getMsg());
            responseVo.setStatus(STATUS_Error);
        } else if (e instanceof DuplicateKeyException) {
            // 主键冲突
            responseVo.setCode(ResponseCodeEnum.CODE_601.getCode());
            responseVo.setInfo(ResponseCodeEnum.CODE_601.getMsg());
            responseVo.setStatus(STATUS_Error);
        }else {
            responseVo.setCode(ResponseCodeEnum.CODE_500.getCode());
            responseVo.setInfo(ResponseCodeEnum.CODE_500.getMsg());
            responseVo.setStatus(STATUS_Error);
        }
        return responseVo;
    }

}
