package com.ben.dagscheduler.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 远程执行器注解
 * 
 * 标记一个执行器为远程执行器，表示该执行器需要通过远程调用执行
 * 
 * @author Ben
 * @since 0.1.0
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RemoteExecutor {
    
    /**
     * 远程服务 URL
     * 
     * @return 远程服务地址
     */
    String url();
    
    /**
     * 超时时间（毫秒）
     * 
     * @return 超时时间
     */
    long timeout() default 30000;
    
    /**
     * 重试次数
     * 
     * @return 重试次数
     */
    int retries() default 3;
    
    /**
     * 认证令牌（可选）
     * 
     * @return 认证令牌
     */
    String authToken() default "";
}
