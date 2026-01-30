# OA 协作关系可视化系统

基于泛微 E9 OA 系统的智能办公协作关系图谱可视化平台。

## 项目简介

从泛微 OA 系统同步数据，分析员工、部门之间的协作关系，通过炫酷的可视化图表展示组织网络、协作强度、工作流等信息。

## 功能特性

- ✅ 实时同步泛微 OA 数据（员工、部门、工作流）
- ✅ 智能计算协作关系强度
- ✅ 力导向关系图谱（ECharts）
- ✅ 节点大小表示活跃度，边粗细表示协作强度
- ✅ 支持按部门、时间段筛选
- ✅ 悬停交互查看详细信息
- ✅ Top协作者排行榜

## 技术栈

### 后端
- Spring Boot 3.2.0
- Spring Data JPA
- MyBatis-Plus 3.5.5
- MySQL 8.0
- SQL Server (泛微OA)

### 前端
- Next.js 14
- TypeScript
- TailwindCSS
- ECharts 5.4
- Lucide React

### 部署
- Docker Compose
- Maven
- npm/pnpm

## 项目结构

```
oa-collaboration-viz/
├── backend/                 # Spring Boot 后端
│   ├── src/main/java/com/oa/viz/
│   │   ├── controller/     # REST API 控制器
│   │   ├── entity/         # 数据实体
│   │   ├── service/        # 业务逻辑
│   │   ├── repository/     # 数据访问层
│   │   ├── dto/            # 数据传输对象
│   │   └── config/         # 配置类
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── application-dev.yml
│   │   └── application-prod.yml
│   ├── pom.xml
│   └── Dockerfile
├── frontend/                # Next.js 前端
│   ├── src/
│   │   ├── app/            # 页面路由
│   │   ├── components/     # 组件
│   │   └── lib/            # 工具函数和API
│   ├── package.json
│   ├── Dockerfile
│   └── next.config.js
├── docker-compose.yml       # 开发环境编排
├── .env.example
└── README.md
```

## 快速开始

### 前置要求
- Java 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0+
- 泛微 E9 OA 系统（需要有数据库访问权限或 API 权限）

### 1. 克隆项目

```bash
cd oa-collaboration-viz
```

### 2. 配置环境变量

```bash
cp .env.example .env
```

编辑 `.env` 文件，填写泛微 OA 数据库或 API 配置：

```env
OA_DB_URL=jdbc:sqlserver://192.168.1.100:1433;databaseName=ecology;encrypt=false
OA_DB_USER=sa
OA_DB_PASSWORD=your-password
```

### 3. 使用 Docker 启动（推荐）

```bash
docker-compose up -d
```

访问地址：
- 前端: http://localhost:3000
- 后端: http://localhost:8080/api
- MySQL: localhost:3306

### 4. 手动启动

#### 启动后端

```bash
cd backend

# 安装依赖
mvn clean install

# 运行（开发环境）
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 或打包运行
mvn clean package
java -jar target/*.jar
```

#### 启动前端

```bash
cd frontend

# 安装依赖
npm install
# 或使用 pnpm
pnpm install

# 开发模式
npm run dev
# 或
pnpm dev

# 生产构建
npm run build
npm start
```

## 配置说明

### 数据库配置 (backend/src/main/resources/application-dev.yml)

```yaml
spring:
  datasource:
    primary:  # 本地数据库
      url: jdbc:mysql://localhost:3306/oa_collab
      username: root
      password: root
    oa:       # 泛微OA数据库
      url: jdbc:sqlserver://192.168.1.100:1433;databaseName=ecology
      username: sa
      password: your-password
```

### 定时任务配置

```yaml
schedule:
  # 全量同步时间（每天凌晨2点）
  full-sync-cron: "0 0 2 * * ?"
  # 增量同步间隔（15分钟）
  incremental-sync-interval: 15
```

## 数据模型

### 核心表映射

| 泛微表 | 本地表 | 说明 |
|--------|--------|------|
| hrmresource | employees | 员工信息 |
| hrmdepartment | departments | 部门信息 |
| workflow_requestlog | workflow_logs | 工作流日志 |
| - | collaborations | 协作关系（计算得出） |

### 员工状态映射

- 0: 试用
- 1: 正式
- 2: 临时
- 3: 试用延期
- 4: 解聘
- 5: 离职
- 6: 退休
- 7: 无效

## 数据同步

系统支持两种同步方式：

### 1. 数据库直连（推荐）

直接连接泛微 OA 数据库，定时增量同步工作流日志。

### 2. API 接口

通过泛微提供的 REST API 接口获取数据。

**同步策略**：
- 全量同步：每天凌晨 2 点
- 增量同步：每 15 分钟
- 手动触发：通过 API 接口或前端按钮

## API 接口

### 员工相关

```bash
GET /api/employees/list              # 获取所有员工
GET /api/employees/department/{id}  # 根据部门获取员工
GET /api/employees/search           # 搜索员工
GET /api/employees/top-collaborators # Top协作者
```

### 协作关系相关

```bash
GET /api/collaboration/graph         # 获取协作关系图
GET /api/collaboration/employee/{id} # 获取员工协作关系
GET /api/collaboration/list          # 获取协作关系列表
```

### 数据同步相关

```bash
POST /api/sync/full                  # 全量同步
POST /api/sync/incremental           # 增量同步
POST /api/sync/departments           # 同步部门
POST /api/sync/employees             # 同步员工
POST /api/sync/workflow-logs         # 同步工作流
POST /api/sync/calculate-collaborations # 计算协作关系
```

## 可视化效果

### 关系图谱

- **节点**：员工（圆形）
- **节点大小**：协作活跃度（基于审批/协作次数）
- **边粗细**：协作强度（基于工作流交互频次）
- **颜色编码**：按部门分组
- **交互**：
  - 悬停：显示员工详情、协作统计
  - 点击：高亮相关联节点
  - 拖拽：手动调整布局
  - 缩放：浏览大规模网络

### 统计图表

- Top协作者排行榜
- 部门协作统计
- 节点数、边数、部门数统计

## 开发指南

### 代码风格

- Java: 遵循 Google Java Style Guide
- TypeScript: ESLint + Prettier

### 测试

```bash
# 后端测试
cd backend
mvn test

# 前端测试
cd frontend
npm test
```

### 构建生产版本

```bash
# 使用 Docker
docker-compose -f docker-compose.prod.yml up -d

# 或手动构建
cd backend
mvn clean package

cd frontend
npm run build
```

## 常见问题

### Q1: 连接泛微 OA 数据库失败？

检查以下几点：
- 网络是否连通（ping 泛微数据库服务器）
- 用户名密码是否正确
- SQL Server 端口是否开放（默认 1433）
- 数据库实例名称是否正确

### Q2: 同步速度慢？

- 可以减少全量同步频率
- 增加 SQL Server 连接池大小
- 考虑只同步必要的数据

### Q3: 前端图表不显示？

- 检查后端 API 是否正常返回数据
- 查看浏览器控制台错误
- 确认 ECharts 加载成功

## 技术支持

如有问题，请提交 Issue。

## 许可证

MIT

## 致谢

- 泛微 OA 系统
- ECharts 图表库
- Spring Boot
- Next.js
