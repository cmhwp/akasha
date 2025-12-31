<template>
  <div class="page-container">
    <div class="page-header">
      <h1>审计日志</h1>
      <a-space>
        <a-input v-model="filters.action" placeholder="按 action 过滤（可选）" style="width: 220px" allow-clear />
        <a-button type="primary" @click="applyFilters">查询</a-button>
      </a-space>
    </div>

    <a-table :data="logs" :loading="loading" :pagination="false" row-key="id">
      <template #columns>
        <a-table-column title="时间" :width="180">
          <template #cell="{ record }">{{ record.createdAt }}</template>
        </a-table-column>
        <a-table-column title="动作" :width="220">
          <template #cell="{ record }">
            <a-tag>{{ record.action }}</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作者" :width="220">
          <template #cell="{ record }">
            <a-space v-if="record.actor">
              <a-avatar :size="28" :image-url="record.actor.avatar || undefined">
                {{ (record.actor.nickname || record.actor.username || 'U').charAt(0) }}
              </a-avatar>
              <span>{{ record.actor.nickname || record.actor.username }}</span>
            </a-space>
            <span v-else>-</span>
          </template>
        </a-table-column>
        <a-table-column title="目标用户" :width="220">
          <template #cell="{ record }">
            <a-space v-if="record.target">
              <a-avatar :size="28" :image-url="record.target.avatar || undefined">
                {{ (record.target.nickname || record.target.username || 'U').charAt(0) }}
              </a-avatar>
              <span>{{ record.target.nickname || record.target.username }}</span>
            </a-space>
            <span v-else>-</span>
          </template>
        </a-table-column>
        <a-table-column title="详情">
          <template #cell="{ record }">
            <span>{{ record.detail || '-' }}</span>
          </template>
        </a-table-column>
      </template>
      <template #empty>
        <a-empty description="暂无审计记录" />
      </template>
    </a-table>

    <div class="pagination">
      <a-pagination
        :current="page"
        :page-size="size"
        :total="total"
        show-total
        show-jumper
        @change="handlePageChange"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Message } from '@arco-design/web-vue'
import { getTeamAuditLogs } from '@/api/team'
import type { AuditLog } from '@/types'

const route = useRoute()
const router = useRouter()

const teamId = computed(() => Number(route.params.teamId))

const loading = ref(false)
const logs = ref<AuditLog[]>([])
const page = ref(1)
const size = ref(50)
const total = ref(0)

const filters = reactive({
  action: ''
})

async function fetchLogs() {
  loading.value = true
  try {
    const res = await getTeamAuditLogs(teamId.value, {
      page: page.value,
      size: size.value,
      action: filters.action || undefined
    })
    logs.value = res.records
    total.value = res.total
  } catch (e: any) {
    const msg = e?.message || '加载失败'
    Message.error(msg)
    router.replace('/app/dashboard')
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  page.value = 1
  fetchLogs()
}

function handlePageChange(p: number) {
  page.value = p
  fetchLogs()
}

onMounted(fetchLogs)
</script>

<style scoped>
.page-container { padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
.pagination { margin-top: 12px; display: flex; justify-content: flex-end; }
</style>

