# 页面设计文档：主页（聊天室）

## 1) Layout（桌面优先）
- 框架：左右分栏 + 主内容区的纵向堆叠布局。
- 实现建议：CSS Grid 为主（两列：左侧信息栏 / 右侧聊天主区），聊天主区内部使用 Flexbox（顶部状态条 + 中部消息列表 + 底部输入区）。
- 间距：使用 8px 基线网格；主要容器 padding 24px；卡片间距 12–16px。
- 响应式：
  - ≥1024px：左栏固定宽度（如 320px），右侧自适应。
  - 768–1023px：左栏可折叠为抽屉（默认收起）。
  - <768px：单列布局（顶部显示 memoryId/状态，消息列表与输入区保持不变）。

## 2) Meta Information
- Title：AI 宠物助手｜聊天室
- Description：通过流式对话快速获得宠物相关建议，支持会话 memoryId 持续追问。
- Open Graph：
  - og:title = AI 宠物助手｜聊天室
  - og:description = SSE 流式对话 + memoryId 会话上下文

## 3) Global Styles（设计 Token）
- Background：#0B1220（深色）或 #F6F7FB（浅色）二选一，建议先固定单主题。
- Surface/Card：#111A2E（深色）/ #FFFFFF（浅色），圆角 12。
- Text：主文本 #E8EEF9（深色）/ #0F172A（浅色）；次级文本降低 30% 透明度。
- Accent（主色）：#4F46E5（按钮/高亮/链接）。
- Typography：
  - H1 20–24px/600
  - 正文 14–16px/400
  - 辅助信息 12–13px/400
- Button：
  - Primary：填充主色；hover 亮度 +6%；disabled 降低透明度并禁用交互。
  - Secondary：描边/弱化背景。
- Link：下划线仅在 hover 出现。
- 动效：
  - 消息追加滚动：平滑滚动到列表底部（可配置关闭）。
  - 状态切换：200ms ease-in-out。

## 4) Page Structure
- 顶层 Grid：
  - Left Panel（会话信息/接口信息）
  - Main Chat Area（消息 + 输入）

## 5) Sections & Components

### 5.1 顶部栏（Main Chat Area Header）
- 组件：
  - 页面标题："聊天室"
  - 状态徽标：连接中 / 生成中 / 已完成 / 失败
  - 次要操作："重试"（仅失败时显示）
- 交互：
  - 失败时点击重试：重新以相同 memoryId 发起 SSE 请求（请求体沿用最近一次 input，或提示你重新发送，以实现为准）。

### 5.2 消息列表（Chat Timeline）
- 布局：纵向列表，消息气泡最大宽度 70%。
- 消息单元（Message Bubble）：
  - role=user：右对齐，主色浅背景。
  - role=assistant：左对齐，卡片背景。
  - 时间戳（可选，默认弱化显示）。
- 流式展示：
  - 当 SSE `chunk` 到达：把 delta 追加到当前“生成中”的 assistant 气泡中。
  - 当 SSE `done`：移除“生成中”标识（例如小型 loading 点）。
  - 当 SSE `error`：在气泡下方展示错误文本，并提供重试入口。

### 5.3 输入区（Composer）
- 组件：
  - 多行输入框（textarea）：支持 Enter 发送、Shift+Enter 换行（可配置）。
  - 发送按钮：主按钮。
  - 辅助提示：例如“正在生成中时禁用发送”。
- 校验：
  - 空内容不可发送。
  - 发送后立即在消息列表追加 user 消息，同时创建 assistant 占位并进入流式渲染。

### 5.4 左侧信息栏（Session/Debug Panel）
- 卡片 1：会话信息
  - 字段：memoryId（等宽字体展示）
  - 操作：复制按钮（复制 memoryId）
  - 文案：说明“该标识用于恢复同一会话上下文”
- 卡片 2：请求摘要（基础排障）
  - 显示最近一次请求：
    - memoryId
    - 请求时间
    - 请求状态（成功/失败）
    - 失败错误码/信息（如果有）
  - 目的：让你能直观看到当前交互是否使用了预期 memoryId

### 5.5 空状态与异常状态
- 空状态（初次进入）：
  - 主文案："开始和宠物助手聊聊吧"
  - 次文案："系统将为你创建一个 memoryId 以保持上下文"
- 异常状态：
  - 顶部状态条提示错误
  - 消息列表中保留已接收内容，不回滚

## 6) 可访问性（最低要求）
- 所有按钮具备可读的 aria-label（复制、发送、重试）。
- 状态变化（生成中/失败）在视觉上清晰，并可通过文本体现。
- 键盘操作：输入框聚焦、Enter 发送（按规则）。
