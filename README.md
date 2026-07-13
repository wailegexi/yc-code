<div align="center">

# YC Code Studio

<img src="yc-code-backend/docs/images/logo-ai.svg" alt="YC Code Studio Logo" width="140" />

**一个面向零代码场景的 AI 网站生成平台**

基于 LangChain4j 与 LangGraph4j 构建，支持 LangChain4j 工具调用模式生成代码与 Workflow 模式编排生成，覆盖「生成 → 修改 → 预览 → 部署」完整链路。

![license](https://img.shields.io/badge/license-MIT-blue.svg)
![Java](https://img.shields.io/badge/Java-21+-orange.svg)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-brightgreen.svg)
![Vue](https://img.shields.io/badge/Vue-3.x-42b883.svg)
![LangGraph4j](https://img.shields.io/badge/LangGraph4j-1.6.x-purple.svg)
![Redis](https://img.shields.io/badge/Redis-Session_+_Memory-red.svg)
![MySQL](https://img.shields.io/badge/MySQL-Event_Log-4479A1.svg)

[快速开始](#快速开始) • [核心能力](#核心能力) • [技术架构](#技术架构) • [缓存与限流](#缓存与限流) • [部署机制](#部署机制)

</div>

---

## 项目简介

YC Code 是一个以工程化为目标的 AI 代码生成平台。  
它不仅能生成网页代码，还能在生成过程中展示模型思考、工具调用过程，并将每一轮对话沉淀为可回放的结构化事件。

---

- 做了两种生成模式：`标准模式(LangChain4j)` 和 `工作流模式(LangGraph4j)`，同一入口可切换。
- 做了`智能路由`与`模型分层`：`HTML / 多文件（原生 CSS + JS）`走轻量模型；`Vue 工程化生成`走重模型与`推理模式`，并支持展示`推理过程`与`工具调用`。
- 做了`流式对话闭环`：`SSE`实时返回，前端边生成边展示。
- 做了`工具调用能力`：支持`读目录`、`读文件`、`写文件`、`改文件`、`删文件`、`退出`。
- 做了`工作流编排`：`图片并发收集` → `提示增强` → `智能选择路由` → `生成` → `质检` → `构建`。
- 做了`记忆系统`：`Redis`短期记忆 + `MySQL`长期事件日志，可回放可重建。
- 做了`过程可视化`：前端分层展示`思考过程`、`工具调用`、`最终回复`。
- 做了`本地部署闭环`：生成后自动构建并发布到本地可访问地址。
- 做了`可视化编辑`：在预览页点选元素，带`选择器`发起定点修改。
- 做了`接口限流保护`：基于 `Redis + Redisson` 的分布式限流，按用户 / IP / API 维度控制请求频率。

---

## 核心能力

### 1) LLM 工程能力

- 幂等防重：基于 `clientRequestId` 防止浏览器 SSE 自动重连造成重复请求LLM。
- 工作流编排：支持基于 `LangGraph4j` 对 LLM 行为进行工作流级编排（路由、生成、质检、构建）。
- 工具调用：支持多工具协同执行，完整保留工具请求与结果。
- 推理过程落库：支持思考内容（reasoning）与工具轨迹分层展示。
- 多模型配置：支持 OpenAI 兼容接口模型切换（如 DeepSeek / Qwen / GLM）。

### 2) 业务能力

- 智能生成：支持 HTML、多文件、Vue 项目多种代码生成类型。
- 精准修改：支持基于选择器的定点修改和 patch 应用。
- 可视化编辑：在预览 iframe 中选中元素并自动注入上下文提示。
- 一键部署：生成后自动部署到本地静态访问地址，并异步生成封面截图。
- 接口限流：对 AI 对话接口进行用户维度频控（当前 `10 次 / 60 秒`），防止高频请求冲击服务。
- 精选缓存：首页的精选应用分页结果写入 Redis（前 10 页缓存，TTL 5 分钟），并在精选数据变更时主动失效。

---

## 技术架构
![](yc-code-backend/docs/images/system.png)

---

## 核心业务流程
![](yc-code-backend/docs/images/system_flow.png)

---

## 工具清单

| 工具名       | 作用                       |
| ------------ | -------------------------- |
| `readDir`    | 读取目录结构               |
| `readFile`   | 读取文件内容               |
| `writeFile`  | 写入文件                   |
| `modifyFile` | 替换指定内容实现局部修改   |
| `deleteFile` | 删除文件（含重要文件保护） |
| `exit`       | 结束工具调用循环           |

---

## 记忆与事件系统

- `chat_history`：用户与 AI 的对话视图，便于历史展示。
- `chat_event_log`：记录每轮关键事件（用户消息、思考、工具请求、工具结果、最终回复）。
- Redis 作为短期会话记忆，MySQL 作为长期事实日志。
- 当 Redis 记忆丢失时，可从 `chat_event_log` 回放重建关键上下文。

---

## 缓存与限流

### 限流特性（Redisson 分布式限流）

- 基于 `@RateLimit` + AOP，对接口做统一限流。
- 支持三种维度：`USER`、`IP`、`API`（按注解参数切换）。
- 当前 AI 对话接口 `/app/chat/gen/code` 限流规则：`10 次 / 60 秒 / 用户`。
- 限流器 key 统一前缀 `rate_limit:`，并在 Redis 中设置 1 小时过期，避免长期脏 key 堆积。
- 超限后返回友好提示：`AI 对话请求过于频繁，请稍后再试`。

### 精选应用缓存特性（Redis Cache）

- 精选列表接口 `/app/good/list/page/vo` 使用缓存空间 `good_app_page`。
- 仅缓存前 10 页请求（`pageNum <= 10`），避免深页低频数据占用缓存。
- `good_app_page` 单独配置 TTL 为 5 分钟（默认缓存 TTL 为 30 分钟）。
- 发生精选数据变更时主动清理缓存，避免用户命中旧数据：
  - 管理员更新应用且涉及精选状态变化时清理。
  - 用户更新精选应用信息时清理。
  - 删除精选应用时清理。

### 缓存序列化策略

- key 使用字符串序列化；value 使用 JSON 序列化并携带类型信息。
- 禁用 `null` 值缓存，减少无效缓存污染。

---

## 部署机制

项目内置本地部署闭环：

- 代码生成目录：`tmp/code_output/{codeGenType}_{appId}`
- 部署目录：`tmp/code_deploy/{deployKey}`
- Vue 项目部署前自动执行构建（`npm install` + `npm run build`）
- 静态访问路由：`/api/static/{deployKey}/...`
- 部署完成后返回访问 URL，并异步更新应用封面截图

---

## 快速开始

### 环境要求

- JDK 21+
- Node.js 18+
- MySQL 8+
- Redis 6+

### 后端启动

```bash
./mvnw spring-boot:run
```

### 前端启动

```bash
cd yc-code-frontend
npm install
npm run dev
```

### 数据库准备

```
运行sql/create_table.sql
```

### 访问地址

- `http://localhost:5173/user/login`

---

## 模型配置

项目使用 OpenAI 兼容接口配置模型，默认支持流式与推理流式模型分离配置。  
可在 `application.yml` 中按模板切换模型供应商（DeepSeek / Qwen / GLM）。

---

## 项目截图

### 登录

![登录页](yc-code-backend/docs/images/login.png)

### 首页

![首页](yc-code-backend/docs/images/home_page.png)

### 应用对话生成页

![应用对话生成页](yc-code-backend/docs/images/chat_page.png)

### 可视化编辑模式

![可视化编辑模式](yc-code-backend/docs/images/element_select.png)

### 工具调用过程展示

![工具调用过程展示](yc-code-backend/docs/images/tool_page.png)

### 一键部署结果页

![一键部署结果页 1](yc-code-backend/docs/images/deploy.png)

---

## License

MIT

---

