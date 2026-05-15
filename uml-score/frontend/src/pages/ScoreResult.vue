<template>
  <div class="container">
    <div class="card">
      <div class="card-header inline justify-between w-full">
        <div>
          <h2 class="card-title">评分结果</h2>
          <div class="card-subtitle" v-if="result">
            作业：{{ result.assignmentName }}　模型：{{ result.model }}　文件：{{ result.fileName }}　学号：{{ result.studentNo }}　姓名：{{ result.studentName }}
          </div>
        </div>
        <div class="inline">
          <button class="btn" @click="goHome">返回首页</button>
        </div>
      </div>
      <div class="card-body" v-if="result">
        <div class="inline justify-between w-full">
          <div class="score">
            <span>评分</span>
            <span>{{ result.score }}</span>
          </div>
          <div class="inline gap-8">
            <div class="pill">{{ levelText }}</div>
            <div class="pill" v-if="result.model">模型：{{ result.model }}</div>
          </div>
        </div>
        <div class="progress mt-12">
          <div class="progress-bar" :style="{ width: result.score + '%' }"></div>
        </div>
        
        <div class="grid gap-12 mt-12" :class="{ 'grid-2': result.referenceImage }" v-if="result.fileImage">
          <div class="card">
            <div class="card-header"><h3 class="card-title">学生作业</h3></div>
            <div class="card-body text-center bg-gray-50 p-4">
              <img :src="getStudentImgSrc()" class="img-preview" @click="openPreview(getStudentImgSrc())">
            </div>
          </div>
          <div class="card" v-if="result.referenceImage">
            <div class="card-header"><h3 class="card-title">参考答案</h3></div>
            <div class="card-body text-center bg-gray-50 p-4">
              <img :src="result.referenceImage" class="img-preview" @click="openPreview(result.referenceImage)">
            </div>
          </div>
        </div>

        <div class="card mt-12">
          <div class="card-header">
            <h3 class="card-title">评价</h3>
            <div class="card-subtitle">基于规则与模型生成</div>
          </div>
          <div class="card-body">
            <div class="muted">{{ result.evaluationText }}</div>
          </div>
        </div>
        <div class="grid mt-16 gap-12">
          <!-- Removed detailed score cards -->
          <div class="card" v-if="result.deductions && result.deductions.length">
            <div class="card-header">
              <h3 class="card-title">扣分点复核</h3>
              <div class="card-subtitle">请取消勾选您认为<span class="text-red">不合理</span>的扣分项，并可为其添加修改意见：</div>
            </div>
            <div class="card-body">
              <div class="list">
                <div class="list-item flex flex-col gap-2" v-for="(d, i) in result.deductions" :key="'ded-'+i">
                  <label class="flex items-center gap-2 cursor-pointer w-full">
                    <input type="checkbox" :checked="!ignoredDeductions.includes(d)" @change="toggleDeduction(d)">
                    <span :class="{ 'line-through text-gray-400': ignoredDeductions.includes(d) }">{{ d }}</span>
                  </label>
                  <div v-if="ignoredDeductions.includes(d)" class="pl-6 w-full">
                    <input type="text" class="input input-sm w-full" v-model="deductionsFeedbackMap[d]" placeholder="请填写意见，例如“完全没问题”或“应该扣5分”...">
                  </div>
                </div>
              </div>
            </div>
          </div>
          
          <div class="card">
            <div class="card-header">
              <h3 class="card-title">补充说明</h3>
              <div class="card-subtitle">针对模型未识别到的问题或其他情况进行说明</div>
            </div>
            <div class="card-body flex flex-col h-full">
              <textarea class="input w-full flex-1 mb-4" rows="3" v-model="supplementaryInstruction" placeholder="例如：图中缺少了关键的xx类；或者之前的扣分点实际上是合理的，请重新评分..."></textarea>
              <div class="flex justify-end mt-auto">
                <button class="btn btn-primary" @click="reScore" :disabled="reScoring">
                  {{ reScoring ? '正在评分，请稍等...' : '重新评分' }}
                </button>
              </div>
            </div>
          </div>
        </div>
        
        <div class="mt-16 inline justify-end">
          <button class="btn btn-primary" @click="saveRecord" :disabled="saving">
            {{ saving ? '保存中...' : '保存评分记录' }}
          </button>
        </div>
      </div>
      <div class="card-body" v-else>
        <div class="muted">暂无评分结果，请返回首页进行模拟评分。</div>
        <div class="mt-12">
          <button class="btn btn-primary" @click="goHome">返回首页</button>
        </div>
      </div>
    </div>
    
    <!-- Success Modal -->
    <div v-if="showSuccessModal" class="modal-backdrop">
      <div class="card max-420 dialog">
        <div class="card-header inline justify-between w-full">
          <h3 class="card-title">保存成功</h3>
        </div>
        <div class="card-body">
          <div class="grid gap-12">
            <div>评分记录已成功保存到数据库。</div>
            <div class="inline justify-end mt-8">
              <button class="btn btn-primary" @click="closeSuccess">退出</button>
            </div>
          </div>
        </div>
      </div>
    </div>
    
    <div v-if="previewImageSrc" class="modal-backdrop" @click="previewImageSrc = ''">
      <div class="card p-0" style="max-width: 90vw; max-height: 90vh; background: transparent; box-shadow: none;">
        <img :src="previewImageSrc" style="max-width: 100%; max-height: 90vh; border-radius: 8px;">
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

import { lastScoreResult, addAssignmentRecord, setLastScoreResult } from '../store/assignments'
import { scoreUml } from '../api'

const router = useRouter()
const saving = ref(false)
const reScoring = ref(false)
const showSuccessModal = ref(false)
const ignoredDeductions = ref([])
const deductionsFeedbackMap = ref({})
const supplementaryInstruction = ref('')
const previewImageSrc = ref('')

const result = computed(() => lastScoreResult.value)

// Sync ignoredDeductions initialization if needed
watch(result, (newVal) => {
  if (newVal && newVal.deductions) {
    // Reset state on new result
    ignoredDeductions.value = []
    deductionsFeedbackMap.value = {}
  }
}, { immediate: true })

function toggleDeduction(d) {
  const idx = ignoredDeductions.value.indexOf(d)
  if (idx > -1) {
    // Was ignored (unchecked), now checked (accepted)
    ignoredDeductions.value.splice(idx, 1)
    // Clear feedback if it is now accepted
    if (deductionsFeedbackMap.value[d]) {
      delete deductionsFeedbackMap.value[d]
    }
  } else {
    // Was checked (accepted), now ignored (unchecked)
    ignoredDeductions.value.push(d)
    // We keep the feedback map entry open for typing
  }
}
const levelText = computed(() => {
  const s = result.value?.score || 0
  if (s >= 90) return '优秀'
  if (s >= 75) return '良好'
  if (s >= 60) return '合格'
  return '待提升'
})

function goHome() {
  router.push('/')
}

function closeSuccess() {
  showSuccessModal.value = false
  router.push('/')
}

async function saveRecord() {
  if (saving.value || !result.value) return
  saving.value = true
  
  const payload = {
    studentNo: result.value.studentNo,
    studentName: result.value.studentName,
    fileName: result.value.fileName,
    modelName: result.value.model,
    model: result.value.model, // Add this for consistency since AssignmentService looks for 'model'
    scoreTotal: result.value.score,
    initialScore: result.value.initialScore || result.value.score,
    ignoredDeductionsPoints: result.value.ignoredDeductionsPoints || 0,
    hasSupplementary: result.value.hasSupplementary || false,
    level: levelText.value,
    summary: result.value.evaluationText,
    deductions: result.value.deductions || [],
    details: [], // Pass raw data if needed by backend
    umlText: '', 
    modelResponseJson: ''
  }
  
  // Reconstruct details from earned/deduct rules for chart analysis
  if (result.value.deductRules) {
      result.value.deductRules.forEach(r => {
          // Only include if points > 0 (meaning it was actually deducted)
          // Since we default checked=true in UploadCard, we assume all listed in deductRules are active deductions
          if (r.points > 0) {
              payload.details.push({
                  detailType: 'deduct',
                  aspectTitle: r.text,
                  scoreDelta: r.points,
                  reason: r.reason || ''
              })
          }
      })
  }
  
  try {
    const created = await addAssignmentRecord(result.value.assignmentId, payload)
    if (created?.id) {
      showSuccessModal.value = true
    } else {
      alert('保存失败，请重试')
    }
  } catch (e) {
    alert('保存出错：' + e.message)
  } finally {
    saving.value = false
  }
}

async function reScore() {
  if (reScoring.value || !result.value) return
  reScoring.value = true
  
  try {
    const feedbackList = []
    for (const [d, feedback] of Object.entries(deductionsFeedbackMap.value)) {
      if (feedback && feedback.trim()) {
        feedbackList.push({ deduction: d, feedback: feedback.trim() })
      }
    }

    // Calculate accepted deductions
    const acceptedDeductions = []
    if (result.value.deductions) {
      result.value.deductions.forEach(d => {
        if (!ignoredDeductions.value.includes(d)) {
          acceptedDeductions.push(d)
        }
      })
    }

    const data = await scoreUml({
      assignmentId: result.value.assignmentId,
      assignmentType: result.value.assignmentType || 'usecase',
      text: result.value.umlText || '', 
      image: result.value.fileImage || '', 
      audio: '',
      fileName: result.value.fileName,
      mimeType: result.value.mimeType || '',
      rules: result.value.rulePayload || [],
      extra: `模型：${result.value.model} [ReScore-${Date.now()}]`, // Add timestamp to force fresh request
      ignoredDeductions: ignoredDeductions.value,
      acceptedDeductions: acceptedDeductions,
      deductionsFeedback: feedbackList,
      supplementaryInstruction: supplementaryInstruction.value
    })
    
    // Calculate ignored points for this rescore
    let currentIgnoredPoints = 0
    ignoredDeductions.value.forEach(d => {
      // 检查用户是否在修改意见中明确指出了应该扣多少分，例如输入了“应该扣5分”或“只扣5分”
      const feedback = deductionsFeedbackMap.value[d] || ''
      const userProposedScoreMatch = feedback.match(/(?:应该|只|应)扣(\d+(?:\.\d+)?)分/);
      
      const originalScoreMatch = d.match(/扣(\d+(?:\.\d+)?)分/);
      const originalPoints = originalScoreMatch ? parseFloat(originalScoreMatch[1]) : 5;

      if (userProposedScoreMatch) {
        // 用户认为应该扣一部分分，误差 = 原扣分 - 用户认为应扣的分数
        const proposedPoints = parseFloat(userProposedScoreMatch[1]);
        currentIgnoredPoints += Math.max(0, originalPoints - proposedPoints);
      } else {
        // 用户完全不认可该扣分点（认为不该扣分），误差 = 全部原扣分
        currentIgnoredPoints += originalPoints;
      }
    })
    
    // Accumulate evaluation metrics
    const accumulatedIgnored = (result.value.ignoredDeductionsPoints || 0) + currentIgnoredPoints
    const accumulatedSupp = result.value.hasSupplementary || !!supplementaryInstruction.value.trim()
    
    if (data) {
      // Update result
      const ruleScores = Array.isArray(data.ruleScores) ? data.ruleScores : []
      const ruleScoreMap = new Map(ruleScores.map(r => [String(r.title || '').trim(), r]))
      const earnedList = []
      const deductList = []
      let total = Number(data.score)
      if (!Number.isFinite(total)) total = 0
      
      // Recalculate earned/deduct rules based on new score
      const rules = result.value.rulesWithPoints || []
      
      for (const r of rules) {
        // Find score for this rule
        // The rule text is r.text
        const rs = ruleScoreMap.get(r.text) // backend returns title which matches r.text
        let percent = Number(rs?.score)
        if (!Number.isFinite(percent)) percent = 0
        percent = Math.max(0, Math.min(100, percent))
        
        const earned = Math.round(r.points * percent / 100)
        const miss = Math.max(0, r.points - earned)
        
        // We don't have meta info (suggestion/scoring) easily accessible here unless we stored it in rulesWithPoints
        // But rules in UploadCard was constructed with points.
        // Let's assume r has what we need or we just omit suggestion/scoring update for now.
        
        earnedList.push({ 
          id: r.id, 
          text: r.text, 
          earned, 
          reason: rs?.reason || '',
          suggestion: '', // Lost, but acceptable for re-score display
          scoring: ''
        })
        
        if (miss > 0) {
          deductList.push({ 
            id: r.id, 
            text: r.text, 
            points: miss, 
            checked: true, // Default checked for new deductions
            reason: rs?.reason || '',
            suggestion: '',
            scoring: ''
          })
        }
      }

      setLastScoreResult({
        ...result.value,
        score: data.score,
        evaluationText: data.summary,
        deductions: data.deductions || [],
        earnedRules: earnedList,
        deductRules: deductList,
        ignoredDeductionsPoints: accumulatedIgnored,
        hasSupplementary: accumulatedSupp
      })
      
      // Reset inputs
      ignoredDeductions.value = []
      deductionsFeedbackMap.value = {}
      supplementaryInstruction.value = ''
      
      alert('重新评分完成！分数已更新。')
    }
  } catch (e) {
    alert('重新评分失败：' + e.message)
  } finally {
    reScoring.value = false
  }
}

function getStudentImgSrc() {
  if (!result.value.fileImage) return ''
  const mime = result.value.mimeType || 'image/png'
  if (result.value.fileImage.startsWith('data:')) return result.value.fileImage
  return `data:${mime};base64,${result.value.fileImage}`
}

function openPreview(src) {
  previewImageSrc.value = src
}
</script>

<style scoped>
.grid-2 {
  display: grid;
  grid-template-columns: 1fr 1fr;
}
.flex-col { flex-direction: column; }
.h-full { height: 100%; }
.flex-1 { flex: 1 1 0%; }
.mt-auto { margin-top: auto; }
.mb-4 { margin-bottom: 16px; }

.img-preview {
  max-width: 100%;
  max-height: 300px;
  cursor: zoom-in;
  border-radius: 4px;
  transition: transform 0.2s;
}
.img-preview:hover {
  transform: scale(1.02);
}
.bg-gray-50 { background: #f9fafb; }
.p-4 { padding: 16px; }
.p-0 { padding: 0 !important; }
</style>
