# 智能仓储管理系统 AI星辰WMS（毕业设计）

面向实体仓储的 B/S 架构智能仓储管理网站，覆盖「主档 → 入库 → 库存 → 出库」核心业务闭环，
并落地一个基于 **Spring AI 函数调用** 的智能助手：用自然语言提问即可查询真实库存、推荐上架库位、规划拣货路线、分析周转率，数字由工具实时查库、禁止模型编造。

系统以「主档 → 入库 → 库存 → 出库 → 盘点」为核心，保留波次拣货、打印报表、AI 辅助与站内通知。2026-12-09 已移除物联网监控、ERP/OMS 开放接口、库存调拨、独立文件存储和 MCP 服务，Controller 接口由 117 个精简至 **75 个**；历史数据库表与数据保留，不执行删表。

> 蓝本：《AI应用与智能体开发 v6.0》第四部分「智能仓储管理系统」技术架构图与功能结构图，按一周个人开发周期做了裁剪。

## 技术栈

| 层 | 选型 |
|---|---|
| 后端 | Java 17、Spring Boot 3.5.16、Spring AI 1.1.8、MyBatis-Plus 3.5.12、Sa-Token 1.46、SpringDoc/Swagger UI |
| 前端 | Vue 3.5、TypeScript、Vite 6、Ant Design Vue 4.2、Pinia、Vue Router、Axios、ECharts 5 |
| 数据 | MySQL 8.0（必需）；Redis（看板缓存、建波次加锁）、RabbitMQ（通知异步落库）可选，故障时自动降级 |
| 对外集成 | 可选的发货后 OMS 回调与物流单号服务；不再提供独立开放接口和 MCP 服务 |
| AI | 默认云端 DeepSeek（OpenAI 兼容协议）；可一键切换本地 Ollama + Qwen3，业务代码零改动 |

## 功能模块

- 登录鉴权：Sa-Token 会话、路由守卫、统一返回结构与全局异常
- 商品 / 库位主档：分页查询、新增、编辑、启停、逻辑删除；商品支持**安全库存阈值**维护
- 入库管理：主从入库单、动态明细编辑、收货上架（单事务 upsert 库存 + 写流水）
- 出库管理：库存预检、拣货发货（`WHERE quantity >= ?` 条件扣减 + 乐观锁双保险防超卖）
- **盘点管理（新增）**：建单（快照账面）→ 录入实盘 → 差异计算 → 提交审核 → 审核自动调库存 + 写 PD 流水（仅管理员可审核），盘点闭环可对账
- 库存管理：实时库存多条件查询 + **低库存标记与「仅看低库存」筛选**、库存流水台账（IN/OUT/PD，只追加，可与库存逐笔对账）
- **安全库存预警（新增）**：工作台低库存商品数 + 清单（当前值/安全值/缺口），点击直达库存页
- 工作台：5 项统计卡片、待办提醒、近 7 天出入库 ECharts 柱状图 + **分类占比饼图 + 库存 TOP10 条形图**，**SSE 实时刷新**（出入库/盘点后自动更新）
- AI 助手：7 个 `@Tool` 工具（查库存、查单据、推荐库位、拣货路线、ABC 分析、周转率、低库存）、仓储领域系统提示词、对话历史存浏览器 localStorage、回复朗读
- **AI 辅助**：上架弹窗「AI 推荐库位」、拣货页「AI 拣货路线」、入库页「识别单据建单」（上传单据图片生成草稿）、报表「AI 分析」页签
- **仓储作业线**：货主与口岸下拉选择、收货与上架分离、波次管理、拣货任务与缺货记录、打包与运单号、单据与标签打印、三类报表与 CSV 导出
- **站内通知**：通知分页、未读数量、单条/全部已读与 SSE 提醒

> 已移除：移动作业页、库存调拨、物联网监控、独立文件上传、ERP/OMS 开放接口、MCP 服务，以及货主/口岸维护页面和维护接口。

## 目录结构

```
毕业设计项目/
├── smart-wms-backend/     # Spring Boot 后端（含 sql/schema.sql、data.sql、upgrade_20261029.sql、Dockerfile）
├── smart-wms-frontend/    # Vue3 + AntDV 前端（含 Dockerfile）
├── deploy/nginx.conf         # 接入层：静态托管 + /api 反向代理 + SSE 长连接配置
├── deploy/deploy-local.sh    # 本机一键部署（无需 Docker）：构建 → 启动 → 状态 → 停止
├── docker-compose.yml        # 按 profile 分组的容器编排：app / cache / mq
├── .env.example              # 容器化部署的环境变量模板
├── docs/                     # 部署手册、项目拆解与完整功能设计、接口清单、测试用例、ER图等论文素材
└── README.md
```

## 本地快速启动（开发模式）

```bash
# 1. 数据库（二选一）
docker compose up -d mysql                      # 方式 A：容器，首次自动建表+播种
# 方式 B：本机 MySQL 手动执行
#   mysql -uroot -p < smart-wms-backend/src/main/resources/sql/schema.sql
#   mysql -uroot -p < smart-wms-backend/src/main/resources/sql/data.sql
#   再依次执行同目录下的 upgrade_20261029.sql、upgrade_20261206.sql 与 upgrade_20261206_p4.sql
#   （2026-12-06 的两份作业线/通知脚本可重复执行；旧物联网升级脚本不再需要）

# 2. 后端（DeepSeek Key 走环境变量，不入库）
cd smart-wms-backend
DEEPSEEK_API_KEY=sk-xxxx ../tools/apache-maven-3.9.16/bin/mvn spring-boot:run
#   或本机已装 Maven：DEEPSEEK_API_KEY=sk-xxxx mvn spring-boot:run

# 3. 前端
cd smart-wms-frontend
pnpm install && pnpm dev                        # http://localhost:5173 （/api 已代理到 8080）
```

演示账号：**admin / 123456**（系统管理员）、**keeper / 123456**（仓管员）
接口文档：启动后端后访问 `http://localhost:8080/api/doc.html`

## 一键部署（演示 / 生产形态）

```bash
bash deploy/deploy-local.sh start                      # 本机：自动执行增量升级 SQL，再启动前端 dist + 后端 jar → http://127.0.0.1:4173
docker compose --profile app up -d --build             # 有 Docker 的机器：Nginx + 后端 + MySQL（首次自动执行全部升级脚本）→ http://localhost
docker compose --profile app --profile cache --profile mq up -d             # 再加 Redis、RabbitMQ
```

完整部署、profile 说明、Ollama 本地模型与常见问题见 [docs/部署手册.md](docs/部署手册.md)。

## 文档与论文素材（docs/）

- [部署手册.md](docs/部署手册.md)：三种部署形态、本机一键脚本、容器化 profile、双 Profile 启动、Nginx 部署、演示脚本、常见问题
- [项目拆解与完整功能设计.md](docs/项目拆解与完整功能设计.md)：对标课程大纲两张图的逐节点差距表、新增表结构、状态机、AI 工具与物联网设计、五阶段实施路线
- [接口清单.md](docs/接口清单.md)：精简后的 17 个 Controller、75 个接口及删除范围
- [接口核查报告.md](docs/接口核查报告.md)：44 个接口逐一实测记录、数量口径说明与本次优化项
- [测试用例表.md](docs/测试用例表.md)：45 条当前功能用例 + 对账 SQL + 非功能验证
- [系统架构图.md](docs/系统架构图.md)：对标 PDF 分层的 Mermaid 架构图与技术选型说明
- [ER图.md](docs/ER图.md)：26 张表逻辑关系 Mermaid 图与设计要点
- [演示截图/](docs/演示截图/)：登录、看板、主档、出入库、库存、AI 函数调用共 8 张 1280 宽截图
- [参考项目对比与优化报告.md](docs/参考项目对比与优化报告.md)：开源 WMS 调研对比、11 项实测缺陷修复记录（28 条回归断言）与后续路线

> 存量库升级：核心功能只需 `upgrade_20261029.sql`（只能执行一次）、`upgrade_20261206.sql` 和
> `upgrade_20261206_p4.sql`。旧库中的物联网、调拨和开放请求历史表会保留，但系统不再提供对应功能。

## 验收自测要点

- 库存与流水全量对账差异为 0（种子数据已预置对账场景，含差异为 0 的已审核盘点单）
- 超卖出库在业务预检与数据库条件扣减两层均被拦截并整单回滚
- 盘点：建单快照 → 录实盘 → 审核调库存写 PD 流水 → 对账仍为 0；盘亏不导致负库存
- 安全库存：低库存商品在工作台与库存页双入口可见，数量≤阈值标红
- SSE：另开标签页操作出入库/盘点，工作台无需刷新自动更新；无效 token 拒绝连接
- AI 问库存触发真实 SQL 函数调用，回答数字与库内一致；无关问题被礼貌拒绝
- 入库单可以「仅收货」停在待上架，上架弹窗用 AI 推荐库位回填后完成上架
- 出库单经波次开始拣货后，拣货页显示 AI 拣货路线，确认拣货后库位库存按实拣数量扣减
