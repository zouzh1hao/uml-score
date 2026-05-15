const apiBase = String(import.meta.env.VITE_API_BASE || 'http://localhost:8080').replace(/\/$/, '')

// 统一处理 API 请求与错误消息
async function requestJson(path, options = {}) {
  const headers = options.body
    ? { 'Content-Type': 'application/json', ...(options.headers || {}) }
    : { ...(options.headers || {}) }
  const resp = await fetch(`${apiBase}${path}`, { ...options, headers })
  if (!resp.ok) {
    const text = await resp.text().catch(() => '')
    const message = text || `请求失败：${resp.status}`
    const err = new Error(message)
    err.status = resp.status
    throw err
  }
  if (resp.status === 204) return null
  return await resp.json()
}

export function fetchAssignments() {
  return requestJson('/api/assignments')
}

export function fetchAssignmentDetail(id) {
  return requestJson(`/api/assignments/${id}`)
}

export function fetchAssignmentSubmissions(id) {
  return requestJson(`/api/assignments/${id}/submissions`)
}

export function createAssignment(payload) {
  return requestJson('/api/assignments', {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

export function updateAssignment(id, payload) {
  return requestJson(`/api/assignments/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload)
  })
}

export function deleteAssignment(id) {
  return requestJson(`/api/assignments/${id}`, {
    method: 'DELETE'
  })
}

export function createSubmission(assignmentId, payload) {
  return requestJson(`/api/assignments/${assignmentId}/submissions`, {
    method: 'POST',
    body: JSON.stringify(payload)
  })
}

export function updateSubmission(id, payload) {
  return requestJson(`/api/assignments/submissions/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload)
  })
}

export function scoreUml(payload, signal) {
  return requestJson('/api/ai/score', {
    method: 'POST',
    body: JSON.stringify(payload),
    signal
  })
}

export function fetchModelCapabilities() {
  return requestJson('/api/models/capability')
}
