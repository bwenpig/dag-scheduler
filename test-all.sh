#!/bin/bash

# DAG Scheduler 自动化测试脚本
# 用法：./test-all.sh [选项]
#
# 选项:
#   clean     - 清理并运行完整测试
#   test      - 仅运行测试
#   remote    - 仅运行 RemoteExecutorProxyTest
#   coverage  - 生成覆盖率报告
#   all       - 完整流程 (clean + test + coverage)
#   ci        - CI 模式 (无交互，失败即退出)

set -e

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# 项目根目录
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$PROJECT_ROOT"

# 日志函数
log_info() {
    echo -e "${BLUE}[INFO]${NC} $1"
}

log_success() {
    echo -e "${GREEN}[SUCCESS]${NC} $1"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 检查 Maven
check_maven() {
    if ! command -v mvn &> /dev/null; then
        log_error "Maven 未安装，请先安装 Maven"
        exit 1
    fi
    log_info "Maven 版本：$(mvn -version | head -1)"
}

# 检查 Java
check_java() {
    if ! command -v java &> /dev/null; then
        log_error "Java 未安装，请先安装 Java 17+"
        exit 1
    fi
    log_info "Java 版本：$(java -version 2>&1 | head -1)"
}

# 清理构建
clean() {
    log_info "清理构建..."
    mvn clean -q
    log_success "清理完成"
}

# 编译项目
compile() {
    log_info "编译项目..."
    mvn compile -q
    log_success "编译完成"
}

# 运行所有测试
run_tests() {
    log_info "运行所有测试..."
    mvn test
    log_success "所有测试通过"
}

# 运行 RemoteExecutorProxyTest
run_remote_test() {
    log_info "运行 RemoteExecutorProxyTest..."
    mvn test -Dtest=RemoteExecutorProxyTest
    log_success "RemoteExecutorProxyTest 通过"
}

# 生成覆盖率报告
generate_coverage() {
    log_info "生成代码覆盖率报告..."
    mvn jacoco:report -q
    
    if [ -d "target/site/jacoco" ]; then
        log_success "覆盖率报告已生成：target/site/jacoco/index.html"
        
        # 检查覆盖率是否达标
        if [ -f "target/jacoco-check.log" ]; then
            if grep -q "CHECK FAILED" target/jacoco-check.log 2>/dev/null; then
                log_warn "覆盖率未达标 (<80%)"
                return 1
            fi
        fi
    else
        log_error "覆盖率报告生成失败"
        return 1
    fi
}

# 运行集成测试
run_integration() {
    log_info "运行集成测试..."
    mvn test -Dtest=IntegrationTest
    log_success "集成测试通过"
}

# 显示测试结果摘要
show_summary() {
    echo ""
    echo "=========================================="
    echo "         测试执行摘要"
    echo "=========================================="
    
    if [ -f "target/surefire-reports/*.txt" ]; then
        total=$(ls target/surefire-reports/*.txt 2>/dev/null | wc -l)
        failures=$(grep -l "Failures: [1-9]" target/surefire-reports/*.txt 2>/dev/null | wc -l)
        errors=$(grep -l "Errors: [1-9]" target/surefire-reports/*.txt 2>/dev/null | wc -l)
        
        echo "测试文件数：$total"
        echo "失败数：$failures"
        echo "错误数：$errors"
        
        if [ $failures -eq 0 ] && [ $errors -eq 0 ]; then
            echo -e "${GREEN}状态：全部通过${NC}"
        else
            echo -e "${RED}状态：有失败/错误${NC}"
        fi
    fi
    
    echo "=========================================="
}

# CI 模式
run_ci() {
    log_info "CI 模式启动..."
    
    check_java
    check_maven
    
    log_info "步骤 1/4: 清理"
    clean
    
    log_info "步骤 2/4: 编译"
    compile
    
    log_info "步骤 3/4: 运行测试"
    mvn test -B -q
    
    log_info "步骤 4/4: 生成覆盖率"
    generate_coverage
    
    show_summary
    
    log_success "CI 流程完成"
}

# 主函数
main() {
    case "${1:-all}" in
        clean)
            check_java
            check_maven
            clean
            ;;
        compile)
            check_java
            check_maven
            compile
            ;;
        test)
            check_java
            check_maven
            run_tests
            show_summary
            ;;
        remote)
            check_java
            check_maven
            run_remote_test
            ;;
        integration)
            check_java
            check_maven
            run_integration
            ;;
        coverage)
            check_java
            check_maven
            generate_coverage
            ;;
        all)
            check_java
            check_maven
            clean
            compile
            run_tests
            generate_coverage
            show_summary
            log_success "完整测试流程完成"
            ;;
        ci)
            run_ci
            ;;
        help|--help|-h)
            echo "DAG Scheduler 测试脚本"
            echo ""
            echo "用法：$0 [选项]"
            echo ""
            echo "选项:"
            echo "  clean      清理构建"
            echo "  compile    编译项目"
            echo "  test       运行所有测试"
            echo "  remote     仅运行 RemoteExecutorProxyTest"
            echo "  integration 运行集成测试"
            echo "  coverage   生成覆盖率报告"
            echo "  all        完整流程 (默认)"
            echo "  ci         CI 模式"
            echo "  help       显示帮助"
            echo ""
            ;;
        *)
            log_error "未知选项：$1"
            echo "使用 '$0 help' 查看帮助"
            exit 1
            ;;
    esac
}

# 执行
main "$@"
