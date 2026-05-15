<template>
  <div>
    <div class="hero card container mt-8">
      <h1 class="title">系统与功能使用简介</h1>
      <p class="subtitle">本系统用于 UML 作业智能评分与结果复核。支持创建和管理作业、配置评分规则与参考答案，上传学生 UML 图片或文本并选择模型进行评分；系统会生成分数、评价与扣分点，教师可在结果页复核后保存记录，并在作业详情中查看统计分析。</p>
    </div>
    <div class="container grid-2">
      <UploadCard />
      <ScoreList />
    </div>
  </div>
</template>

<script setup>
import UploadCard from '../components/UploadCard.vue'
import ScoreList from '../components/ScoreList.vue'
</script>
