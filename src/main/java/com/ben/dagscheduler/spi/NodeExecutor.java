package com.ben.dagscheduler.spi;

/**
 * 节点执行器 SPI 接口
 * 
 * 所有节点执行器必须实现此接口，用于执行具体的节点任务
 * 
 * @author Ben
 * @since 0.1.0
 */
public interface NodeExecutor {
    
    /**
     * 获取执行器类型
     * 
     * @return 执行器类型标识，用于匹配节点类型
     */
    String getType();
    
    /**
     * 获取执行器名称
     * 
     * @return 执行器名称
     */
    default String getName() {
        return getType();
    }
    
    /**
     * 获取执行器描述
     * 
     * @return 执行器描述信息
     */
    default String getDescription() {
        return "Node Executor: " + getType();
    }
    
    /**
     * 执行节点任务
     * 
     * @param context 执行上下文，包含输入参数和运行时数据
     * @return 执行结果，包含状态、输出数据、错误信息等
     * @throws Exception 执行过程中的异常
     */
    NodeExecutionResult execute(NodeExecutionContext context) throws Exception;
    
    /**
     * 初始化执行器
     * 
     * 在容器启动时调用，用于初始化资源
     * 
     * @throws Exception 初始化异常
     */
    default void init() throws Exception {
        // 默认空实现
    }
    
    /**
     * 销毁执行器
     * 
     * 在容器关闭时调用，用于清理资源
     * 
     * @throws Exception 销毁异常
     */
    default void destroy() throws Exception {
        // 默认空实现
    }
    
    /**
     * 检查执行器是否可用
     * 
     * @return true 表示可用，false 表示不可用
     */
    default boolean isAvailable() {
        return true;
    }
    
    /**
     * 验证输入参数
     * 
     * @param context 执行上下文
     * @return true 表示参数有效，false 表示参数无效
     */
    default boolean validateInputs(NodeExecutionContext context) {
        return true;
    }
}
