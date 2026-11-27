package com.ding.annotaion;

import org.springframework.web.bind.annotation.Mapping;

import java.lang.annotation.*;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
@Target({ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Mapping
@Documented
/*它的作用是当使用 Javadoc 之类的工具生成文档时，被@Documented修饰的注解会被包含在生成的文档中。
这样在查看 API 文档时，可以看到这些注解相关的信息，方便其他开发人员理解代码中的注解用途。*/
public @interface GlobalInterceptor {
    /*
    *校验参数
    * */
    boolean checkParams() default false;
    /*
    * 校验登录
    * @return
    * */
    boolean checkLogin() default true;
    /*
    * 校验超级管理员
    * */
    boolean checkAdmin() default false;
}
