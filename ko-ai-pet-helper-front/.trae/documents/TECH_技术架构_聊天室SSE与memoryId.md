## 1.Architecture design
```mermaid
graph TD
  A["User Browser"] --> B["React Frontend Application"]
  B --> C["Backend API (Node.js/Express)"]
  C --> D["Supabase (PostgreSQL)"]
  C --> E["LLM API Service"]

  subgraph "Frontend Layer"
    B
  end

  subgraph "Backend Layer"
    C
  end

  subgraph "Data Layer (Provided by Supabase)"
    D
  end

  subgraph "External Services"
    E
  end
```

## 2.Technology Description
- Frontend: React@18 + TypeScript + vite + SSE (EventSource / fetch + ReadableStream)
- Backend: Node.js + Express（提供会话创建、SSE 流式对话转发、接口契约）
- Database: Supabase (PostgreSQL)

## 3.Route definitions
| Route | Purpose |
|-------|---------|
| / | 主页聊天室：展示消息、输入发送、展示 memoryId、消费 SSE 流式内容 |

## 4.API definitions (If it includes backend services)

### 4.1 TypeScript shared types
```ts
export type UUID = string;

export type SessionDTO = {
  memoryId: string; // 会话上下文标识，由后端生成
  createdAt: string; // ISO
};

export type ChatMessageRole = "user" | "assistant";

export type ChatMessageDTO = {
  id: UUID;
  memoryId: string;
  role: ChatMessageRole;
  content: string;
  createdAt: string; // ISO
};

export type CreateSessionResponse = SessionDTO;

export type ChatStreamRequest = {
  memoryId: string;
  input: string;
};

export type ErrorResponse = {
  error: {
    code: string;
    message: string;
  };
};
```

### 4.2 会话创建：memoryId 生成
```
POST /api/sessions
```
Request:
| Param Name | Param Type | isRequired | Description |
|-----------|------------|------------|-------------|
| (none) | - | - | 由后端生成 memoryId |

Response (200):
| Param Name | Param Type | Description |
|-----------|------------|-------------|
| memoryId | string | 会话上下文标识 |
| createdAt | string | ISO 时间 |

Example response:
```json
{
  "memoryId": "mem_01J...",
  "createdAt": "2026-03-22T10:00:00.000Z"
}
```

### 4.3 SSE 流式对话接口（核心）
```
POST /api/chat/stream
```
Headers:
| Header | Value | Description |
|--------|-------|-------------|
| Accept | text/event-stream | 声明 SSE |
| Content-Type | application/json | 请求体 JSON |

Request body:
| Param Name | Param Type | isRequired | Description |
|-----------|------------|------------|-------------|
| memoryId | string | true | 会话标识（用于恢复上下文） |
| input | string | true | 你输入的消息 |

SSE event 约定（推荐最小集）：
- `event: chunk`：增量内容片段
  - `data: {"delta":"..."}`
- `event: done`：本次生成结束
  - `data: {"ok":true}`
- `event: error`：错误
  - `data: {"code":"...","message":"..."}`

SSE 示例：
```text
event: chunk
data: {"delta":"你好，"}

event: chunk
data: {"delta":"我可以帮你..."}

event: done
data: {"ok":true}

```

行为约定（前后端一致）：
- 后端必须在同一条请求内持续输出 `chunk`，直至 `done` 或 `error`。
- 前端把所有 `chunk.delta` 依序拼接成单条“助手消息”的最终内容。
- 断连/失败时，前端可用相同 `memoryId` 重新发起请求；是否支持“从断点续传”由实现决定（默认不要求）。

## 5.Server architecture diagram (If it includes backend services)
```mermaid
graph TD
  A["Client / Frontend"] --> B["Controller Layer (Sessions/Chat)"]
  B --> C["Service Layer (MemoryId + Stream Orchestrator)"]
  C --> D["Repository Layer (Supabase SDK)"]
  D --> E["Supabase Database"]
  C --> F["LLM Provider Client"]

  subgraph "Server"
    B
    C
    D
  end
```

## 6.Data model(if applicable)

### 6.1 Data model definition
```mermaid
erDiagram
  CHAT_SESSION ||--o{ CHAT_MESSAGE : contains

  CHAT_SESSION {
    string memory_id
    datetime created_at
    datetime updated_at
  }

  CHAT_MESSAGE {
    string id
    string memory_id
    string role
    string content
    datetime created_at
  }
```

### 6.2 Data Definition Language
Chat sessions (chat_sessions)
```sql
-- create table
CREATE TABLE chat_sessions (
  memory_id VARCHAR(128) PRIMARY KEY,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),
  updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- basic access
GRANT SELECT ON chat_sessions TO anon;
GRANT ALL PRIVILEGES ON chat_sessions TO authenticated;
```

Chat messages (chat_messages)
```sql
-- create table
CREATE TABLE chat_messages (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  memory_id VARCHAR(128) NOT NULL,
  role VARCHAR(32) NOT NULL CHECK (role IN ('user','assistant')),
  content TEXT NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- index
CREATE INDEX idx_chat_messages_memory_id_created_at ON chat_messages(memory_id, created_at);

-- basic access
GRANT SELECT ON chat_messages TO anon;
GRANT ALL PRIVILEGES ON chat_messages TO authenticated;
```
