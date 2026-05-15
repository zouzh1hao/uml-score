import { createRouter, createWebHistory } from 'vue-router'
import Home from '../pages/Home.vue'
import AssignmentReview from '../pages/AssignmentReview.vue'
import ScoreResult from '../pages/ScoreResult.vue'
import ModelEvaluation from '../pages/ModelEvaluation.vue'

export default createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: Home },
    { path: '/assignment/:id', component: AssignmentReview, props: true },
    { path: '/score-result', component: ScoreResult },
    { path: '/model-evaluation', component: ModelEvaluation }
  ],
  scrollBehavior() {
    return { top: 0 }
  }
})
