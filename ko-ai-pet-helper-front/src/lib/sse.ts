type StreamSseOptions = {
  url: string
  signal: AbortSignal
  onDelta: (delta: string) => void
  onError: (error: unknown) => void
  onDone: () => void
}

function parseEventData(data: string) {
  const trimmed = data.trim()
  if (!trimmed) return ''

  if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
    try {
      const parsed: unknown = JSON.parse(trimmed)
      if (
        parsed &&
        typeof parsed === 'object' &&
        'delta' in parsed &&
        typeof (parsed as { delta?: unknown }).delta === 'string'
      ) {
        return (parsed as { delta: string }).delta
      }
    } catch {
      return data
    }
  }

  return data
}

function parseSseEvent(rawEvent: string) {
  const lines = rawEvent.split('\n')
  const dataLines: string[] = []

  for (const line of lines) {
    if (!line) continue
    if (line.startsWith('data:')) {
      dataLines.push(line.slice('data:'.length).replace(/^\s*/, ''))
    }
  }

  if (!dataLines.length) return null
  return dataLines.join('\n')
}

export async function streamSseText({ url, signal, onDelta, onError, onDone }: StreamSseOptions) {
  try {
    const res = await fetch(url, {
      method: 'GET',
      headers: {
        Accept: 'text/event-stream',
      },
      signal,
    })

    if (!res.ok) {
      onError(new Error(`SSE request failed: ${res.status} ${res.statusText}`))
      return
    }

    const body = res.body
    if (!body) {
      onError(new Error('SSE response has no body'))
      return
    }

    const reader = body.getReader()
    const decoder = new TextDecoder('utf-8')

    let buffer = ''

    let isDone = false
    while (!isDone) {
      const { done, value } = await reader.read()
      isDone = done
      if (done) break

      const chunk = decoder.decode(value, { stream: true })
      buffer += chunk.replace(/\r\n/g, '\n')

      let idx = buffer.indexOf('\n\n')
      while (idx !== -1) {
        const rawEvent = buffer.slice(0, idx)
        buffer = buffer.slice(idx + 2)

        const data = parseSseEvent(rawEvent)
        if (data) {
          const delta = parseEventData(data)
          if (delta) onDelta(delta)
        }

        idx = buffer.indexOf('\n\n')
      }
    }

    const last = parseSseEvent(buffer)
    if (last) {
      const delta = parseEventData(last)
      if (delta) onDelta(delta)
    }

    onDone()
  } catch (e) {
    if (e instanceof DOMException && e.name === 'AbortError') {
      onDone()
      return
    }

    onError(e)
  }
}

