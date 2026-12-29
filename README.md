# CSV 数据校验台

本地单用户 CSV 数据校验工具：上传 CSV 文件，后端逐条解析与校验，页面展示统计结果、明细表格并支持按校验结果筛选，可下载 `valid.csv` / `invalid.csv`，所有上传历史通过 SQLite 持久化保存，刷新页面或重启服务后仍可查看和重新下载。

## 代码仓库与下载地址

- GitHub 仓库：<https://github.com/yinzejiong/testDidi>（默认分支 `master`）
- Git 克隆：

  ```bash
  git clone https://github.com/yinzejiong/testDidi.git
  cd testDidi
  ```

- 直接下载压缩包：<https://github.com/yinzejiong/testDidi/archive/refs/heads/master.zip>

## 实际耗时与完成情况

- **实际耗时**：初版约 1 小时 40 分钟（14:57 开始需求分析与方案确认；15:30–15:48 下载并校验 JDK 21 / Node 22 / Maven 3.9；15:48–16:02 后端实现与测试；16:02–16:23 前端实现、构建与端到端验证；16:23–16:35 文档与 Git 提交）。之后按原始 `机试.doc` 逐条复核，补充重启持久化自动化测试、导出空值格式与历史时间排序稳定性改进、文档修订，约 20 分钟。
- **完成情况**：需求第 2–5 节列出的上传与处理状态、后端校验、统计/表格展示与筛选、valid.csv/invalid.csv 下载、历史列表/详情/重新下载、SQLite 持久化、异常处理、自动化测试与页面流程验证、全部提交物均已完成并通过；代码已推送至上述 GitHub 仓库。
- **未完成项**：无。

## 功能特性

- **上传与处理状态**：支持点击或拖拽上传 `.csv` 文件（UTF-8，最大 5MB），上传后显示处理中状态。
- **明确错误提示**：空文件、缺必需列、CSV 无法解析、非 `.csv`、非法编码、超过 5MB 等错误返回中文提示，且**不写入历史记录**。
- **逐条校验**：清理字段首尾空白，检查姓名/邮箱必填、邮箱格式、邮箱忽略大小写去重（仅对通过必填与格式校验的记录去重，无效记录不占用邮箱），支持单条记录多错误原因。
- **统计与表格**：展示总记录数、合格数、不合格数；表格列包含序号、清理后姓名/邮箱/部门、校验结果、全部错误原因；前端分页默认 20 条/页。
- **结果筛选**：支持 全部 / 合格 / 不合格 筛选（仅影响展示，不改变统计数据与下载内容）。
- **结果下载**：`valid.csv` 仅含合格记录三列并保留表头；`invalid.csv` 含原始三列 + `seq` + `errors` 并保留表头；仅表头文件也可成功处理（统计 0/0/0，下载仅表头）。
- **历史记录**：SQLite 保存文件名、上传时间、统计与明细；工作台按上传时间倒序展示，支持进入详情页查看与重新下载；Vue Router history 模式下刷新 `/history/:id` 不 404。
- **接口文档**：springdoc OpenAPI，`/swagger-ui/index.html` 与 `/v3/api-docs`。

## 技术栈

### 后端

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | Temurin 21.0.13.1 LTS | 运行与编译 |
| Spring Boot | 3.5.16 | Web / Validation / Test |
| MyBatis-Plus | 3.5.19（`mybatis-plus-spring-boot3-starter`） | 数据访问，自增主键、Lambda 查询 |
| SQLite JDBC | 3.55.0.0 | 本地文件数据库 |
| Apache Commons CSV | 1.14.1 | CSV 解析（导出使用标准 RFC 4180 转义） |
| springdoc-openapi | 2.10.3 | Swagger UI / OpenAPI |
| Maven | 3.9.16 | 构建与测试 |

说明：选择 Spring Boot 3.5.x 而不是 4.x，是为了与 MyBatis-Plus 3.5.x、springdoc 2.x 的生态版本保持稳定兼容；未使用 Lombok，实体与 DTO 均为显式代码。

### 前端

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| Vue | 3.5.48 | Composition API + `<script setup>` |
| Vite | 7.3.8 | 开发服务器与构建 |
| TypeScript | 5.9.3 / vue-tsc 3.4.5 | 严格模式类型检查 |
| Ant Design Vue | 4.2.6 | UI 组件（含 `@ant-design/icons-vue` 7.0.1） |
| Pinia | 3.0.4 | 状态管理（校验结果 / 历史记录） |
| Vue Router | 4.6.5 | history 路由：`/` 与 `/history/:id` |
| Axios | 1.23.0 | HTTP 请求与错误信息提取 |

## 目录结构

```
.
├── README.md
├── AI_USAGE.md
├── sample.csv                     # 示例数据（6 条：合格 3、不合格 3）
├── docs/screenshots/              # 页面验证截图（AI_USAGE 引用）
├── scripts/
│   ├── env.sh                     # 会话级 JDK 21 / Node 22 / Maven 3.9 环境
│   ├── dev-backend.sh             # 开发模式后端（8080）
│   ├── dev-frontend.sh            # 开发模式前端（5173，代理 /api）
│   ├── build.sh                   # 前端构建 + 嵌入后端静态资源 + 后端打包（含测试）
│   └── start.sh                   # 单端口启动 fat jar（http://localhost:8080）
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/example/csvvalidator/
│       │   │   ├── config/        # CORS、OpenAPI 配置
│       │   │   ├── controller/    # /api/uploads、/api/history、SPA 转发
│       │   │   ├── dto/           # 请求响应 VO
│       │   │   ├── entity/        # UploadDO、ValidationRecordDO
│       │   │   ├── exception/     # 统一错误码与全局异常处理
│       │   │   ├── mapper/        # MyBatis-Plus Mapper
│       │   │   ├── parser/        # 字节解码、CSV 解析、表头/结构校验
│       │   │   ├── service/       # 上传编排、历史查询、CSV 导出
│       │   │   └── validator/     # 纯校验引擎与结果模型
│       │   └── resources/
│       │       ├── application.yml
│       │       ├── schema.sql
│       │       └── static/        # 构建脚本生成的前端产物（不入库）
│       └── test/
│           ├── java/com/example/csvvalidator/
│           │   ├── parser/CsvFileParserTest.java
│           │   ├── validator/ValidationEngineTest.java
│           │   ├── service/CsvExportServiceTest.java
│           │   ├── service/RestartPersistenceTest.java
│           │   └── controller/ApiIntegrationTest.java
│           └── resources/fixtures/
│               ├── sample.csv
│               └── extra-cases.csv
└── frontend/
    ├── package.json
    ├── package-lock.json
    ├── vite.config.ts
    ├── tsconfig.json
    ├── index.html
    └── src/
        ├── api/                   # Axios 实例、上传/历史接口
        ├── components/            # 上传、统计卡片、结果面板、表格、下载、历史列表
        ├── router/                # 路由配置
        ├── stores/                # Pinia stores
        ├── styles/                # 全局样式
        ├── types/                 # TS 类型
        ├── utils/                 # 时间格式化
        ├── views/                 # 工作台、历史详情
        ├── App.vue
        └── main.ts
```

## 环境说明

本机原有默认环境为 Java 8 / Node 14 / 无 Maven，不满足 Spring Boot 3 + Vite 7 要求。已在不修改系统默认版本的情况下，将新版本安装到 `/Users/yinzejiong/software`：

- JDK 21：`/Users/yinzejiong/software/jdk-21/Contents/Home`
- Node 22（npm 10.9.9）：`/Users/yinzejiong/software/node-22/bin`
- Maven 3.9.16：`/Users/yinzejiong/software/maven-3.9/bin`

`scripts/env.sh` 仅在本地目录存在时于脚本会话内切换这些版本（不修改系统默认版本）；如果不存在 `/Users/yinzejiong/software` 下的目录，会自动回退到当前 `PATH` 中的版本。因此新克隆仓库在其他机器运行时，只需预先安装 JDK 21+、Node 22+、Maven 3.9+ 并加入 `PATH`，无需修改脚本。

首次下载 Maven / npm 依赖需要网络；如需代理，可在执行前设置 `http_proxy`、`https_proxy`，并为 Maven 设置：

```bash
export MAVEN_OPTS="-Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7897 -Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7897"
```

## 快速开始

### 方式一：单端口运行（推荐，交付形态）

```bash
./scripts/build.sh   # npm ci + 前端构建 + 拷贝 dist 到后端 static + mvn clean package（自动运行全部测试）
./scripts/start.sh   # 启动 backend/target/csv-validator.jar
```

访问：

- 应用页面：<http://localhost:8080/>
- Swagger UI：<http://localhost:8080/swagger-ui/index.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>

SQLite 数据文件默认位于 `backend/data/csv-validator.db`（`scripts/start.sh` 会切换到 `backend/` 目录启动）。可通过环境变量覆盖：

```bash
CSV_VALIDATOR_DB=/path/to/custom.db ./scripts/start.sh
```

### 方式二：前后端分离开发

```bash
# 终端 1：后端 8080
./scripts/dev-backend.sh

# 终端 2：前端 Vite 5173（/api、/swagger-ui、/v3/api-docs 代理到 8080）
./scripts/dev-frontend.sh
```

访问 <http://localhost:5173/>。后端 `WebConfig` 仅对 `http://localhost:5173`、`http://127.0.0.1:5173` 开放 `/api/**` 的 CORS。

### 运行自动化测试

```bash
cd backend
source ../scripts/env.sh
mvn test
```

前端类型检查与构建：

```bash
cd frontend
source ../scripts/env.sh
npm run type-check
npm run build
```

## 校验规则

### 文件与表头

1. 仅支持 `.csv` 扩展名（忽略大小写），单文件最大 5MB；文件必须为合法 UTF-8（允许开头带 UTF-8 BOM）。
2. 空文件、纯空白文件、非法 UTF-8、CSV 无法解析时返回可读错误，不保存历史。
3. 表头必须包含 `name`、`email`、`department`，**顺序不限、字段去除首尾空白后区分大小写精确匹配**。
4. 允许存在额外列（忽略其内容）；但每条数据记录的字段数必须与完整表头列数一致，否则视为 CSV 无法解析（`CSV_PARSE_ERROR`）。
5. 必需列在表头中重复出现视为 CSV 无法解析（`CSV_PARSE_ERROR`）。
6. 仅包含表头的文件为合法上传：统计 0/0/0，两个下载文件均只输出表头。

### 解析细节

- 支持标准 CSV 引号语法：引号内可包含逗号、可用 `""` 转义引号；未闭合引号会返回 `CSV_PARSE_ERROR` 并提示所在行。
- 忽略空行及仅含空白字符的物理行；但像 `,, ` 这样包含分隔符的数据行不会被忽略，仍按数据记录校验（各字段去空白后为空）。
- 数据记录按出现顺序从 1 开始编号（`seq`），空行不占序号。

### 字段清理与校验顺序

1. 对 `name`、`email`、`department` 分别去除首尾空白（按 Java `String.strip()` 的 Unicode 空白规则处理）；空或仅空白视为空。
2. 先检查姓名是否为空，再检查邮箱是否为空/格式：
   - 姓名必填错误：`姓名不能为空`
   - 邮箱必填错误：`邮箱不能为空`（邮箱为空时只报此错误，不再报格式错误）
   - 邮箱格式错误：`邮箱格式不正确`（正则 `^[^\s@]+@[^\s@]+\.[^\s@]+$`）
   - 姓名与邮箱同时存在问题时会同时列出两个错误，例如 `姓名不能为空；邮箱格式不正确`。
3. 仅对「通过必填与格式校验」的记录按清理后的邮箱忽略大小写去重，保留第一条；后续重复记录判为不合格，错误文案为 `邮箱重复（与第 N 条记录重复）`，其中 `N` 为首次通过校验记录的序号。此前已被判为不合格的记录不占用邮箱。
4. 多个错误原因在表格中用 `；` 拼接展示，`invalid.csv` 的 `errors` 列使用同样拼接规则。
5. 邮箱输出保留清理后的原始大小写（例如 `ZHANGSAN@example.com` 不会被转成小写）。
6. `department` 允许为空。

### 下载文件约定

- 编码 UTF-8，**不带 BOM**；标准 CSV 引号转义（值含逗号、引号或换行时自动加引号），行分隔符为 CRLF。
- `valid.csv`：表头为输入中三个必需列的原始相对顺序（额外列忽略），仅包含合格记录（清理后的值）。
- `invalid.csv`：表头为原始三个必需列（同样保持相对顺序）+ `seq` + `errors`，仅包含不合格记录。
- 响应头包含 `Content-Type: text/csv;charset=UTF-8` 与 `Content-Disposition: attachment; filename="valid.csv"` / `invalid.csv`。

### 示例 `sample.csv` 预期结果

根目录 [sample.csv](sample.csv) 共 6 条记录，预期统计：**总数 6 / 合格 3 / 不合格 3**。

| 序号 | 姓名 | 邮箱（清理后） | 部门 | 结果 | 错误原因 |
| --- | --- | --- | --- | --- | --- |
| 1 | 张三 | zhangsan@example.com | 研发 | 合格 | - |
| 2 | 李四 | lisi@example.com | 测试 | 合格 | - |
| 3 | 王五 | ZHANGSAN@example.com | 运营 | 不合格 | 邮箱重复（与第 1 条记录重复） |
| 4 | （空） | empty@example.com | 研发 | 不合格 | 姓名不能为空 |
| 5 | 赵六 | invalid-email | 财务 | 不合格 | 邮箱格式不正确 |
| 6 | 孙七,实习 | sunqi@example.com | 研发 | 合格 | - |

## 数据库设计（SQLite）

```sql
CREATE TABLE IF NOT EXISTS uploads (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    filename      TEXT    NOT NULL,
    uploaded_at   TEXT    NOT NULL,
    columns_json  TEXT    NOT NULL,   -- 必需三列在输入中的原始顺序
    total_count   INTEGER NOT NULL,
    valid_count   INTEGER NOT NULL,
    invalid_count INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS validation_records (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    upload_id  INTEGER NOT NULL,
    seq        INTEGER NOT NULL,
    name       TEXT    NOT NULL DEFAULT '',
    email      TEXT    NOT NULL DEFAULT '',
    department TEXT    NOT NULL DEFAULT '',
    is_valid   INTEGER NOT NULL,
    errors     TEXT    NOT NULL DEFAULT '[]',  -- JSON 数组
    FOREIGN KEY (upload_id) REFERENCES uploads (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_records_upload_seq ON validation_records (upload_id, seq);
```

- 启动时由 `spring.sql.init` 执行幂等建表脚本；`uploads.uploaded_at` 保存 ISO-8601 UTC 时间字符串，历史列表按 `uploaded_at DESC, id DESC` 排序。
- Hikari 连接池设置为单连接（`maximum-pool-size: 1`），避免 SQLite 本地文件并发写锁竞争。
- 上传处理使用 `@Transactional`：先完成解析与校验，再写入 `uploads` 与 `validation_records`，任何业务异常都不会留下半条历史。

## API 说明

统一错误响应结构：`{ "code": "ERROR_CODE", "message": "中文错误提示" }`。

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/api/uploads` | `multipart/form-data`，字段 `file`；成功返回 `UploadDetailVO`（含 `id`、文件名、上传时间、`stats`、`records`）并保存历史；失败返回错误且不写历史 |
| `GET` | `/api/history` | 历史摘要列表（按上传时间倒序） |
| `GET` | `/api/history/{id}` | 历史详情（统计 + 全部明细） |
| `GET` | `/api/history/{id}/download/valid.csv` | 下载合格记录 CSV |
| `GET` | `/api/history/{id}/download/invalid.csv` | 下载不合格记录 CSV |
| `GET` | `/v3/api-docs` | OpenAPI 文档 |

主要错误码：

| HTTP 状态 | code | 场景 |
| --- | --- | --- |
| 400 | `FILE_REQUIRED` | 未选择文件 / 缺少 `file` 字段 / 非 multipart 请求 |
| 400 | `INVALID_FILE_TYPE` | 扩展名不是 `.csv` |
| 400 | `EMPTY_FILE` | 空文件或纯空白文件 |
| 400 | `INVALID_ENCODING` | 非合法 UTF-8 |
| 400 | `MISSING_COLUMNS` | 缺少必需列（区分大小写） |
| 400 | `CSV_PARSE_ERROR` | 未闭合引号、字段数与表头不一致、重复必需列等 |
| 413 | `FILE_TOO_LARGE` | 文件超过 5MB |
| 400 | `INVALID_REQUEST` | 路径参数类型不正确等 |
| 404 | `HISTORY_NOT_FOUND` | 历史记录不存在（详情与下载） |
| 500 | `INTERNAL_ERROR` | 未预期异常 |

## 自动化测试

后端共 **32** 个自动化测试（JUnit 5 + AssertJ + MockMvc + 临时 SQLite 文件）：

| 测试类 | 数量 | 覆盖范围 |
| --- | --- | --- |
| `CsvFileParserTest` | 11 | 引号逗号、空行/纯空白行与 `,, ` 数据行、BOM、列顺序与额外列、仅表头、缺列（大小写敏感）、重复列、未闭合引号、字段数不一致、空文件、非法 UTF-8 |
| `ValidationEngineTest` | 8 | 样例 6/3/3 逐条断言、多错误组合、空邮箱只报必填、大小写与空白去重并保留原大小写、无效记录不占邮箱、仅格式有效记录参与去重、部门可空 |
| `CsvExportServiceTest` | 3 | valid 原始列顺序与逗号引号转义、invalid 增加 `seq`/`errors` 且空值不输出多余引号、仅表头导出 |
| `ApiIntegrationTest` | 9 | 上传样例与历史持久化、valid/invalid 下载内容与响应头、空行与逗号行、仅表头、各类失败不写历史、历史倒序/详情/404/非法 id、列顺序与额外列、BOM 与大写扩展名、OpenAPI 文档 |
| `RestartPersistenceTest` | 1 | 同一 SQLite 文件先后启动两个独立 Spring 上下文模拟服务重启，验证历史列表、详情与重新下载仍可用 |

最近一次执行 `mvn clean package` 的测试结果：

```text
Tests run: 32, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

构建脚本 `scripts/build.sh` 中的 `mvn clean package` 会自动执行全部测试；前端通过 `vue-tsc --noEmit` 严格类型检查与 `vite build` 验证。

### 手工/浏览器验证记录

- 单端口启动后，`/`、`/history/1` 刷新均返回 SPA 页面且正常加载详情；`/swagger-ui/index.html`、`/v3/api-docs` 返回 200。
- 使用 `sample.csv` 通过页面拖拽区上传：统计 6/3/3、明细与错误文案正确；筛选 合格/不合格/全部 分别展示 3/3/6 条；下载链接与内容正确。
- 上传缺少 `department` 的文件：页面展示中文错误提示，历史数量不增加。
- 重启服务后历史记录仍存在，旧记录的详情与 `valid.csv` 下载正常。
- 额外验证：6.7MB 文件返回 413 `FILE_TOO_LARGE`；非 multipart 请求返回 400 `FILE_REQUIRED`；未闭合引号提示具体行号；`invalid.csv` 空字段输出为空白而非 `""`。
- 浏览器验证截图：[上传结果与筛选](docs/screenshots/upload-result.png)、[缺少必需列错误提示](docs/screenshots/missing-column-error.png)。

## 关键设计决策与假设

| 编号 | 决策 |
| --- | --- |
| D1 | `valid.csv` 输出输入中必需三列的原始相对顺序；`invalid.csv` 为原三列 + `seq` + `errors` |
| D2 | 下载文件 UTF-8 无 BOM，标准引号转义 |
| D3 | 额外列忽略，但数据行字段数必须与完整表头列数一致，否则 `CSV_PARSE_ERROR` |
| D4 | 表头字段 trim 后区分大小写精确匹配 `name`/`email`/`department`；必需列重复视为解析错误 |
| D5 | 中文固定错误文案，多错误用全角 `；` 拼接；重复错误文案为 `邮箱重复（与第 N 条记录重复）` |
| D6 | 单文件最大 5MB，仅支持 `.csv` 扩展名（忽略大小写） |
| D7 | 路由使用 history 模式（`/`、`/history/:id`），后端转发 `/history/{id}` 到 `index.html`；同时提供 Vite 开发代理与单端口交付 |
| D8 | 表格前端分页默认 20 条/页；筛选与分页均为纯前端交互，不影响统计与下载 |
| D9 | 工作台展示上传、结果与历史列表，历史详情独立路由可分享/刷新 |
| D10 | 失败上传在解析/校验阶段直接抛业务异常，解析校验完成后才开启写库，保证不产生脏历史 |
| D11 | 分阶段规范提交，已推送到 GitHub 仓库 `https://github.com/yinzejiong/testDidi`（默认分支 `master`） |

## 已知问题与限制

- 仅面向本地单用户使用，无登录鉴权与多用户隔离；CORS 仅放行本机 Vite 开发端口。
- 历史记录仅支持查看与下载，未提供删除功能（需求未要求）。
- `≤ 1000 条` 为业务约定范围，服务端未硬性限制数据行数（仅限制文件大小 5MB）。
- 前端使用 Ant Design Vue 全量引入，JS 包体积约 1.6MB（gzip 约 507KB），本地使用无性能问题；如需优化可改为按需引入或路由懒加载。
- SQLite 数据文件保存在启动目录下（脚本启动为 `backend/data/csv-validator.db`），删除该文件会清空历史。
