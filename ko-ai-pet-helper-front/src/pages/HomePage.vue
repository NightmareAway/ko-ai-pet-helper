<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Send, WifiOff } from 'lucide-vue-next'
import ChatBubble from '@/components/chat/ChatBubble.vue'
import ChatSidebar from '@/components/chat/ChatSidebar.vue'
import { api } from '@/lib/http'
import {
  generateMemoryId,
  readMemoryIdFromStorage,
  readMemoryIdFromUrl,
  writeMemoryIdToStorage,
  writeMemoryIdToUrl,
} from '@/lib/memoryId'
import { streamSseText } from '@/lib/sse'

type ChatRole = 'user' | 'assistant'
type ChatStatus = 'idle' | 'connecting' | 'streaming' | 'done' | 'error'

type ChatMessage = {
  id: string
  role: ChatRole
  content: string
  createdAt: number
  state?: 'streaming' | 'done' | 'error'
}

function createId() {
  if ('randomUUID' in crypto) return crypto.randomUUID()
  return `${Math.random().toString(16).slice(2)}_${Date.now()}`
}

const memoryId = ref<number>(0)
const chatStatus = ref<ChatStatus>('idle')
const statusDetail = ref<string>('')

const messages = ref<ChatMessage[]>([])
const inputText = ref('')
const lastUserMessage = ref<string>('')

const messagesEl = ref<HTMLElement | null>(null)
let activeAbortController: AbortController | null = null

const canSend = computed(() => {
  const v = inputText.value.trim()
  if (!v) return false
  return chatStatus.value !== 'connecting' && chatStatus.value !== 'streaming'
})

const canRetry = computed(() => {
  return !!lastUserMessage.value && chatStatus.value !== 'connecting' && chatStatus.value !== 'streaming'
})

const canStop = computed(() => {
  return chatStatus.value === 'connecting' || chatStatus.value === 'streaming'
})

const statusLabel = computed(() => {
  if (chatStatus.value === 'idle') return '就绪'
  if (chatStatus.value === 'connecting') return '连接中'
  if (chatStatus.value === 'streaming') return '生成中'
  if (chatStatus.value === 'done') return '已完成'
  return '失败'
})

const statusClass = computed(() => {
  if (chatStatus.value === 'idle') return 'bg-zinc-800 text-zinc-200'
  if (chatStatus.value === 'connecting') return 'bg-indigo-500/20 text-indigo-200 border border-indigo-500/30'
  if (chatStatus.value === 'streaming') return 'bg-indigo-500/20 text-indigo-200 border border-indigo-500/30'
  if (chatStatus.value === 'done') return 'bg-emerald-500/15 text-emerald-200 border border-emerald-500/25'
  return 'bg-rose-500/15 text-rose-200 border border-rose-500/25'
})

function scrollToBottom() {
  const el = messagesEl.value
  if (!el) return
  el.scrollTop = el.scrollHeight
}

watch(
  () => messages.value.length,
  async () => {
    await nextTick()
    scrollToBottom()
  }
)

async function copyMemoryId() {
  try {
    await navigator.clipboard.writeText(String(memoryId.value))
    statusDetail.value = '已复制 memoryId'
    window.setTimeout(() => {
      if (statusDetail.value === '已复制 memoryId') statusDetail.value = ''
    }, 1200)
  } catch {
    statusDetail.value = '复制失败'
  }
}

function stopStreaming() {
  if (!activeAbortController) return
  activeAbortController.abort()
  activeAbortController = null
}

function markLatestAssistantState(state: ChatMessage['state']) {
  for (let i = messages.value.length - 1; i >= 0; i -= 1) {
    const m = messages.value[i]
    if (m.role === 'assistant') {
      m.state = state
      return
    }
  }
}

function appendAssistantDelta(delta: string) {
  for (let i = messages.value.length - 1; i >= 0; i -= 1) {
    const m = messages.value[i]
    if (m.role === 'assistant' && m.state === 'streaming') {
      m.content += delta
      return
    }
  }
}

async function startStream(userMessage: string) {
  stopStreaming()

  chatStatus.value = 'connecting'
  statusDetail.value = ''
  lastUserMessage.value = userMessage

  const assistantId = createId()
  messages.value.push({
    id: assistantId,
    role: 'assistant',
    content: '',
    createdAt: Date.now(),
    state: 'streaming',
  })

  const url = api.getUri({
    url: '/ai/chat',
    params: {
      memoryId: memoryId.value,
      message: userMessage,
    },
  })

  activeAbortController = new AbortController()

  await streamSseText({
    url,
    signal: activeAbortController.signal,
    onDelta: (delta) => {
      if (chatStatus.value === 'connecting') chatStatus.value = 'streaming'
      appendAssistantDelta(delta)
    },
    onDone: () => {
      activeAbortController = null
      if (chatStatus.value !== 'error') chatStatus.value = 'done'
      markLatestAssistantState(chatStatus.value === 'done' ? 'done' : 'error')
    },
    onError: (e) => {
      activeAbortController = null
      chatStatus.value = 'error'
      statusDetail.value = e instanceof Error ? e.message : '请求失败'
      markLatestAssistantState('error')
    },
  })
}

async function send() {
  const text = inputText.value.trim()
  if (!text) return
  if (!canSend.value) return

  messages.value.push({
    id: createId(),
    role: 'user',
    content: text,
    createdAt: Date.now(),
  })

  inputText.value = ''
  await startStream(text)
}

async function retry() {
  if (!canRetry.value) return
  await startStream(lastUserMessage.value)
}

function onComposerKeydown(e: KeyboardEvent) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
}

onMounted(() => {
  const fromUrl = readMemoryIdFromUrl()
  const fromStorage = readMemoryIdFromStorage()
  const initial = fromUrl ?? fromStorage ?? generateMemoryId()

  memoryId.value = initial
  writeMemoryIdToStorage(initial)
  writeMemoryIdToUrl(initial)
})

onBeforeUnmount(() => {
  stopStreaming()
})
</script>

<template>
  <div class="min-h-screen bg-zinc-950 text-zinc-100">
    <div class="mx-auto max-w-6xl p-4 md:p-6">
      <div class="grid grid-cols-1 gap-4 lg:grid-cols-[340px_1fr]">
        <ChatSidebar
          :memory-id="memoryId"
          :status-label="statusLabel"
          :status-class="statusClass"
          :status-detail="statusDetail"
          :can-retry="canRetry"
          :can-stop="canStop"
          @copy="copyMemoryId"
          @retry="retry"
          @stop="stopStreaming"
        />

        <main class="flex min-h-[calc(100vh-3rem)] flex-col overflow-hidden rounded-xl border border-zinc-800 bg-zinc-900/60">
          <header class="flex items-center justify-between gap-3 border-b border-zinc-800 px-4 py-3">
            <div>
              <div class="text-sm font-medium text-zinc-100">AI 宠物营养与医疗小助手</div>
              <div class="mt-0.5 text-xs text-zinc-400">通过 SSE 流式实时展示助手回复</div>
            </div>
            <div class="flex items-center gap-2 text-xs text-zinc-400">
              <WifiOff v-if="chatStatus === 'error'" class="h-4 w-4 text-rose-300" />
              <span>{{ statusLabel }}</span>
            </div>
          </header>

          <section ref="messagesEl" class="flex-1 overflow-y-auto px-4 py-4">
            <div v-if="messages.length === 0" class="mx-auto mt-10 max-w-md text-center">
              <div class="text-sm font-medium text-zinc-200">开始和宠物助手聊聊吧</div>
              <div class="mt-2 text-xs leading-5 text-zinc-400">
                你可以询问宠物饮食搭配、常见疾病、用药注意事项等。系统会自动创建并复用当前 memoryId。
              </div>
            </div>

            <div v-else class="space-y-3">
              <ChatBubble v-for="m in messages" :key="m.id" :role="m.role" :content="m.content" :state="m.state" />
            </div>
          </section>

          <footer class="border-t border-zinc-800 px-4 py-3">
            <div class="flex items-end gap-3">
              <textarea
                v-model="inputText"
                class="min-h-[44px] flex-1 resize-none rounded-xl border border-zinc-800 bg-zinc-950/30 px-3 py-2 text-sm text-zinc-100 outline-none ring-0 placeholder:text-zinc-500 focus:border-indigo-500/50 focus:ring-2 focus:ring-indigo-500/20"
                placeholder="输入你的问题（Enter 发送，Shift+Enter 换行）"
                rows="2"
                @keydown="onComposerKeydown"
              />
              <button
                class="inline-flex h-11 items-center gap-2 rounded-xl bg-indigo-500 px-4 text-sm font-medium text-white transition hover:bg-indigo-400 disabled:cursor-not-allowed disabled:opacity-50"
                type="button"
                aria-label="发送"
                :disabled="!canSend"
                @click="send"
              >
                <Send class="h-4 w-4" />
                发送
              </button>
            </div>
          </footer>
        </main>
      </div>
    </div>
  </div>
</template>
