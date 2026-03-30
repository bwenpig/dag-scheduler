package com.ben.dagscheduler.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.stereotype.Component;

/**
 * 节点组件注解
 * 
 * 标记一个类为节点执行器组件，Spring 会自动扫描并注册
 * 
 * @author Ben
 * @since 0.1.0
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface NodeComponent {
    
    /**
     * 执行器类型标识
     * 
     * 用于匹配节点类型，必须与 NodeExecutor.getType() 返回值一致
     * 
     * @return 类型标识
     */
    String value();
    
    /**
     * 执行器名称（可选）
     * 
     * @return 名称
     */
    String name() default "";
    
    /**
     * 执行器描述（可选）
     * 
     * @return 描述
     */
    String description() default "";
    
    /**
     * 是否启用，默认启用
     * 
     * @return true 表示启用，false 表示禁用
     */
    boolean enabled() default true;
}
