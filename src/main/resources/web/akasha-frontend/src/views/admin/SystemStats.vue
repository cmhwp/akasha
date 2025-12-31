<template>
  <div>
    <h1>系统统计</h1>
    <a-row :gutter="16">
      <a-col :span="6">
        <a-card><a-statistic title="用户总数" :value="100" /></a-card>
      </a-col>
      <a-col :span="6">
        <a-card><a-statistic title="团队总数" :value="20" /></a-card>
      </a-col>
      <a-col :span="6">
        <a-card><a-statistic title="知识库总数" :value="50" /></a-card>
      </a-col>
    <a-col :span="6">
        <a-card><a-statistic title="文档总数" :value="500" /></a-card>
      </a-col>
    </a-row>
    <a-alert style="margin-top: 16px" type="info" title="提示" message="当前暂无统计接口，后续可在此扩展图表与指标。" />
  </div>
</template>

<style scoped>
h1 { margin-bottom: 24px; }
</style>
