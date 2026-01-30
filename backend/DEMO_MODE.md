# Demo 模式使用说明

## Demo 模式功能

Demo 模式允许你在**没有真实 OA 数据库**的情况下，快速查看系统效果。

## 启用 Demo 模式

### 方式 1: 使用 JVM 参数（推荐）

```bash
java -jar collaboration-viz-1.0.0.jar -Ddemo.mode=true --spring.profiles.active=dev
```

### 方式 2: 使用 Maven 运行

```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Ddemo.mode=true" -Dspring-boot.run.profiles=dev
```

### 方式 3: 环境变量

```bash
export DEMO_MODE=true
java -jar collaboration-viz-1.0.0.jar --spring.profiles.active=dev
```

## Demo 数据说明

### Mock 数据包含:

1. **部门数据**: 9 个部门（信息技术部、研发中心、运维中心、业务部、交易部、风控部、市场部、销售部、运营部）

2. **员工数据**: 约 40 名员工，分布在各个部门

3. **工作流日志**: 每个员工 20-50 条工作流记录，包括：
   - 请假审批
   - 报销审批
   - 用印申请
   - 会议申请
   - 项目立项
   - 采购申请
   - 出差审批
   - 加班申请
   - 物品领用
   - 合同审批

4. **协作关系**: 基于工作流日志自动计算生成

## Demo 模式特点

- ✅ 无需真实 OA 数据库
- ✅ 自动生成演示数据
- ✅ 可查看完整可视化效果
- ✅ 可测试所有 API 接口
- ⚠️ 仅供演示，不可用于生产

## 关闭 Demo 模式

连接真实 OA 数据库时，去掉 `-Ddemo.mode=true` 参数即可。

## 真实 OA 数据库接入

### 达梦数据库配置

```yaml
spring:
  datasource:
    oa:
      url: jdbc:dm://your-dm-server:5236?schema=ecology
      username: SYSDBA
      password: your-password
```

### SQL Server 配置

```yaml
spring:
  datasource:
    oa:
      url: jdbc:sqlserver://your-sql-server:1433;databaseName=ecology;encrypt=false
      username: sa
      password: your-password
```

## 本地快速启动

```bash
# 1. 启动 MySQL
docker run --name oa-mysql -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=oa_collab \
  -d mysql:8.0

# 2. 运行后端（Demo 模式）
cd backend
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Ddemo.mode=true" -Dspring-boot.run.profiles=dev

# 3. 运行前端
cd frontend
npm run dev

# 4. 访问
# http://localhost:3000
```
