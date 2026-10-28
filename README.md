# AI星辰WMS 智能仓储管理系统（毕业设计 MVP）

面向实体仓储的 B/S 架构智能仓储管理网站，覆盖「主档 → 入库 → 库存 → 出库」核心业务闭环，
并落地一个基于 **Spring AI 函数调用** 的智能助手：用自然语言提问即可查询真实库存，数字由工具实时查库、禁止模型编造。

> 蓝本：《AI应用与智能体开发 v6.0》第四部分「AI星辰WMS」技术架构图与功能结构图，按一周个人开发周期做了裁剪。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 17、Spring Boot 3.5.16、Spring AI 1.1.8、MyBatis-Plus 3.5.12、Sa-Token 1.46、Knife4j 4.5 |
| 前端 | Vue 3.5、TypeScript、Vite 6、Ant Design Vue 4.2、Pinia、Vue Router、Axios、ECharts 5 |
| 数据 | MySQL 8.0（唯一中间件；库存并发用数据库事务 + 乐观锁 + 条件扣减保证） |
| AI | 默认云端 DeepSeek（OpenAI 兼容协议）；可一键切换本地 Ollama + Qwen3，业务代码零改动 |

## 功能模块

- 登录鉴权：Sa-Token 会话、路由守卫、统一返回结构与全局异常
- 商品 / 库位主档：分页查询、新增、编辑、启停、逻辑删除
- 入库管理：主从入库单、动态明细编辑、收货上架（单事务 upsert 库存 + 写流水）
- 出库管理：库存预检、拣货发货（`WHERE quantity >= ?` 条件扣减 + 乐观锁双保险防超卖）
- 库存管理：实时库存多条件查询、库存流水台账（只追加，可与库存逐笔对账）
- 工作台：5 项统计卡片、待办提醒、近 7 天出入库 ECharts 柱状图
- AI 助手：`@Tool` 函数调用查库存、仓储领域系统提示词、对话历史存浏览器 localStorage

## 目录结构

```
毕业设计项目/
├── xingchen-wms-backend/     # Spring Boot 后端（含 sql/schema.sql、data.sql）
├── xingchen-wms-frontend/    # Vue3 + AntDV 前端
├── deploy/nginx.conf         # 生产静态托管 + /api 反向代理示例
├── docker-compose.yml        # MySQL 8 一键启动（首次自动初始化种子数据）
├── docs/                     # 部署手册、接口清单、测试用例等论文素材
└── README.md
```

## 本地快速启动（开发模式）

```bash
# 1. 数据库（二选一）
docker compose up -d mysql                      # 方式 A：容器，首次自动建表+播种
# 方式 B：本机 MySQL 手动执行
#   mysql -uroot -p < xingchen-wms-backend/src/main/resources/sql/schema.sql
#   mysql -uroot -p < xingchen-wms-backend/src/main/resources/sql/data.sql

# 2. 后端（DeepSeek Key 走环境变量，不入库）
cd xingchen-wms-backend
DEEPSEEK_API_KEY=sk-xxxx ../tools/apache-maven-3.9.16/bin/mvn spring-boot:run
#   或本机已装 Maven：DEEPSEEK_API_KEY=sk-xxxx mvn spring-boot:run

# 3. 前端
cd xingchen-wms-frontend
pnpm install && pnpm dev                        # http://localhost:5173 （/api 已代理到 8080）
```

演示账号：**admin / 123456**（系统管理员）、**keeper / 123456**（仓管员）
接口文档：启动后端后访问 `http://localhost:8080/api/doc.html`

完整部署、Profile 切换、Ollama 本地模型与常见问题见 [docs/部署手册.md](docs/部署手册.md)。

## 文档与论文素材（docs/）

- [部署手册.md](docs/部署手册.md)：环境要求、初始化、双 Profile 启动、Nginx 部署、演示脚本、常见问题
- [接口清单.md](docs/接口清单.md)：33 个接口的方法、路径、入参与防护约定
- [测试用例表.md](docs/测试用例表.md)：25 条功能用例 + 对账 SQL + 非功能验证
- [系统架构图.md](docs/系统架构图.md)：对标 PDF 分层的 Mermaid 架构图与技术选型说明
- [ER图.md](docs/ER图.md)：10 张表逻辑关系 Mermaid 图与设计要点
- [演示截图/](docs/演示截图/)：登录、看板、主档、出入库、库存、AI 函数调用共 8 张 1280 宽截图
- [参考项目对比与优化报告.md](docs/参考项目对比与优化报告.md)：开源 WMS 调研对比、11 项实测缺陷修复记录（28 条回归断言）与后续路线

## 验收自测要点

- 库存与流水全量对账差异为 0（种子数据已预置对账场景）
- 超卖出库在业务预检与数据库条件扣减两层均被拦截并整单回滚
- AI 问库存触发真实 SQL 函数调用，回答数字与库内一致；无关问题被礼貌拒绝
