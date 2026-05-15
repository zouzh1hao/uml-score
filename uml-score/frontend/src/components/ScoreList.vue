<template>
  <div class="card">
    <div class="card-header inline justify-between w-full">
      <div>
        <h2 class="card-title">近期作业</h2>
      </div>
      <button class="btn btn-primary" @click="showModal = true">新建作业</button>
    </div>
    <div class="card-body">
      <div class="list">
        <div v-for="group in groupedAssignments" :key="group.type" class="group-section">
          <div class="list-header muted text-16 pl-12 mt-8 mb-4 fw-600" style="background: rgba(0,0,0,0.02); line-height: 32px;">{{ group.typeName }}</div>
          <div class="group-items-scroll">
            <div class="list-item cursor-pointer" v-for="item in group.items" :key="item.id">
              <div @click="open(item.id)" class="flex-1">
                <div class="fw-600">{{ item.name }}</div>
                <div class="muted text-12">{{ item.date }}</div>
              </div>
              <div class="inline gap-8">
                <div class="score">
                  <span>{{ item.records ?? 0 }}</span>
                  <span class="muted">人</span>
                </div>
                <button class="btn" @click.stop="openRules(item)">编辑</button>
                <button class="btn btn-danger-ghost" @click.stop="onDelete(item)">删除</button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="showModal" class="modal-backdrop" @click.self="closeModal">
      <div class="card assignment-form-dialog new-assignment-dialog dialog dialog-vertical">
        <div class="card-header">
          <h3 class="card-title">新建作业</h3>
        </div>
        <div class="card-body">
          <div class="grid gap-12">
            <div>
              <label class="muted label-block">从已有作业复制（可选）</label>
              <select class="input" @change="onCopyFromChange($event)">
                <option value="">创建空白作业</option>
                <option v-for="a in allAssignments" :key="a.id" :value="a.id">{{ a.name }} ({{ getTypeName(a.type) }})</option>
              </select>
            </div>
            <div>
              <label class="muted label-block">作业名称</label>
              <input class="input" v-model="formName" placeholder="请输入作业名称">
            </div>
            <div>
              <label class="muted label-block">作业要求</label>
              <textarea class="input" v-model="formQuestion" rows="3" placeholder="请输入作业要求"></textarea>
            </div>
            <div>
              <label class="muted label-block">参考答案图片 (可选)</label>
              <div class="file-upload-wrapper">
                <input type="file" accept="image/*" @change="onRefImageChange" class="file-input" id="refImageUpload">
                <label for="refImageUpload" class="file-upload-label">
                  <span class="upload-icon">📁</span> 选择图片
                </label>
                <span class="file-name" v-if="!formReferenceImage">未选择任何文件</span>
                <span class="file-name text-green-600" v-else>已选择图片</span>
              </div>
              <div v-if="formReferenceImage" class="mt-4 flex items-center gap-4">
                <img :src="formReferenceImage" style="max-height: 100px; border: 1px solid #ddd; border-radius: 4px;">
                <button class="btn btn-danger-ghost" @click="formReferenceImage = ''">清除</button>
              </div>
            </div>
            <div>
              <label class="muted label-block">作业类型</label>
              <select class="input" v-model="formType">
                <option :value="null" disabled>请选择作业类型</option>
                <option value="usecase">用例图</option>
                <option value="class">类图</option>
                <option value="sequence">顺序图</option>
              </select>
            </div>
            <div>
              <label class="muted label-block">评分规则</label>
              <div v-if="!formType" class="muted text-sm">
                请先选择作业类型
              </div>
              <div v-else-if="formType === 'usecase'" class="grid gap-8">
                <div v-for="(item, idx) in ruleInputs" :key="idx" class="rule-item grid gap-4 p-8 border rounded bg-gray-50">
                  <div class="flex justify-between items-center">
                    <span class="font-bold">{{ item.title }}</span>
                    <span class="text-xs muted">{{ item.scoring ? '包含评分说明' : '无评分说明' }}</span>
                  </div>
                  <div class="grid gap-4">
                    <input class="input input-sm" v-model="item.suggestion" placeholder="建议 (Suggestion)">
                    <textarea class="input input-sm" v-model="item.scoring" rows="2" placeholder="评分说明 (Scoring Criteria)"></textarea>
                  </div>
                </div>
              </div>
              <div v-else-if="formType === 'class'" class="grid gap-8">
                <div v-for="(item, idx) in ruleInputs" :key="idx" class="rule-item grid gap-4 p-8 border rounded bg-gray-50">
                  <div class="flex justify-between items-center">
                    <span class="font-bold">{{ item.title }}</span>
                    <span class="text-xs muted">{{ item.scoring ? '包含评分说明' : '无评分说明' }}</span>
                  </div>
                  <div class="grid gap-4">
                    <input class="input input-sm" v-model="item.suggestion" placeholder="建议 (Suggestion)">
                    <textarea class="input input-sm" v-model="item.scoring" rows="2" placeholder="评分说明 (Scoring Criteria)"></textarea>
                  </div>
                </div>
              </div>
              <div v-else-if="formType === 'sequence'" class="grid gap-8">
                <div v-for="(item, idx) in ruleInputs" :key="idx" class="rule-item grid gap-4 p-8 border rounded bg-gray-50">
                  <div class="flex justify-between items-center">
                    <span class="font-bold">{{ item.title }}</span>
                    <span class="text-xs muted">{{ item.scoring ? '包含评分说明' : '无评分说明' }}</span>
                  </div>
                  <div class="grid gap-4">
                    <input class="input input-sm" v-model="item.suggestion" placeholder="建议 (Suggestion)">
                    <textarea class="input input-sm" v-model="item.scoring" rows="2" placeholder="评分说明 (Scoring Criteria)"></textarea>
                  </div>
                </div>
              </div>
            </div>
            <div class="muted">作业时间：{{ nowText }}</div>
            <div class="inline justify-end">
              <button class="btn" @click="closeModal">取消</button>
              <button class="btn btn-primary" @click="createAssignment" :disabled="!formName.trim()">创建</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div v-if="showRulesModal" class="modal-backdrop" @click.self="closeRules">
      <div class="card assignment-form-dialog dialog dialog-vertical">
        <div class="card-header">
          <h3 class="card-title">评分规则</h3>
        </div>
        <div class="card-body">
          <div class="grid gap-12">
            <div>
              <label class="muted label-block">作业名称</label>
              <input class="input" v-model="editName">
            </div>
            <div>
              <label class="muted label-block">作业题目</label>
              <textarea class="input" v-model="editQuestion" rows="3"></textarea>
            </div>
            <div>
              <label class="muted label-block">参考答案图片 (可选)</label>
              <div class="file-upload-wrapper">
                <input type="file" accept="image/*" @change="onEditRefImageChange" class="file-input" id="editRefImageUpload">
                <label for="editRefImageUpload" class="file-upload-label">
                  <span class="upload-icon">📁</span> 选择图片
                </label>
                <span class="file-name" v-if="!editReferenceImage">未选择任何文件</span>
                <span class="file-name text-green-600" v-else>已有图片</span>
              </div>
              <div v-if="editReferenceImage" class="mt-4 flex items-center gap-4">
                <img :src="editReferenceImage" style="max-height: 100px; border: 1px solid #ddd; border-radius: 4px;">
                <button class="btn btn-danger-ghost" @click="editReferenceImage = ''">清除</button>
              </div>
            </div>
            <div>
              <label class="muted label-block">作业类型</label>
              <select class="input" v-model="editType" @change="onEditTypeChange">
                <option value="usecase">用例图</option>
                <option value="class">类图</option>
                <option value="sequence">顺序图</option>
              </select>
            </div>
            <div class="grid gap-12">
              <div v-for="(r, i) in editRuleItems" :key="`rule-${i}-${r.title}`" class="grid gap-8">
                <label class="muted label-block fw-600">{{ r.title }}</label>
                <label class="muted label-block">Suggested answer</label>
                <textarea class="input" v-model="editRuleItems[i].suggestion" rows="2"></textarea>
                <label class="muted label-block">Scores</label>
                <textarea class="input" v-model="editRuleItems[i].scoring" rows="4"></textarea>
              </div>
            </div>
            <div class="inline justify-end">
              <button class="btn" @click="closeRules">取消</button>
              <button class="btn btn-primary" @click="saveRules" :disabled="!editName.trim()">保存</button>
            </div>
          </div>
        </div>
      </div>
    </div>
    <div v-if="showDeleteModal" class="modal-backdrop">
      <div class="card max-420 dialog">
        <div class="card-header inline justify-between w-full">
          <h3 class="card-title text-red">确认删除</h3>
        </div>
        <div class="card-body">
          <div class="mb-12">
            确定要删除作业“<span class="fw-600">{{ itemToDelete?.name }}</span>”吗？
          </div>
          <div class="muted text-14 mb-16">
            此操作不可恢复，删除后所有相关的评分记录也将一并移除，请谨慎操作。
          </div>
          <div class="inline justify-end">
            <button class="btn" @click="closeDelete">取消</button>
            <button class="btn btn-danger" @click="confirmDelete">确认删除</button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { ref, computed, watch, onMounted } from 'vue'
import { assignments, addAssignment, updateAssignment, removeAssignment, loadAssignments } from '../store/assignments'
const router = useRouter()
const allAssignments = computed(() => assignments.value || [])
const groupedAssignments = computed(() => {
  const groups = {}
  const list = assignments.value || []
  for (const item of list) {
    const t = item.type || 'other'
    if (!groups[t]) {
      groups[t] = {
        type: t,
        typeName: getTypeName(t) || '其他',
        items: []
      }
    }
    groups[t].items.push(item)
  }
  const order = ['usecase', 'class', 'sequence']
  return Object.values(groups).sort((a, b) => {
    const ia = order.indexOf(a.type)
    const ib = order.indexOf(b.type)
    if (ia !== -1 && ib !== -1) return ia - ib
    if (ia !== -1) return -1
    if (ib !== -1) return 1
    return 0
  })
})
function open(id) {
  router.push(`/assignment/${id}`)
}
const showModal = ref(false)
const formName = ref('')
const formQuestion = ref('')
const formType = ref(null)
const formReferenceImage = ref('')
const ruleInputs = ref([])

watch(formType, (val) => {
  if (!val) {
    ruleInputs.value = []
    return
  }
  const template = buildRuleTemplate(val)
  ruleInputs.value = template.map(t => ({
    title: t.title,
    suggestion: '',
    scoring: t.scoring
  }))
})
const nowText = computed(() => {
  const d = new Date()
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  const hh = String(d.getHours()).padStart(2, '0')
  const mm = String(d.getMinutes()).padStart(2, '0')
  return `${y}-${m}-${day} ${hh}:${mm}`
})

// 移除之前重复声明的 createAssignment 函数（它应该在脚本末尾定义）
// 此处我们不声明 createAssignment，因为它已经在下方定义了

const showRulesModal = ref(false)
const selectedItem = ref(null)
const editName = ref('')
const editQuestion = ref('')
const editType = ref('usecase')
const editReferenceImage = ref('')
const editRuleItems = ref([])
function getTypeName(type) {
  const map = {
    usecase: '用例图',
    class: '类图',
    sequence: '顺序图'
  }
  return map[type] || ''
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
function buildRuleTemplate(type) {
  if (type === 'sequence') {
    return [
      { title: 'Objects（对象）', suggestion: '', scoring: 'The full score is 33 points, only if at least four suggested objects are included. Deduct 6.6 points for missing each essential object when fewer than four are present. No deduction for additional reasonable objects.' },
      { title: 'Messages（消息）', suggestion: '', scoring: 'The full score is 33 points based on overall rationality. Deduct 3.3 points for each missing essential message. Deduct 1.65 points for ambiguous message naming (maximum deduction 10 points). Deduct 1.65 points for unreasonable or missing parameters (maximum deduction 6.6 points)' },
      { title: 'the order of identified messages（消息的顺序）', suggestion: '', scoring: 'The full score is 34 points. Deduct 6.8 points for each major ordering error. Deduct 3.4 points for minor sequencing inconsistencies.' }
    ]
  }
  if (type === 'class') {
    return [
      { title: 'Classes（类）', suggestion: '', scoring: 'The full score is 25 points, only if at least 80% of suggested essential classes are included. Deduct 5 points for missing each essential class if fewer than the required proportion are present. Deduct 5 points for each unreasonable class unrelated to the case study. No deduction for equivalent naming' },
      { title: 'Attributes（属性）', suggestion: '', scoring: 'The full score is 25 points. Each essential class should include one or two necessary attributes. If fewer than 70% of essential classes contain appropriate attributes, deduct 5 points in total. Deduct 2.5 points if unreasonable attributes exist (1–2 cases) and 5 points if more than two exist. Deduct 2.5 points if attribute naming is vague or confusing' },
      { title: 'Operations（操作）', suggestion: '', scoring: 'The full score is 25 points. If more than 70% of essential classes contain appropriate operations, no deduction applies; otherwise deduct 5 points. Deduct 2.5 points for unreasonable operations (1–2 cases) and 5 points if more than two exist. Deduct 2.5 points if operation naming is unclear' },
      { title: 'Relationships（关系）', suggestion: '', scoring: 'The full score is 25 points. Deduct 5 points for each missing essential relationship or major error (e.g., confusing aggregation with inheritance). Deduct 2.5 points for minor errors (e.g., incorrect multiplicities or navigability). No deduction for reasonable relationships beyond the suggested ones.' }
    ]
  }
  // usecase
  return [
    { title: 'Actors（角色）', suggestion: '', scoring: 'The full score is 25 points, only if at least three suggested actors are included. Deduct 8.3 points for missing each essential actor when fewer than three are present. No deduction for equivalent naming or additional reasonable actors.' },
    { title: 'Cases（用例）', suggestion: '', scoring: 'The full score is 25 points, only if at least 80% of suggested essential cases are included. Deduct 5 points for missing each essential case if fewer than the required proportion are present. Deduct 5 points for each unreasonable case unrelated to the system. No deduction for equivalent naming.' },
    { title: 'relationships among actors（角色间关系）', suggestion: '', scoring: 'The full score is 25 points based on the overall rationality. Deduct 5 points for each missing essential relationship or unreasonable connection.' },
    { title: 'relationships between actors and use cases（角色和用例间关系）', suggestion: '', scoring: 'The full score is 25 points. If no such relationships exist in the standard answer, award full points directly. Otherwise, deduct 12.5 points for missing or incorrectly identifying each such relationship.' }
  ]
}
function fuzzyMatch(t1, t2) {
  const n1 = String(t1 || '').replace(/[^a-zA-Z0-9]/g, '').toLowerCase()
  const n2 = String(t2 || '').replace(/[^a-zA-Z0-9]/g, '').toLowerCase()
  // 如果完全相等
  if (n1 === n2) return true
  
  // 针对特定历史遗留名称的特殊匹配
  if ((n1.includes('usecases') && n2 === 'cases') || (n2.includes('usecases') && n1 === 'cases')) return true
  
  // 如果其中一个包含另一个（处理带中文说明的情况，如 "Actors" 和 "Actors（角色）"）
  // 但要小心短词，比如 "Actors" 和 "ActorsRelation"。
  // 所以我们假设模板里的 title 比较完整（带中文），而传入的可能不带中文。
  // 或者反过来。
  // 安全起见，如果英文部分完全一致，则视为匹配。
  // 如果不一致，尝试判断是否 t1 是 t2 的前缀（且长度足够）
  return n1 === n2
}

function canonicalUsecaseRuleKey(title) {
  const n = String(title || '').replace(/[^a-zA-Z0-9]/g, '').toLowerCase()
  if (!n) return ''
  if (n.includes('actors') && !n.includes('relation') && !n.includes('relationship')) return 'actors'
  if (n.includes('usecases') || n === 'cases') return 'usecases'
  if (n.includes('actorscasesrelation') || n.includes('actorsusecasesrelation') || n.includes('relationshipsbetweenactorsandusecases')) return 'actors_cases_relation'
  if (n.includes('includeextendrelation') || n.includes('include') || n.includes('extend') || n.includes('relationshipsamongactors')) return 'include_extend_relation'
  return ''
}

function canonicalClassRuleKey(title) {
  const n = String(title || '').replace(/[^a-zA-Z0-9]/g, '').toLowerCase()
  if (!n) return ''
  if (n.startsWith('classes')) return 'classes'
  if (n.startsWith('attributes')) return 'attributes'
  if (n.startsWith('operations')) return 'operations'
  if (n.includes('relationship')) return 'relationships'
  return ''
}

function mergeRuleItems(type, items) {
  const template = buildRuleTemplate(type)
  if (type === 'usecase') {
    const normalizedMap = new Map()
    for (const it of (items || [])) {
      const key = canonicalUsecaseRuleKey(it?.title)
      if (key && !normalizedMap.has(key)) normalizedMap.set(key, it)
    }
    return template.map(t => {
      const key = canonicalUsecaseRuleKey(t.title)
      let found = key ? normalizedMap.get(key) : null
      if (!found) {
        found = (items || []).find(it => it.title === t.title) || (items || []).find(it => fuzzyMatch(it.title, t.title))
      }
      return {
        title: t.title,
        suggestion: String(found?.suggestion || ''),
        scoring: String(found?.scoring || '')
      }
    })
  }
  if (type === 'class') {
    const normalizedMap = new Map()
    for (const it of (items || [])) {
      const key = canonicalClassRuleKey(it?.title)
      if (key && !normalizedMap.has(key)) normalizedMap.set(key, it)
    }
    return template.map(t => {
      const key = canonicalClassRuleKey(t.title)
      let found = key ? normalizedMap.get(key) : null
      if (!found) {
        found = (items || []).find(it => it.title === t.title) || (items || []).find(it => fuzzyMatch(it.title, t.title))
      }
      return {
        title: t.title,
        suggestion: String(found?.suggestion || ''),
        scoring: String(found?.scoring || '')
      }
    })
  }
  return template.map(t => {
    // Try exact match first
    let found = (items || []).find(it => it.title === t.title)
    if (!found) {
      // Try fuzzy match
      found = (items || []).find(it => fuzzyMatch(it.title, t.title))
    }
    return {
      title: t.title,
      suggestion: String(found?.suggestion || ''),
      scoring: String(found?.scoring || '')
    }
  })
}
function parseLegacyTitles(text) {
  const raw = String(text || '').split(/[;；，,、\s]+/).map(v => normalizeRuleName(v)).filter(v => v)
  const uniq = []
  for (const r of raw) {
    if (!uniq.includes(r)) uniq.push(r)
  }
  return uniq
}

function onEditTypeChange() {
  editRuleItems.value = buildRuleTemplate(editType.value)
}

function openRules(item) {
  selectedItem.value = item
  editName.value = item.name
  editQuestion.value = item.questionText || ''
  editReferenceImage.value = item.referenceImage || ''
  let json = null
  try {
    json = JSON.parse(String(item.rules || '').trim())
  } catch {}
  editType.value = json?.type || item.type || 'usecase'
  const parsedItems = Array.isArray(json?.items)
    ? json.items.map(it => ({ title: it.title, suggestion: it.suggestion, scoring: it.scoring }))
    : parseLegacyTitles(item.rules || '').map(t => ({ title: t, suggestion: '', scoring: '' }))
  editRuleItems.value = mergeRuleItems(editType.value, parsedItems)
  showRulesModal.value = true
}
function closeRules() {
  showRulesModal.value = false
  selectedItem.value = null
}
function saveRules() {
  if (!selectedItem.value) return
  const rulesObj = {
    type: editType.value,
    items: editRuleItems.value.map(it => ({
      title: it.title,
      suggestion: String(it.suggestion || '').trim(),
      scoring: String(it.scoring || '').trim()
    }))
  }
  const items = editRuleItems.value.map((it, index) => ({
    aspectKey: it.title,
    title: it.title,
    suggestion: String(it.suggestion || '').trim(),
    scoring: String(it.scoring || '').trim(),
    sortOrder: index
  }))
  updateAssignment(selectedItem.value.id, editName.value.trim(), editType.value, JSON.stringify(rulesObj), String(editQuestion.value || '').trim(), items, editReferenceImage.value)
  closeRules()
}

function onCopyFromChange(e) {
  const id = e.target.value
  if (!id) {
    // Reset to default empty state if "No copy" is selected
    resetForm()
    return
  }
  
  const item = allAssignments.value.find(a => String(a.id) === String(id))
  if (!item) return

  // 1. Copy Name (maybe append - Copy?) -> Requirement says "directly copy all info... for modification"
  // Usually when copying for a new one, we might want a new name.
  // But let's just copy the name and let user edit.
  formName.value = item.name
  formQuestion.value = item.questionText || ''
  
  // 2. Copy Type
  let type = item.type || 'usecase'
  if (!['usecase', 'class', 'sequence'].includes(type)) {
    type = 'usecase'
  }
  formType.value = type
  
  // 3. Copy Rules
  // We need to parse the rules from the source assignment
  let json = null
  try {
    json = JSON.parse(String(item.rules || '').trim())
  } catch {}
  
  const parsedItems = Array.isArray(json?.items)
    ? json.items.map(it => ({ title: it.title, suggestion: it.suggestion, scoring: it.scoring }))
    : parseLegacyTitles(item.rules || '').map(t => ({ title: t, suggestion: '', scoring: '' }))
    
  // Merge with template to ensure structure is correct for the type
  const merged = mergeRuleItems(type, parsedItems)
  
  // Use setTimeout to ensure this runs after the formType watcher updates ruleInputs
  setTimeout(() => {
    ruleInputs.value = merged.map(t => ({
      title: t.title,
      suggestion: t.suggestion,
      scoring: t.scoring
    }))
  }, 0)
}

function resetForm() {
  formName.value = ''
  formQuestion.value = ''
  formReferenceImage.value = ''
  formType.value = null
  ruleInputs.value = []
}

function closeModal() {
  showModal.value = false
  resetForm()
  // Manually reset the select if needed, or just let it be.
  // Ideally bind v-model to a variable `copySourceId` and reset it.
}

async function createAssignment() {
  const rulesObj = {
    type: formType.value,
    items: ruleInputs.value.map(it => ({
      title: it.title,
      suggestion: String(it.suggestion || '').trim(),
      scoring: String(it.scoring || '').trim()
    }))
  }
  const items = ruleInputs.value.map((it, index) => ({
    aspectKey: it.title,
    title: it.title,
    suggestion: String(it.suggestion || '').trim(),
    scoring: String(it.scoring || '').trim(),
    sortOrder: index
  }))
  await addAssignment(formName.value.trim(), JSON.stringify(rulesObj), formType.value, String(formQuestion.value || '').trim(), items, formReferenceImage.value)
  closeModal()
}

const showDeleteModal = ref(false)
const itemToDelete = ref(null)

function onDelete(item) {
  itemToDelete.value = item
  showDeleteModal.value = true
}

function closeDelete() {
  showDeleteModal.value = false
  itemToDelete.value = null
}

async function confirmDelete() {
  if (!itemToDelete.value) return
  await removeAssignment(itemToDelete.value.id)
  closeDelete()
}

function onRefImageChange(e) {
  const file = e.target.files?.[0]
  if (file) {
    readAsDataUrl(file).then(res => formReferenceImage.value = res)
  }
}

function onEditRefImageChange(e) {
  const file = e.target.files?.[0]
  if (file) {
    readAsDataUrl(file).then(res => editReferenceImage.value = res)
  }
}

function readAsDataUrl(file) {
  return new Promise((resolve) => {
    const reader = new FileReader()
    reader.onload = (e) => resolve(e.target.result)
    reader.readAsDataURL(file)
  })
}

onMounted(() => {
  loadAssignments()
})
</script>
<style scoped>
.text-red {
  color: #dc2626;
}
.text-16 { font-size: 16px; }
.fw-600 { font-weight: 600; }
.btn-danger {
  background: #dc2626;
  color: white;
  border: none;
}
.btn-danger:hover {
  background: #b91c1c;
}
.btn-danger-ghost {
  background: transparent;
  color: #ef4444;
  border: 1px solid transparent;
}
.btn-danger-ghost:hover {
  background: rgba(239, 68, 68, 0.1);
  border-color: rgba(239, 68, 68, 0.2);
}
.new-assignment-dialog {
  height: 800px;
}
.assignment-form-dialog {
  width: 760px;
}
.group-items-scroll {
  max-height: 280px;
  overflow-y: auto;
  display: grid;
  gap: 12px;
  padding-right: 4px; /* 防止滚动条遮挡内容 */
}
/* 自定义滚动条样式 (可选) */
.group-items-scroll::-webkit-scrollbar {
  width: 6px;
}
.group-items-scroll::-webkit-scrollbar-thumb {
  background-color: rgba(0, 0, 0, 0.2);
  border-radius: 3px;
}
.group-items-scroll::-webkit-scrollbar-track {
  background-color: transparent;
}
textarea.input {
  resize: vertical;
  width: 100%;
  box-sizing: border-box;
  font-family: inherit; /* Use default font, maybe Noto Sans SC or whatever */
  font-size: 14px;
  line-height: 1.6;
}
select.input {
  appearance: none;
  background-image: url("data:image/svg+xml;charset=UTF-8,%3csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3e%3cpolyline points='6 9 12 15 18 9'%3e%3c/polyline%3e%3c/svg%3e");
  background-repeat: no-repeat;
  background-position: right 0.75rem center;
  background-size: 1em;
  padding-right: 2.5rem;
}

/* 自定义文件上传样式 */
.file-upload-wrapper {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 4px;
}
.file-input {
  display: none; /* 隐藏原生输入框 */
}
.file-upload-label {
  display: inline-flex;
  align-items: center;
  padding: 8px 16px;
  background-color: #f3f4f6;
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  color: #374151;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s ease;
}
.file-upload-label:hover {
  background-color: #e5e7eb;
  border-color: #d1d5db;
}
.upload-icon {
  margin-right: 6px;
  font-size: 16px;
}
.file-name {
  font-size: 13px;
  color: #6b7280;
}
.text-green-600 {
  color: #059669;
}
</style>
