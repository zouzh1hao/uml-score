<template>
  <div class="container">
    <div class="card">
      <div class="card-header inline justify-between w-full">
        <div>
          <h2 class="card-title">作业统计情况</h2>
          <div class="card-subtitle">作业ID {{ id }} 的整体情况</div>
        </div>
        <div>
          <button class="btn btn-outline" @click="openRefImage">查看参考答案</button>
        </div>
      </div>
      <div class="card-body">
        <div class="inline mb-12 justify-between w-full">
          <div class="inline">
            <button class="btn" @click="goHome">返回首页</button>
          </div>
          <div class="inline">
            <span class="pill-green">总人数 {{ students.length }}</span>
            <span class="pill">平均分 {{ avgScore }}</span>
          </div>
        </div>
        <div class="grid-2 grid-align-start">
          <div class="max-420 center-block">
            <h3 class="card-title mb-8">分数段占比</h3>
            <div class="chart-box chart-donut">
              <canvas ref="scoreCanvas"></canvas>
            </div>
            <div class="legend-list">
              <div class="legend-item" v-for="(b, i) in bands" :key="b.label">
                <span class="legend-swatch" :style="{ backgroundColor: bandColors[i] }"></span>
                <span>{{ b.label }}</span>
              </div>
            </div>
          </div>
          <div class="max-520 center-block">
            <div class="inline mb-8 justify-between w-full">
              <h3 class="card-title">高频丢分点</h3>
              <div class="inline gap-8">
                <label class="muted">Top数量</label>
                <select class="input" v-model="topN" style="width:120px;">
                  <option :value="3">3</option>
                  <option :value="5">5</option>
                  <option :value="8">8</option>
                </select>
              </div>
            </div>
            <div class="chart-box chart-bar">
              <canvas ref="deductCanvas"></canvas>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div class="card mt-16">
      <div class="card-header">
        <h2 class="card-title">学生作业情况</h2>
        <div class="card-subtitle">各位同学的评分与模型信息</div>
      </div>
      <div class="card-body">
        <div class="inline mb-12 gap-8">
          <span class="pill" v-if="activeBand">分数段：{{ activeBand.label }}</span>
          <span class="pill" v-if="activeDeduct">细则：{{ activeDeduct }}</span>
          <button class="btn" v-if="activeBand || activeDeduct" @click="clearFilters">清除筛选</button>
        </div>
        <div class="list">
          <div class="list-item cursor-pointer" v-for="s in filteredStudents" :key="s.id" @click="openStudentDetail(s)">
            <div>
              <div class="fw-600">{{ s.name }}</div>
              <div class="muted text-12">学号 {{ s.no }}</div>
            </div>
            <div class="inline gap-8">
              <span class="pill" v-if="s.model">模型：{{ s.model }}</span>
              <span class="pill-green">分数 {{ s.score }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
  <div v-if="showModal" class="modal-backdrop" @click.self="closeModal">
    <div class="card dialog dialog-vertical max-640">
      <div class="card-header inline justify-between w-full">
        <div>
          <h2 class="card-title">评分详情</h2>
          <div class="card-subtitle" v-if="selectedStudent">
            {{ selectedStudent.no }} {{ selectedStudent.name }}
          </div>
        </div>
        <button class="btn" @click="closeModal">关闭</button>
      </div>
      <div class="card-body" v-if="selectedStudent">
        <div class="inline justify-between w-full">
          <div class="score">
            <span>评分</span>
            <span>{{ selectedStudent.score }}</span>
          </div>
          <div class="inline gap-8">
            <div class="pill">{{ modalLevelText }}</div>
            <div class="pill" v-if="selectedStudent.model">模型：{{ selectedStudent.model }}</div>
          </div>
        </div>
        <div class="progress mt-12">
          <div class="progress-bar" :style="{ width: selectedStudent.score + '%' }"></div>
        </div>
        
        <div class="card mt-12">
          <div class="card-header">
            <h3 class="card-title">评价</h3>
            <div class="card-subtitle">基于规则与模型生成</div>
          </div>
          <div class="card-body">
            <div class="muted">{{ selectedStudent.rawDetail.summary || '无评价内容' }}</div>
          </div>
        </div>

        <div class="card mt-12" v-if="selectedStudent.rawDetail.deductions && selectedStudent.rawDetail.deductions.length">
          <div class="card-header">
            <h3 class="card-title">扣分点</h3>
            <div class="card-subtitle">模型识别的主要问题</div>
          </div>
          <div class="card-body">
             <div class="list">
              <div class="list-item" v-for="(d, i) in selectedStudent.rawDetail.deductions" :key="'m-ded-'+i">
                <span>{{ d }}</span>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
  <div v-if="showRefModal" class="modal-backdrop" @click="showRefModal = false">
    <div class="card p-0" style="max-width: 90vw; max-height: 90vh; background: transparent; box-shadow: none;" @click.stop>
      <img :src="assignment?.referenceImage" style="max-width: 100%; max-height: 90vh; border-radius: 8px;">
    </div>
  </div>
  
  <!-- Upload Success Modal -->
  <div v-if="showUploadSuccessModal" class="modal-backdrop">
    <div class="card max-420 dialog">
      <div class="card-header inline justify-between w-full">
        <h3 class="card-title">提示</h3>
        <button class="btn" @click="showUploadSuccessModal = false">关闭</button>
      </div>
      <div class="card-body">
        <div class="grid gap-12">
          <div>暂无参考答案，请通过作业编辑上传参考答案后查看。</div>
          <div class="inline justify-end mt-8">
            <button class="btn btn-primary" @click="showUploadSuccessModal = false">确定</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import Chart from 'chart.js/auto'
import { assignments, loadAssignments, loadAssignmentSubmissions, updateAssignment } from '../store/assignments'
const props = defineProps({ id: { type: String, required: true } })
const router = useRouter()
const submissions = ref([])
const assignment = computed(() => assignments.value.find(a => String(a.id) === String(props.id)) || null)
const showRefModal = ref(false)
const showUploadSuccessModal = ref(false)

function openRefImage() {
  if (assignment.value?.referenceImage) {
    showRefModal.value = true
  } else {
    showUploadSuccessModal.value = true
  }
}

const students = computed(() => {
  const subs = submissions.value
  return Array.isArray(subs)
    ? subs.map(s => {
        const detail = JSON.parse(s.scoreDetail || '{}')
        // 解析 details 数组，提取 detailType 为 'deduct' 的 aspectTitle
        let deducts = []
        if (Array.isArray(detail.details)) {
          deducts = detail.details
            .filter(d => d.detailType === 'deduct')
            .map(d => d.aspectTitle)
        } else if (Array.isArray(detail.deductions)) {
            // Fallback for old format
            deducts = detail.deductions
        }
        return {
          id: s.id,
          name: s.studentName,
          no: s.studentId,
          score: s.totalScore,
          model: detail.modelName || '',
          deducts: deducts,
          rawDetail: detail
        }
      })
    : []
})
const selectedStudent = ref(null)
const showModal = ref(false)
const modalLevelText = computed(() => {
  if (!selectedStudent.value) return ''
  const s = selectedStudent.value.score || 0
  if (s >= 90) return '优秀'
  if (s >= 75) return '良好'
  if (s >= 60) return '合格'
  return '待提升'
})

function openStudentDetail(s) {
  selectedStudent.value = s
  showModal.value = true
}

function closeModal() {
  showModal.value = false
  selectedStudent.value = null
}

const avgScore = computed(() => {
  const list = students.value
  const sum = list.reduce((a, b) => a + (b.score || 0), 0)
  return list.length ? Math.round((sum / list.length) * 10) / 10 : 0
})
function goHome() { router.push('/') }
const scoreCanvas = ref(null)
const deductCanvas = ref(null)
const topN = ref(5)
let scoreChart
let deductChart
const activeBand = ref(null)
const activeDeduct = ref(null)
const bands = [
  { label: '90-100', min: 90, max: 100 },
  { label: '80-89', min: 80, max: 89 },
  { label: '70-79', min: 70, max: 79 },
  { label: '60-69', min: 60, max: 69 },
  { label: '0-59', min: 0, max: 59 }
]
const filteredStudents = computed(() => {
  let list = students.value
  if (activeBand.value) {
    list = list.filter(s => s.score >= activeBand.value.min && s.score <= activeBand.value.max)
  }
  if (activeDeduct.value) {
    list = list.filter(s => (s.deducts || []).includes(activeDeduct.value))
  }
  return list
})
function clearFilters() {
  activeBand.value = null
  activeDeduct.value = null
}
const centerTextPlugin = {
  id: 'centerText',
  beforeDraw(chart) {
    if (chart.config.type !== 'doughnut') return
    const { ctx, chartArea } = chart
    const { width, height } = chartArea
    ctx.save()
    ctx.textAlign = 'center'
    ctx.fillStyle = getComputedStyle(document.documentElement).getPropertyValue('--text') || '#333'
    ctx.font = '600 16px system-ui'
    // Use dynamic value from chart options plugin config if possible, or fallback to ref
    // Better: pass the values via options.plugins.centerText.avg and count
    const avg = chart.config.options.plugins.centerText.avg || 0
    const count = chart.config.options.plugins.centerText.count || 0
    
    ctx.fillText(`平均分 ${avg}`, (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2 - 6)
    ctx.font = '12px system-ui'
    ctx.fillText(`人数 ${count}`, (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2 + 14)
    ctx.restore()
  }
}
Chart.register(centerTextPlugin)
const bandColors = ['#60a5fa','#93c5fd','#fdba74','#fcd34d','#fca5a5']
function buildScoreChart() {
  const data = bands.map(b => students.value.filter(s => s.score >= b.min && s.score <= b.max).length)
  if (scoreChart) scoreChart.destroy()
  scoreChart = new Chart(scoreCanvas.value, {
    type: 'doughnut',
    data: {
      labels: bands.map(b => b.label),
      datasets: [
        { data, backgroundColor: bandColors, hoverOffset: 6, borderColor: 'transparent' }
      ]
    },
    options: {
      plugins: { 
        legend: { display: false },
        centerText: {
            avg: avgScore.value,
            count: students.value.length
        }
      },
      cutout: '70%',
      maintainAspectRatio: false,
      animation: { animateRotate: true, animateScale: true, duration: 900, easing: 'easeOutQuart' },
      onClick: (_e, elements) => {
        if (!elements.length) return
        const idx = elements[0].index
        const band = bands[idx]
        if (activeBand.value && activeBand.value.label === band.label) {
          activeBand.value = null
        } else {
          activeBand.value = band
        }
      }
    }
  })
}
function buildDeductChart() {
  const freq = {}
  for (const s of students.value) {
    for (const d of (s.deducts || [])) {
      freq[d] = (freq[d] || 0) + 1
    }
  }
  const entries = Object.entries(freq).sort((a, b) => b[1] - a[1]).slice(0, topN.value)
  if (deductChart) deductChart.destroy()
  
  // 辅助函数：将长文本按指定长度拆分为多行数组
  function splitLabel(str, maxLen) {
    if (!str) return []
    const res = []
    for (let i = 0; i < str.length; i += maxLen) {
      res.push(str.slice(i, i + maxLen))
    }
    return res
  }

  deductChart = new Chart(deductCanvas.value, {
    type: 'bar',
    data: {
      labels: entries.map(e => {
        const text = e[0].replace(/[(（][^)）]*[)）]/g, '')
        // 如果文本超过 10 个字符，则拆分为多行
        return text.length > 10 ? splitLabel(text, 10) : text
      }),
      datasets: [
        { label: '出现次数', data: entries.map(e => e[1]), backgroundColor: '#fca5a5' }
      ]
    },
    options: {
      plugins: { legend: { display: false } },
      maintainAspectRatio: false,
      scales: { 
        y: { beginAtZero: true, ticks: { stepSize: 1 }, grid: { display: true } },
        x: { ticks: { maxRotation: 0, minRotation: 0, autoSkip: false }, grid: { display: false }, offset: true }
      },
      onClick: (_e, elements) => {
        if (!elements.length) return
        const idx = elements[0].index
        const label = entries[idx]?.[0]
        if (!label) return
        if (activeDeduct.value === label) {
          activeDeduct.value = null
        } else {
          activeDeduct.value = label
        }
      }
    }
  })
}
function rebuild() {
  buildScoreChart()
  buildDeductChart()
}
async function refreshData() {
  await loadAssignments()
  submissions.value = await loadAssignmentSubmissions(props.id)
  rebuild()
}
onMounted(refreshData)
watch(() => props.id, refreshData)
watch(topN, rebuild)
watch(students, rebuild)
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
.chart-box {
  position: relative;
  width: 100%;
}
.chart-donut {
  height: 260px;
}
.chart-bar {
  height: 240px;
}
.max-420 { max-width: 420px; }
.max-520 { max-width: 520px; }
.center-block { margin: 0 auto; }
.grid-align-start { align-items: start; }
.legend-list {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 16px;
  margin-top: 16px;
}
.legend-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-muted);
}
.legend-swatch {
  width: 12px;
  height: 12px;
  border-radius: 2px;
}
.p-0 { padding: 0 !important; }
</style>
