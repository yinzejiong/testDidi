# AI 使用说明（AI_USAGE）

## 使用的工具

- **Qoder**（IDE 内置 AI 编程助手）：用于需求分析、方案对比、环境升级协助、代码实现、自动化测试编写、文档起草与验证。
- 辅助系统命令：`textutil`（解析 `机试.doc` 文本）、`curl`、`python3`（接口响应断言）等。

## AI 参与的环节

1. **需求分析与方案设计**
   - 解析 `机试.doc` 需求并整理 3 套前后端技术方案对比；在确定 Java + Vue3 后继续整理 3 套子方案，分析旧环境（Java 8 / Node 14 / npm 6）限制与升级影响。
   - 输出方案 B 的详细技术方案、版本调研与风险清单（R01–R25）、待确认决策点（D1–D11），在得到确认后才开始编码。
2. **环境升级（AI 协助操作）**
   - 诊断 Homebrew 升级受 CLT / git 版本限制的问题，改为下载官方发行包（Temurin JDK 21.0.13.1、Node 22.24.0、Maven 3.9.16）到 `/Users/yinzejiong/software` 并校验 SHA256/SHA512；未修改系统默认 Java 8 / Node 14，仅在 `scripts/env.sh` 会话级切换。
3. **代码实现**
   - 后端 Spring Boot 3.5.16 + MyBatis-Plus 3.5.19 + SQLite + Commons CSV + springdoc 的脚手架、解析器、校验引擎、持久化、导出、异常处理、CORS、SPA 转发，代码基本由 AI 生成。
   - 后端自动化测试（31 个用例）与测试夹具由 AI 生成，并实际运行通过。
   - 前端 Vue 3 + Vite + TypeScript + Ant Design Vue + Pinia + Vue Router 的全部页面、组件、状态管理、API 封装与样式由 AI 生成；`vue-tsc --noEmit && vite build` 通过。
   - 运行脚本（`scripts/env.sh`、`dev-backend.sh`、`dev-frontend.sh`、`build.sh`、`start.sh`）、`sample.csv`、`README.md` 与本文档由 AI 生成。
4. **验证**
   - AI 执行 `mvn test` / `mvn clean package`，修复编译与运行中发现的问题；
   - 启动单端口 fat jar 后使用 `curl` 验证上传、历史、下载、错误提示、重启持久化、SPA 路由回退、Swagger；
   - 使用浏览器自动化对页面进行端到端操作验证（上传 `sample.csv`、统计与表格断言、筛选、历史详情跳转与刷新、下载链接、缺列错误提示不新增历史）；另通过桌面尺寸布局测量确认表格列与统计卡片布局正常。

## AI 生成内容与人工判断的边界

- 所有实现代码（后端、前端、脚本、测试、文档初稿）均由 AI 根据用户确认的方案与 D1–D11 决策生成。
- 用户负责：确认技术选型（Java + Vue3、方案 B）、确认环境升级、审阅详细方案与风险清单后授权开始编码。
- AI 在实现过程中发现并修正的问题（均为实际运行验证后修复）：
  - 真实 HTTP 非 multipart 请求 `POST /api/uploads` 原先落入兜底异常返回 500，已补充 `HttpMediaTypeNotSupportedException` 处理，返回 400 `FILE_REQUIRED` 中文提示；同步补充集成测试。
  - Commons CSV 未闭合引号原始异常信息为英文内部文案，已转换为「第 N 行存在未闭合的引号，请检查引号是否成对闭合」并补充单测断言。
  - 清理了未使用的 import；修正了测试中不存在的 AssertJ 字节数组断言 API。

## 我对实现的理解与验证情况

以下内容我能够结合代码与测试说明：

- **CSV 解析**：`CsvFileParser` 先用严格 UTF-8 解码器识别非法编码并剥离 BOM，再用 Commons CSV 解析（保留空行以区分纯空白行与 `,, ` 数据行），随后校验表头必需三列（trim、大小写敏感）、重复列、数据行字段数一致性，返回按必需列原始顺序排列的列名与未清理原始行。
- **校验引擎**：`ValidationEngine` 是纯函数式逻辑，按「姓名必填 → 邮箱必填/格式」生成错误；只有无错误的记录才用清理后的邮箱小写参与去重，因此前面不合格的记录不会占用邮箱，重复记录错误中引用的 `N` 为首次通过校验记录的序号；邮箱输出保留原始大小写。
- **持久化与事务**：`UploadService.process` 先解析和校验，全部通过后才写入 `uploads` 与 `validation_records`，并由 `@Transactional` 保证异常时不产生部分数据；`HistoryService` 按 `uploaded_at DESC, id DESC` 返回历史并支持详情与导出；`CsvExportService` 依据上传时保存的 `columns_json` 还原列顺序，导出无 BOM 的 UTF-8 CSV。
- **前端交互**：`UploadPanel` 通过 `before-upload` 拦截手动上传并展示处理中状态与后端错误文案；`ResultPanel` 在前端完成筛选与分页，下载使用后端附件接口；`HistoryList` 与 `HistoryDetailView` 分别承载工作台历史列表与独立详情路由，刷新 `/history/:id` 由后端 `SpaForwardController` 转发到 `index.html`。
- **数据库**：SQLite 两表设计、`schema.sql` 幂等初始化、Hikari 单连接池控制本地写锁竞争。
- **验证证据**：后端 31 个自动化测试全部通过（解析 11、校验 8、导出 3、接口集成 9）；前端 `vue-tsc --noEmit` 与 `vite build` 通过；单端口构建后通过 `curl` 与浏览器端到端验证了上传、错误提示、筛选、下载、历史详情刷新与重启后历史可用性。

## 未使用 AI 的情况说明

- 未使用 AI 生成或修改 `机试.doc` 原始需求文档。
- 未让 AI 自动创建/推送远端 Git 仓库；按约定由使用者自行创建远端仓库并授权后推送。
- 运行数据文件（`backend/data/csv-validator.db`）由程序运行产生，不属于 AI 生成的源码内容。
