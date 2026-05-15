<template>
  <div class="container">
    <div class="card">
      <div class="card-header">
        <h2 class="card-title">模型评分能力评估中心</h2>
        <div class="card-subtitle">基于历史评分的人工复核情况动态计算各模型评分能力</div>
      </div>
      <div class="card-body">
        <div v-if="loading" class="muted text-center py-20">正在加载模型数据...</div>
        <div v-else-if="capabilities.length === 0" class="muted text-center py-20">暂无模型评估数据，请先使用模型进行评分。</div>
        <div v-else>
          <!-- Leaderboard -->
          <div class="grid-3 gap-16 mb-24">
            <div 
              v-for="(cap, index) in capabilities" 
              :key="cap.id" 
              class="card model-card"
              :class="{'first-place': index === 0}"
            >
              <div class="card-body">
                <div class="inline justify-between items-center mb-8">
                  <div class="fw-600 text-16 flex items-center gap-8">
                    <span v-if="index === 0" class="rank-badge gold">🏆</span>
                    <span v-else-if="index === 1" class="rank-badge silver">🥈</span>
                    <span v-else-if="index === 2" class="rank-badge bronze">🥉</span>
                    {{ cap.modelName }}
                  </div>
                </div>
                <div class="score-display mt-16 mb-16" :class="getScoreColor(cap.capabilityScore)">
                  <span class="score-number">{{ formatScore(cap.capabilityScore) }}</span>
                  <span class="score-unit">/ 100</span>
                </div>
                <div class="muted text-12">
                  已参与 {{ cap.totalEvaluations }} 次人工复核
                </div>
              </div>
            </div>
          </div>

          <!-- Chart Area -->
          <div class="card mt-24">
            <div class="card-header">
              <h3 class="card-title">模型能力对比</h3>
            </div>
            <div class="card-body">
              <!-- Ensure canvas container has a fixed minimum height so Chart.js can render -->
              <div class="chart-container" style="position: relative; height: 350px; width: 100%; display: block;">
                <canvas ref="chartCanvas"></canvas>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick, shallowRef, watch } from 'vue'
import { fetchModelCapabilities } from '../api'
import Chart from 'chart.js/auto'

const capabilities = ref([])
const loading = ref(true)
const chartCanvas = ref(null)
const chartInstance = shallowRef(null)

onMounted(async () => {
  await loadData()
})

// 监听 loading 状态而不是 capabilities
// 因为 v-if="loading" 导致 canvas 在 loading 期间不存在
// 当 loading 变为 false 且有数据时，DOM 才会渲染 canvas
watch(loading, async (newLoading) => {
  if (!newLoading && capabilities.value.length > 0) {
    await nextTick()
    renderChart()
  }
})

async function loadData() {
  loading.value = true
  try {
    const data = await fetchModelCapabilities()
    capabilities.value = data || []
    // 移除这里重复的 renderChart 调用，因为它现在由 watch 处理
  } catch (e) {
    console.error('Failed to load capabilities:', e)
  } finally {
    loading.value = false
  }
}

function formatScore(score) {
  return Number(score).toFixed(1)
}

function getScoreColor(score) {
  if (score >= 90) return 'text-green-600'
  if (score >= 75) return 'text-blue-600'
  return 'text-orange-600'
}

function renderChart() {
  if (!chartCanvas.value) {
    console.error('chartCanvas ref is not bound to the element');
    return;
  }
  
  if (chartInstance.value) {
    chartInstance.value.destroy()
  }

  const labels = capabilities.value.map(c => c.modelName)
  const data = capabilities.value.map(c => Number(c.capabilityScore).toFixed(1))
  
  const colors = capabilities.value.map((c, i) => {
    if (i === 0) return 'rgba(251, 191, 36, 0.6)' // Gold
    if (i === 1) return 'rgba(156, 163, 175, 0.6)' // Silver
    if (i === 2) return 'rgba(217, 119, 6, 0.6)' // Bronze
    return 'rgba(59, 130, 246, 0.6)' // Default blue
  })
  
  const borderColors = capabilities.value.map((c, i) => {
    if (i === 0) return 'rgb(245, 158, 11)'
    if (i === 1) return 'rgb(107, 114, 128)'
    if (i === 2) return 'rgb(180, 83, 9)'
    return 'rgb(37, 99, 235)'
  })

  chartInstance.value = new Chart(chartCanvas.value, {
    type: 'bar',
    data: {
      labels: labels,
      datasets: [{
        label: '综合能力评分',
        data: data,
        backgroundColor: colors,
        borderColor: borderColors,
        borderWidth: 1
      }]
    },
    options: {
      indexAxis: 'y', // Horizontal bar chart
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: {
          min: 0,
          max: 100,
          title: {
            display: true,
            text: '能力分 (0-100)'
          }
        },
        y: {
          ticks: {
            autoSkip: false
          }
        }
      },
      plugins: {
        legend: {
          display: false
        },
        tooltip: {
          callbacks: {
            label: function(context) {
              return `能力评分: ${context.raw}`
            }
          }
        }
      }
    }
  })
}
</script>

<style scoped>
.grid-3 {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 16px;
}
.model-card {
  transition: transform 0.2s, box-shadow 0.2s;
  border-left: 4px solid var(--border);
}
.model-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
}
.first-place {
  border-left: 4px solid #f59e0b; /* gold */
  background: linear-gradient(to right, rgba(245, 158, 11, 0.05), transparent);
}
.rank-badge {
  font-size: 20px;
}
.score-display {
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.score-number {
  font-size: 36px;
  font-weight: 700;
  line-height: 1;
}
.score-unit {
  font-size: 14px;
  color: var(--text-muted);
}
.text-green-600 { color: #16a34a; }
.text-blue-600 { color: #2563eb; }
.text-orange-600 { color: #ea580c; }
.chart-container {
  position: relative;
  height: 300px;
  width: 100%;
}
.py-20 { padding-top: 40px; padding-bottom: 40px; }
.flex { display: flex; }
.items-center { align-items: center; }
.gap-8 { gap: 8px; }
</style>
