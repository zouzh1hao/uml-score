import { ref } from 'vue'
import {
  fetchAssignments,
  fetchAssignmentDetail,
  fetchAssignmentSubmissions,
  createAssignment,
  updateAssignment as updateAssignmentApi,
  deleteAssignment as deleteAssignmentApi,
  createSubmission,
  updateSubmission
} from '../api'

export const assignments = ref([])
export const lastScoreResult = ref(null)

export async function loadAssignments() {
  try {
    const data = await fetchAssignments()
    assignments.value = Array.isArray(data)
      ? data.map(a => ({
          id: a.id,
          name: a.name,
          date: a.createdAt || '',
          rules: a.rules || '',
          questionText: a.questionText || '',
          records: a.submissionCount || 0,
          type: a.type,
          referenceImage: a.referenceImage || '',
          submissions: [],
          ruleItems: Array.isArray(a.items) ? a.items : []
        }))
      : []
    return assignments.value
  } catch {
    assignments.value = []
    return []
  }
}

export async function loadAssignmentDetail(id) {
  try {
    return await fetchAssignmentDetail(id)
  } catch {
    return null
  }
}

export async function loadAssignmentSubmissions(id) {
  try {
    return await fetchAssignmentSubmissions(id)
  } catch {
    return []
  }
}

export async function addAssignment(name, rules, type, questionText, items, referenceImage) {
  try {
    const data = await createAssignment({ name, type, rulesJson: rules, questionText, items: items || [], referenceImage: referenceImage || '' })
    await loadAssignments()
    return data?.id ?? null
  } catch {
    return null
  }
}

export async function updateAssignment(id, name, type, rules, questionText, items, referenceImage) {
  try {
    await updateAssignmentApi(id, { name, type, rulesJson: rules, questionText, items: items || [], referenceImage: referenceImage || '' })
    await loadAssignments()
    return true
  } catch {
    return false
  }
}

export async function removeAssignment(id) {
  try {
    await deleteAssignmentApi(id)
    await loadAssignments()
    return true
  } catch {
    return false
  }
}

export async function addAssignmentRecord(assignmentId, record) {
  try {
    return await createSubmission(assignmentId, record)
  } catch {
    return null
  }
}

export async function updateAssignmentRecord(submissionId, record) {
  try {
    await updateSubmission(submissionId, record)
    return true
  } catch {
    return false
  }
}

export function setLastScoreResult(result) {
  lastScoreResult.value = result
}
