<template>
  <div class="card">
    <div class="card-header">
      <h2 class="card-title">上传模型文件</h2>
      <div class="card-subtitle">提交UML模型，支持多种大语言模型评分</div>
    </div>
    <div class="card-body">
      <div class="grid-3 mb-16" style="margin-top: 0;">
        <div>
          <label class="muted label-block">选择作业类型</label>
          <select class="input" v-model="selectedType">
            <option :value="null" disabled>请选择类型</option>
            <option value="usecase">用例图</option>
            <option value="class">类图</option>
            <option value="sequence">顺序图</option>
          </select>
        </div>
        <div>
          <label class="muted label-block">选择作业</label>
          <select class="input" v-model="selectedAssignmentId" :disabled="!selectedType">
            <option :value="null" disabled>{{ selectedType ? '请选择作业' : '请先选择类型' }}</option>
            <option v-for="a in filteredAssignments" :key="a.id" :value="a.id">{{ a.name }}</option>
          </select>
        </div>
        <div>
          <label class="muted label-block">选择评分模型</label>
          <select class="input" v-model="selectedModel">
            <option :value="null" disabled>请选择模型</option>
            <option value="DeepSeek">DeepSeek</option>
            <option value="OpenAI">OpenAI (GPT-5.4 Nano)</option>
            <option value="Google Gemini">Google Gemini (3.1 Flash Lite)</option>
            <option value="Qwen">Qwen</option>
          </select>
        </div>
      </div>
      <div v-if="selectedAssignment" class="mb-12">
        <span class="pill">作业：{{ selectedAssignment.name }}</span>
        <div class="list mt-8">
          <div class="list-item" v-for="r in previewRules" :key="'p-'+r.id">
            <span>{{ r.text }}</span>
          </div>
        </div>
      </div>
      <div class="mb-24">
        <label class="muted label-block">上传文件</label>
        <div class="upload-area" @click="$refs.fileInput.click()" @dragover.prevent @drop.prevent="onDrop">
          <input ref="fileInput" type="file" accept="*/*" @change="onFileChange" style="display: none">
          <div v-if="!fileName" class="upload-placeholder">
            <div class="icon-upload">📁</div>
            <div class="text-primary fw-600">点击或拖拽上传文件</div>
            <div class="muted text-12 mt-4">支持图片格式（.png, .jpg）或 PlantUML 文本文件</div>
          </div>
          <div v-else class="upload-file-info">
            <div class="file-icon">📄</div>
            <div class="flex-1">
              <div class="fw-600">{{ fileName }}</div>
              <div class="text-12 muted">
                <span v-if="studentName">学生：{{ studentName }} ({{ studentNo }})</span>
                <span v-else>文件已就绪</span>
              </div>
            </div>
            <button class="btn btn-ghost p-8" @click.stop="clearFile">✕</button>
          </div>
        </div>
      </div>
      <div v-if="fileName" class="mb-24">
        <div class="info-badges">
          <span class="pill">已选择</span>
          <span class="pill ml-8" v-if="selectedModel">模型：{{ selectedModel }}</span>
          <span class="pill ml-8" v-if="selectedAssignment">作业：{{ selectedAssignment.name }}</span>
        </div>
      </div>
      <div class="inline mb-12">
        <button class="btn btn-primary btn-lg w-full justify-center" @click="simulateScore" :disabled="disabledScore || isScoring">
          <span v-if="isScoring">正在评分，请稍等...</span>
          <span v-else>开始评分</span>
        </button>
      </div>
      <div v-if="score !== null" class="mt-8">
        <div class="inline justify-between w-full">
          <div class="score">
            <span>评分</span>
            <span>{{ score }}</span>
          </div>
          <div class="inline gap-8">
            <div class="pill">{{ levelText }}</div>
            <div class="pill" v-if="selectedModel">模型：{{ selectedModel }}</div>
          </div>
        </div>
        <div class="progress mt-12">
          <div class="progress-bar" :style="{ width: score + '%' }"></div>
        </div>
        <div class="card mt-12">
          <div class="card-header">
            <h3 class="card-title">评价样例</h3>
            <div class="card-subtitle">基于规则与模型生成</div>
          </div>
          <div class="card-body">
            <div class="muted">{{ evaluationText }}</div>
          </div>
        </div>
        <div class="mt-16 grid gap-12">
          <div class="card" v-if="deductionPoints.length">
            <div class="card-header">
              <h3 class="card-title">扣分点</h3>
              <div class="card-subtitle">模型识别的主要问题</div>
            </div>
            <div class="card-body">
              <div class="list">
                <div class="list-item" v-for="(d, i) in deductionPoints" :key="'dp-'+i">
                  <span>{{ d }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="inline mt-12">
          <button class="btn btn-primary" @click="commitScore" :disabled="commitDisabled">提交</button>
          <span class="muted">提交当前评分记录</span>
        </div>
      </div>
    </div>
  </div>
  <div v-if="showSuccess" class="modal-backdrop">
    <div class="card max-420 dialog">
      <div class="card-header inline justify-between w-full">
        <h3 class="card-title">提交成功</h3>
        <button class="btn" @click="closeSuccess">关闭</button>
      </div>
      <div class="card-body">
        <div class="grid gap-12">
          <div>已提交该作业的最终评分：{{ score }} 分</div>
          <div class="muted">记录已添加到近期作业，可在列表中查看。</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { scoreUml } from '../api'
import { assignments, addAssignmentRecord, updateAssignmentRecord, setLastScoreResult, loadAssignments, loadAssignmentDetail } from '../store/assignments'
const router = useRouter()
const fileName = ref('')
const score = ref(null)
const selectedModel = ref(null)
const selectedType = ref(null)
const fileInput = ref(null)
const selectedAssignmentId = ref(null)
const filteredAssignments = computed(() => {
  if (!selectedType.value) return []
  return assignments.value.filter(a => a.type === selectedType.value)
})
const selectedAssignment = computed(() => assignments.value.find(a => a.id === selectedAssignmentId.value) || null)
const studentNo = ref('')
const studentName = ref('')
const gainRules = ref([])
const deductRules = ref([])
const evaluationText = ref('')
const fileText = ref('')
const fileImage = ref('')
const fileAudio = ref('')
const fileMimeType = ref('')
const deductionPoints = ref([])
const modelResponseJson = ref('')
const isScoring = ref(false)
const disabledScore = computed(() => !fileName.value || !selectedAssignmentId.value || !selectedModel.value)
const commitDisabled = computed(() => disabledScore.value || score.value === null)
const showSuccess = ref(false)
const currentRecordId = ref('')
const levelText = computed(() => {
  const s = score.value || 0
  if (s >= 90) return '优秀'
  if (s >= 75) return '良好'
  if (s >= 60) return '合格'
  return '待提升'
})
function findRuleItemId(title) {
  const items = selectedAssignment.value?.ruleItems || []
  const t = String(title || '').trim()
  if (!t) return null
  const found = items.find(it => String(it.title || '').trim() === t)
  return found?.id ?? null
}
function normalizeRuleName(t) {
  const n = String(t).trim()
  if (!n) return ''
  if (n.includes('命名')) return '命名规范'
  if (n.includes('注释')) return '文档与注释'
  if (n.includes('可扩') || n.includes('扩展')) return '可扩展性'
  if (n.includes('层次')) return '层次结构清晰'
  if (n.includes('模式') || n.includes('设计模式')) return '模式应用'
  if (n.includes('完整')) return '结构完整性'
  if (n.includes('关系')) return '关系正确性'
  if (n.includes('合理')) return '设计合理性'
  if (n.includes('约束')) return '约束'
  if (n.includes('多重')) return '多重性'
  return n
}
function parseAssignmentRules(text) {
  // 将规则文本转换为统一的计分条目列表
  let json = null
  try {
    json = JSON.parse(String(text || '').trim())
  } catch {}
  if (json && Array.isArray(json.items)) {
    const items = json.items.map((it, i) => ({ id: i + 1, text: it.title || `规则${i + 1}`, weight: 1 }))
    const sum = items.reduce((a, b) => a + b.weight, 0) || 1
    const scaled = items.map(it => ({ id: it.id, text: it.text, points: Math.round(it.weight / sum * 100) }))
    const fix = 100 - scaled.reduce((a, b) => a + b.points, 0)
    if (scaled.length) scaled[scaled.length - 1].points += fix
    return scaled
  }
  const raw = String(text || '').split(/[;；，,、\s]+/).map(v => String(v).trim()).filter(v => v)
  const uniq = []
  for (const r of raw) {
    const t = selectedAssignment.value?.type
    const rawTypes = ['usecase', 'class', 'sequence']
    const name = (rawTypes.includes(t)) ? r : normalizeRuleName(r)
    if (!uniq.includes(name)) uniq.push(name)
  }
  const baseMap = {
    '结构完整性': 25,
    '关系正确性': 20,
    '设计合理性': 18,
    '命名规范': 16,
    '文档与注释': 12,
    '可扩展性': 9,
    '约束': 10,
    '层次结构清晰': 12,
    '多重性': 8,
    '模式应用': 10
  }
  const items = (uniq.length ? uniq : ['结构完整性','关系正确性','命名规范','注释要求'].map(v => {
    const t = selectedAssignment.value?.type
    const rawTypes = ['usecase', 'class', 'sequence']
    return rawTypes.includes(t) ? v : normalizeRuleName(v)
  })).map((name, i) => {
    const w = baseMap[name] ?? 10
    return { id: i + 1, text: name, weight: w }
  })
  const sum = items.reduce((a, b) => a + b.weight, 0) || 1
  const scaled = items.map(it => ({ id: it.id, text: it.text, points: Math.round(it.weight / sum * 100) }))
  const fix = 100 - scaled.reduce((a, b) => a + b.points, 0)
  if (scaled.length) scaled[scaled.length - 1].points += fix
  return scaled
}
const previewRules = computed(() => parseAssignmentRules(selectedAssignment.value?.rules || ''))
async function onFileChange(e) {
  const f = e.target.files?.[0]
  if (!f) {
    fileName.value = ''
    return
  }
  const parsed = parseStudentFromFileName(f.name)
  if (!parsed) {
    alert('文件名格式必须为“学号-姓名”')
    if (fileInput.value) fileInput.value.value = ''
    fileName.value = ''
    return
  }
  studentNo.value = parsed.no
  studentName.value = parsed.name
  fileName.value = f.name
  score.value = null
  gainRules.value = []
  deductRules.value = []
  evaluationText.value = ''
  fileText.value = ''
  fileImage.value = ''
  fileAudio.value = ''
  fileMimeType.value = ''
  deductionPoints.value = []
  modelResponseJson.value = ''
  try {
    const isText = isTextFile(f)
    if (isText) {
      fileText.value = await readAsText(f)
      fileMimeType.value = f.type || 'text/plain'
    } else {
      const dataUrl = await readAsDataUrl(f)
      const base64 = extractBase64(dataUrl)
      const mime = f.type || extractMimeType(dataUrl) || 'application/octet-stream'
      fileMimeType.value = mime
      if (isImageFile(f, mime)) {
        fileImage.value = base64
      } else if (isAudioFile(f, mime)) {
        fileAudio.value = base64
      } else {
        fileText.value = base64
      }
    }
  } catch {
    alert('读取文件失败，请重试')
    if (fileInput.value) fileInput.value.value = ''
    fileName.value = ''
  }
}
function clearFile() {
  fileName.value = ''
  score.value = null
  gainRules.value = []
  deductRules.value = []
  if (fileInput.value) {
    fileInput.value.value = ''
  }
  evaluationText.value = ''
  fileText.value = ''
  fileImage.value = ''
  fileAudio.value = ''
  fileMimeType.value = ''
  deductionPoints.value = []
  studentNo.value = ''
  studentName.value = ''
  currentRecordId.value = ''
}
async function simulateScore() {
  if (!selectedAssignment.value) return
  if (isScoring.value) return
  if (!fileText.value && !fileImage.value && !fileAudio.value) {
    evaluationText.value = '未读取到文件内容，请重新选择文件'
    return
  }
  currentRecordId.value = ''
  isScoring.value = true
  evaluationText.value = '评分中，请稍候...'
  modelResponseJson.value = ''
  const rawText = selectedAssignment.value.rules || ''
  const rules = parseAssignmentRules(rawText)
  let metaByTitle = {}
  try {
    const json = JSON.parse(String(rawText || '').trim())
    if (json && Array.isArray(json.items)) {
      metaByTitle = Object.fromEntries(json.items.map(it => [String(it.title || '').trim(), { suggestion: it.suggestion || '', scoring: it.scoring || '' }]))
    }
  } catch {}
  const rulePayload = rules.map(r => {
    const meta = metaByTitle[r.text] || { suggestion: '', scoring: '' }
    return { title: r.text, suggestion: meta.suggestion, scoring: meta.scoring }
  })
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), 60000)
  let data = null
  try {
    data = await scoreUml({
      assignmentId: selectedAssignment.value?.id || null,
      assignmentType: selectedAssignment.value?.type || '',
      text: fileText.value || '',
      image: fileImage.value || '',
      audio: fileAudio.value || '',
      fileName: fileName.value || '',
      mimeType: fileMimeType.value || '',
      rules: rulePayload,
      extra: `模型：${selectedModel.value || ''}`
    }, controller.signal)
    if (!data) {
      evaluationText.value = '评分服务返回内容无法解析'
      return
    }
  } catch (err) {
    const msg = err?.name === 'AbortError' ? '评分服务响应超时' : `评分服务调用失败：${err?.message || '网络错误'}`
    evaluationText.value = msg
    return
  } finally {
    clearTimeout(timer)
    isScoring.value = false
  }
  const ruleScores = Array.isArray(data.ruleScores) ? data.ruleScores : []
  modelResponseJson.value = JSON.stringify(data)
  const ruleScoreMap = new Map(ruleScores.map(r => [String(r.title || '').trim(), r]))
  const earnedList = []
  const deductList = []
  let total = Number(data.score)
  if (!Number.isFinite(total)) total = 0
  for (const r of rules) {
    const meta = metaByTitle[r.text] || { suggestion: '', scoring: '' }
    const rs = ruleScoreMap.get(r.text)
    let percent = Number(rs?.score)
    if (!Number.isFinite(percent)) percent = 0
    percent = Math.max(0, Math.min(100, percent))
    const earned = Math.round(r.points * percent / 100)
    const miss = Math.max(0, r.points - earned)
    earnedList.push({ id: r.id, text: r.text, earned, reason: rs?.reason || '', suggestion: meta.suggestion, scoring: meta.scoring })
    if (miss > 0) {
      deductList.push({ id: r.id, text: r.text, points: miss, checked: false, reason: rs?.reason || '', suggestion: meta.suggestion, scoring: meta.scoring })
    }
  }
  score.value = Math.max(0, Math.min(100, Math.round(total)))
  gainRules.value = rules.map(r => {
    const rs = ruleScoreMap.get(r.text)
    // 默认选中所有得分项
    return { ...r, checked: true, reason: rs?.reason || '' }
  })
  // 默认选中所有扣分项
  deductRules.value = deductList.map(r => ({ ...r, checked: true }))
  evaluationText.value = String(data.summary || '评分已生成')
  deductionPoints.value = Array.isArray(data.deductions) ? data.deductions : []
  setLastScoreResult({
    assignmentId: selectedAssignmentId.value,
    assignmentName: selectedAssignment.value?.name || '',
    assignmentType: selectedAssignment.value?.type || '', // Pass type
    referenceImage: selectedAssignment.value?.referenceImage || '', // Pass reference image
    model: selectedModel.value || '',
    fileName: fileName.value,
    studentNo: studentNo.value,
    studentName: studentName.value,
    score: score.value,
    initialScore: score.value, // Pass initial score for evaluation
    evaluationText: evaluationText.value,
    earnedRules: earnedList,
    deductRules: deductList,
    deductions: deductionPoints.value,
    umlText: fileText.value || '', // Pass UML content
    fileImage: fileImage.value || '', // Pass Image content
    mimeType: fileMimeType.value || '',
    rulePayload: rulePayload, // Pass raw rule payload for re-scoring
    rulesWithPoints: rules // Pass rules with points for recalculation
  })
  router.push('/score-result')
}
function commitScore() {
  // Directly navigate to result page instead of saving here
  router.push('/score-result')
}
function closeSuccess() {
  showSuccess.value = false
}

watch(selectedAssignmentId, async (val) => {
  if (!val) return
  const detail = await loadAssignmentDetail(val)
  if (!detail) return
  const idx = assignments.value.findIndex(a => a.id === val)
  if (idx >= 0) {
    assignments.value[idx] = {
      ...assignments.value[idx],
      name: detail.name,
      type: detail.type,
      referenceImage: detail.referenceImage || '',
      rules: detail.rules || '',
        questionText: detail.questionText || '',
      ruleItems: Array.isArray(detail.items) ? detail.items : []
    }
  }
})

watch(selectedType, () => {
  selectedAssignmentId.value = null
})

onMounted(() => {
  loadAssignments()
})
function readAsText(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result || ''))
    reader.onerror = () => reject(new Error('read failed'))
    reader.readAsText(file)
  })
}
function readAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader()
    reader.onload = () => resolve(String(reader.result || ''))
    reader.onerror = () => reject(new Error('read failed'))
    reader.readAsDataURL(file)
  })
}
function isTextFile(file) {
  const name = String(file?.name || '').toLowerCase()
  if ((file?.type || '').startsWith('text/')) return true
  return /\.(puml|plantuml|pu|txt|uml|md|json|xml|csv)$/.test(name)
}
function isImageFile(file, mimeType) {
  if (String(mimeType || '').startsWith('image/')) return true
  const name = String(file?.name || '').toLowerCase()
  return /\.(png|jpe?g|gif|svg|bmp|webp)$/.test(name)
}
function isAudioFile(file, mimeType) {
  if (String(mimeType || '').startsWith('audio/')) return true
  const name = String(file?.name || '').toLowerCase()
  return /\.(mp3|wav|ogg|m4a|aac|flac)$/.test(name)
}
function extractBase64(dataUrl) {
  const v = String(dataUrl || '')
  const idx = v.indexOf('base64,')
  if (idx < 0) return ''
  return v.slice(idx + 7).trim()
}
function extractMimeType(dataUrl) {
  const v = String(dataUrl || '')
  const match = v.match(/^data:([^;]+);base64,/i)
  return match?.[1] || ''
}
function parseStudentFromFileName(name) {
  const base = String(name).replace(/\.[^.]+$/, '')
  const idx = base.indexOf('-')
  if (idx <= 0 || idx >= base.length - 1) return null
  const no = base.slice(0, idx).trim()
  const student = base.slice(idx + 1).trim()
  if (!no || !student) return null
  return { no, name: student }
}
function onDrop(e) {
  const f = e.dataTransfer.files?.[0]
  if (f) {
    onFileChange({ target: { files: [f] } })
  }
}
</script>

<style scoped>
.btn-outline {
  background: transparent;
  border: 1px solid var(--border);
  color: var(--text);
}
.btn-outline:hover {
  border-color: var(--primary);
  color: var(--primary);
  background: rgba(37, 99, 235, 0.05);
}
.btn-danger-ghost {
  background: transparent;
  color: #ef4444;
  padding: 10px 14px;
}
.btn-danger-ghost:hover {
  background: rgba(239, 68, 68, 0.1);
}
.mb-16 { margin-bottom: 16px; }
.mb-24 { margin-bottom: 24px; }
.upload-area {
  border: 2px dashed var(--border);
  border-radius: 12px;
  padding: 24px;
  text-align: center;
  cursor: pointer;
  transition: all 0.2s;
  background: rgba(0,0,0,0.01);
}
.upload-area:hover {
  border-color: var(--primary);
  background: rgba(37, 99, 235, 0.02);
}
.icon-upload {
  font-size: 32px;
  margin-bottom: 8px;
}
.upload-file-info {
  display: flex;
  align-items: center;
  gap: 12px;
  text-align: left;
}
.file-icon {
  font-size: 24px;
  width: 40px;
  height: 40px;
  background: white;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 5px rgba(0,0,0,0.05);
}
.btn-lg {
  padding: 12px 24px;
  font-size: 16px;
  font-weight: 600;
}
.justify-center {
  justify-content: center;
}
.p-8 { padding: 8px; }
.grid-3 {
  display: grid;
  grid-template-columns: 1fr;
  gap: 16px;
}
@media (min-width: 900px) {
  .grid-3 {
    grid-template-columns: 1fr 1fr 1fr;
  }
}
</style>
