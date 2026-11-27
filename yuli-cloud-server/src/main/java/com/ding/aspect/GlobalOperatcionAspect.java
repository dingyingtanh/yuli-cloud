package com.ding.aspect;

import com.ding.annotaion.GlobalInterceptor;
import com.ding.annotaion.VerifyParam;
import com.ding.entity.constants.Constants;
import com.ding.entity.dto.SessionWebUserDto;
import com.ding.entity.dto.SysSettingsDto;
import com.ding.enums.ResponseCodeEnum;
import com.ding.exception.BusinessException;
import com.ding.utils.StringTools;
import com.ding.utils.VerifyUtils;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
@Aspect
/*定义切面（Aspect）
创建一个普通的 Java 类，并在类上使用@Aspect注解来标识它为一个切面。*/
/*拦截器*/
@Component("globalOperatcionAspect")
public class GlobalOperatcionAspect {
    private static final Logger logger = LoggerFactory.getLogger(GlobalOperatcionAspect.class);

    private static final String TYPE_STRING = "java.lang.String";
    private static final String TYPE_INT = "java.lang.Integer";
    private static final String TYPE_LONG = "java.lang.Long";
    @Pointcut("@annotation(com.ding.annotaion.GlobalInterceptor)")
    //@Pointcut定义切 点
/*    @annotation：这是切入点表达式的一种类型，表示基于方法上的注解来定义切入点。
    当使用@annotation时，AOP 会检查方法是否带有指定的注解，如果有，则该方法匹配此切入点。*/
    private void requestInterceptor() {

    }
    /*定义通知（Advice）
        在切面类中，使用不同的注解来定义通知方法，比如：
        @Before：在目标方法执行之前执行通知方法。
        @After：在目标方法执行之后执行通知方法。
        @Around：可以在目标方法执行前后都执行自定义的逻辑。*/
    @Before("requestInterceptor()")
    private void intercept(JoinPoint point) throws BusinessException {
        try {
            Object target = point.getTarget();
            Object[] args = point.getArgs();
            String methodName = point.getSignature().getName();
           Class<?>[] parameterTypes = ((MethodSignature) point.getSignature()).getMethod().getParameterTypes();
           Method method = target.getClass().getMethod(methodName,parameterTypes);
            GlobalInterceptor interceptor = method.getAnnotation(GlobalInterceptor.class);
            // 后台接口按服务端会话检查管理员身份，普通业务沿用原有入口校验。
            if (interceptor == null || !interceptor.checkAdmin()) {
                return;
            }
            /*
            * 校验登录
            * */
            if (interceptor.checkLogin()||interceptor.checkAdmin()){
                checkLogin (interceptor.checkAdmin());
            }
            /*
            * 校验参数
            * */
            if (interceptor.checkParams()){
                validateParams(method,args);
            }
        } catch (BusinessException e) {
            logger.error("全局拦截异常",e);
            throw e;
        } catch (Exception e) {
            logger.error("全局拦截异常",e);
            throw new BusinessException(ResponseCodeEnum.CODE_500);
        } catch (Throwable e) {
            logger.error("全局拦截异常",e);
            throw new BusinessException(ResponseCodeEnum.CODE_500);
        }
    }
    private void checkLogin(Boolean checkAdmin) throws BusinessException {
         /*如何在一个类里拿到session的request对象了*/
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        HttpSession session = request.getSession(false);
        SessionWebUserDto userDto = session == null ? null : (SessionWebUserDto) session.getAttribute(Constants.SESSION_KEY);
        if (userDto == null) {
            throw new BusinessException(ResponseCodeEnum.CODE_901);
        }
        if (checkAdmin && !Boolean.TRUE.equals(userDto.getIsAdmin())) {
            throw new BusinessException(ResponseCodeEnum.CODE_404);
        }
    }
    private void validateParams(Method m, Object[] arguments) throws BusinessException {
        Parameter[] parameters = m.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            Object value = arguments[i];
            VerifyParam verifyParam =parameter.getAnnotation(VerifyParam.class);
            if (verifyParam == null){
                continue;
            }
            //基本数据类型
            if(TYPE_STRING.equals(parameter.getParameterizedType().getTypeName())|| TYPE_LONG.equals(parameter.getParameterizedType().getTypeName()) || TYPE_INT.equals(parameter.getParameterizedType().getTypeName())){
                checkValue(value,verifyParam);
            }else {
                checkObjValue(parameter,value);
            }

        }
    }
    private void checkObjValue(Parameter parameter, Object value) throws BusinessException {
        try{
            String typeName = parameter.getParameterizedType().getTypeName();
            Class classz = Class.forName(typeName);
            Field[] fields = classz.getDeclaredFields();
            for (Field field:fields){
                VerifyParam fieldVerifyParam = field.getAnnotation(VerifyParam.class);
                if (fieldVerifyParam == null){
                    continue;
                }
                field.setAccessible(true);
                Object resultValue = field.get(value);
                checkValue(resultValue,fieldVerifyParam);
            }
        } catch (BusinessException e) {
            logger.error("校验参数失败",e);
            throw e;
        } catch (Exception e) {
            logger.error("校验参数失败",e);
            throw new BusinessException(ResponseCodeEnum.CODE_600);
        }
    }
    private void checkValue(Object value, VerifyParam verifyParam) throws BusinessException {
        Boolean isEmpty = value==null || StringTools.isEmpty(value.toString());
        Integer length  = value==null ? 0 : value.toString().length();

        /*
        * 校验空
        * */
        if (isEmpty && verifyParam.required()){
            throw new BusinessException(ResponseCodeEnum.CODE_600);
        }
        /*
        * 校验长度
        * */
        if (!isEmpty && (verifyParam.max() != -1 && verifyParam.max()<length|| verifyParam.min() !=-1 && verifyParam.min()>length )){
            throw new BusinessException(ResponseCodeEnum.CODE_600);
        }
        /*
        * 校验正则
        * */
        if (!isEmpty && !StringTools.isEmpty(verifyParam.regex().getRegex()) &&  VerifyUtils.verify(verifyParam.regex(),String.valueOf(value))){
            throw new BusinessException(ResponseCodeEnum.CODE_600);
        }
    }
}
