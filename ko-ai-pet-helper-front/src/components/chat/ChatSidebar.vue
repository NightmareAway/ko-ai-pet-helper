<script setup lang="ts">
import { Copy, RefreshCw, Square } from 'lucide-vue-next'

defineProps<{
  memoryId: number
  statusLabel: string
  statusClass: string
  statusDetail: string
  canRetry: boolean
  canStop: boolean
}>()

defineEmits<{
  (e: 'copy'): void
  (e: 'retry'): void
  (e: 'stop'): void
}>()
</script>

<template>
  <aside class="space-y-4">
    <div class="rounded-xl border border-zinc-800 bg-zinc-900/60 p-4">
      <div class="flex items-center justify-between gap-3">
        <div>
          <div class="text-sm text-zinc-300">当前会话</div>
          <div class="mt-1 font-mono text-sm text-zinc-100">memoryId: {{ memoryId }}</div>
        </div>
        <button
          class="inline-flex h-9 items-center gap-2 rounded-lg border border-zinc-800 bg-zinc-900 px-3 text-sm text-zinc-200 transition hover:bg-zinc-800"
          type="button"
          aria-label="复制 memoryId"
          @click="$emit('copy')"
        >
          <Copy class="h-4 w-4" />
          复制
        </button>
      </div>
      <div class="mt-3 text-xs text-zinc-400">该标识用于区分不同对话会话，刷新页面会自动恢复。</div>
    </div>

    <div class="rounded-xl border border-zinc-800 bg-zinc-900/60 p-4">
      <div class="flex items-center justify-between gap-3">
        <div class="text-sm text-zinc-300">连接状态</div>
        <div class="inline-flex items-center rounded-full px-2.5 py-1 text-xs" :class="statusClass">
          {{ statusLabel }}
        </div>
      </div>
      <div v-if="statusDetail" class="mt-2 text-xs text-zinc-300">{{ statusDetail }}</div>
      <div class="mt-3 flex gap-2">
        <button
          class="inline-flex h-9 flex-1 items-center justify-center gap-2 rounded-lg border border-zinc-800 bg-zinc-900 px-3 text-sm text-zinc-200 transition hover:bg-zinc-800 disabled:cursor-not-allowed disabled:opacity-50"
          type="button"
          aria-label="重试"
          :disabled="!canRetry"
          @click="$emit('retry')"
        >
          <RefreshCw class="h-4 w-4" />
          重试
        </button>
        <button
          class="inline-flex h-9 flex-1 items-center justify-center gap-2 rounded-lg border border-zinc-800 bg-zinc-900 px-3 text-sm text-zinc-200 transition hover:bg-zinc-800 disabled:cursor-not-allowed disabled:opacity-50"
          type="button"
          aria-label="停止"
          :disabled="!canStop"
          @click="$emit('stop')"
        >
          <Square class="h-4 w-4" />
          停止
        </button>
      </div>
    </div>
  </aside>
</template>

