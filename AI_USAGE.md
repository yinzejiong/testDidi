# AI 使用说明（AI_USAGE）

## 使用的 AI 工具

- **Qoder**（IDE 内置 AI 编程助手）：需求拆解、技术方案对比、环境升级协助、代码生成、自动化测试编写、文档起草与验证。
- 辅助命令：`textutil` 读取 `机试.doc`；`curl` / `python3` 做接口响应断言；浏览器自动化走页面流程并截图。

## 任务推进方式

1. **先方案后编码**：解析需求后先给 3 套前后端方案对比；选定 Java + Vue3 后再给 3 套子方案；选定方案 B 后先输出风险清单（R01–R25）与待确认决策（D1–D11），确认后才编码。
2. **环境升级**：原机为 Java 8 / Node 14 / 无 Maven，不满足 Spring Boot 3 + Vite 7。AI 协助下载官方 Temurin JDK 21.0.13.1、Node 22.24.0、Maven 3.9.16 到 `/Users/yinzejiong/software` 并校验 SHA256/SHA512；`scripts/env.sh` 仅在脚本会话内切换版本，不改系统默认环境。
3. **编码实现**：按确认的 D1–D11 生成后端（解析、校验、SQLite 持久化、导出、异常处理）、前端（工作台、筛选、下载、历史列表/详情）、脚本、测试与文档初稿。
4. **验证迭代**：运行 `mvn test` / `mvn clean package`、`vue-tsc --noEmit && vite build`、单端口 `curl` 验收和浏览器端到端操作；发现问题后修复并回归。

## 真实关键交互与修改记录

1. **需求与决策确认**
   - 用户：先要求「整理 3 份不同的前后端技术实现方案让我选择」，随后选择 Java + Vue3；在给出方案 B 后要求「标记所有风险点让我确认后才能开始编码」，确认后指示「帮我编码实现并完成所有自动化测试，遇到不确定的情况请询问我」。
   - 处理：实现严格遵循确认的 D1–D11（如 `valid.csv` 三列原始顺序、`invalid.csv` 增加 `seq`/`errors`、UTF-8 无 BOM、额外列忽略但字段数不一致判解析失败、失败上传不写历史）。
2. **非 multipart 上传返回 500 的定位与修复**
   - 复现：单端口启动后执行 `curl -X POST http://localhost:8080/api/uploads`，实际返回 `{"code":"INTERNAL_ERROR",...}` / HTTP 500。
   - 原因：`@PostMapping(consumes = multipart/form-data)` 的 `HttpMediaTypeNotSupportedException` 落入兜底异常处理。
   - 修复：在 `GlobalExceptionHandler` 增加该异常处理，返回 400 `FILE_REQUIRED` 与中文提示；在 `ApiIntegrationTest` 补充 JSON 请求断言。重跑 `mvn clean package` 后再次 `curl` 验证返回 400 中文提示。
3. **CSV 未闭合引号错误文案优化**
   - 复现：上传未闭合引号文件返回 `CSV 解析失败：org.apache.commons.csv.CSVException: (startline 2) EOF reached before encapsulated token finished`，暴露英文内部异常。
   - 修复：在 `CsvFileParser` 中识别该异常并转换为「第 2 行存在未闭合的引号，请检查引号是否成对闭合」，同步修改 `CsvFileParserTest` 断言；重新构建后 `curl` 复测确认。
4. **编译错误处理**：集成测试最初使用 `assertThat(bytes).doesNotStartWith((byte) 0xEF, ...)`，编译报错（AssertJ 无该 API）；改为断言 UTF-8 字符串不以 `\uFEFF` 开头后测试通过。

## 如何检查结果

- **自动化测试**：`mvn clean package` 执行 32 个测试全部通过——`CsvFileParserTest` 11、`ValidationEngineTest` 8、`CsvExportServiceTest` 3、`ApiIntegrationTest` 9、`RestartPersistenceTest` 1（用同一 SQLite 文件启动两个 Spring 上下文模拟重启，验证历史、详情、下载仍可用）。
- **接口验收**：`curl` 验证样例统计 6/3/3、筛选 3/3/6、valid/invalid 下载内容与响应头、空文件/缺列/未闭合引号/非法 UTF-8/超大文件/非 multipart 的错误提示、重启后历史与下载可用、`/history/:id` 刷新回退与 Swagger。
- **页面验收**：浏览器自动化完成 首页加载 → 历史详情跳转与刷新 → 上传 `sample.csv` → 统计/表格/筛选断言 → 下载链接检查 → 上传缺列文件错误提示且历史不增加；另用 1440×900 嵌入视口测量确认桌面布局无重叠。
- **截图**：<img src="docs/screenshots/upload-result.png" alt="上传结果与筛选" width="280" /> <img src="docs/screenshots/missing-column-error.png" alt="缺少必需列错误提示" width="280" />
- **复核修订**：逐条对照 `机试.doc` 复核时，修正了导出空值输出（不再输出 `""`）、历史时间固定为毫秒精度 UTC 字符串（保证倒序稳定）、`env.sh` 在非本机环境回退 `PATH`，并新增重启持久化自动化测试。

## AI 生成内容的边界

- 全部实现代码、测试、脚本与文档初稿由 AI 生成；用户负责确认技术选型、方案/风险清单与决策点并授权编码。
- 未让 AI 修改原始 `机试.doc`；未让 AI 创建或推送远端 Git 仓库（待使用者提供远端仓库地址并授权）。
- 实际耗时、测试计数等文档数据均来自本次实际执行结果；详细说明见 [README.md](README.md)。
