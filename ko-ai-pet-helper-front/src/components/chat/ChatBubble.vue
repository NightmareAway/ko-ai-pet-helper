<script setup lang="ts">
import { computed } from 'vue'

type ChatRole = 'user' | 'assistant'

type ChatMessageState = 'streaming' | 'done' | 'error'

const props = defineProps<{
  role: ChatRole
  content: string
  state?: ChatMessageState
}>()

const isUser = computed(() => props.role === 'user')
</script>

<template>
  <div class="flex" :class="isUser ? 'justify-end' : 'justify-start'">
    <div
      class="max-w-[70%] rounded-2xl px-3.5 py-2.5 text-sm leading-6 shadow-sm"
      :class="
        isUser
          ? 'bg-indigo-500/20 text-zinc-50 ring-1 ring-inset ring-indigo-500/30'
          : 'bg-zinc-900 text-zinc-100 ring-1 ring-inset ring-zinc-800'
      "
    >
      <div class="whitespace-pre-wrap break-words">{{ content || (!isUser ? '...' : '') }}</div>
      <div v-if="!isUser" class="mt-1 flex items-center gap-2">
        <div
          v-if="state === 'streaming'"
          class="inline-flex items-center gap-1 rounded-full bg-indigo-500/15 px-2 py-0.5 text-[11px] text-indigo-200 ring-1 ring-inset ring-indigo-500/25"
        >
          <span class="inline-block h-1.5 w-1.5 animate-pulse rounded-full bg-indigo-300" />
          生成中
        </div>
        <div
          v-else-if="state === 'error'"
          class="inline-flex items-center gap-1 rounded-full bg-rose-500/15 px-2 py-0.5 text-[11px] text-rose-200 ring-1 ring-inset ring-rose-500/25"
        >
          失败
        </div>
        <div
          v-else-if="state === 'done'"
          class="inline-flex items-center gap-1 rounded-full bg-emerald-500/15 px-2 py-0.5 text-[11px] text-emerald-200 ring-1 ring-inset ring-emerald-500/25"
        >
          已完成
        </div>
      </div>
    </div>
  </div>
</template>

