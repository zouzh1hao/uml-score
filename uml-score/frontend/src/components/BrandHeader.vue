<template>
  <header class="header">
    <div class="brand cursor-pointer" @click="goHome">
      <div class="brand-badge"></div>
      <div>UML评分系统</div>
    </div>
    <div class="nav-links">
      <router-link to="/" class="nav-item">首页</router-link>
      <router-link to="/model-evaluation" class="nav-item">模型评估中心</router-link>
    </div>
    <button class="btn btn-ghost toggle" @click="toggleTheme">
      <span>{{ isDark ? '切换为浅色' : '切换为深色' }}</span>
    </button>
  </header>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()
const isDark = ref(false)

function goHome() {
  router.push('/')
}

function applyTheme() {
  const v = isDark.value ? 'dark' : 'light'
  document.documentElement.setAttribute('data-theme', v)
}
function toggleTheme() {
  isDark.value = !isDark.value
  applyTheme()
}
onMounted(applyTheme)
</script>

<style scoped>
.cursor-pointer { cursor: pointer; }
.nav-links {
  display: flex;
  gap: 24px;
  margin-left: 32px;
  flex: 1;
}
.nav-item {
  color: var(--text-muted);
  text-decoration: none;
  font-weight: 500;
  transition: color 0.2s;
}
.nav-item:hover, .nav-item.router-link-active {
  color: var(--primary);
}
</style>
