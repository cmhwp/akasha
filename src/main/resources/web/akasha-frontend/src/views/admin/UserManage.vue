<template>
  <div>
    <h1>用户管理</h1>
    <a-table :data="users" :loading="loading" :pagination="pagination" @page-change="handlePageChange">
      <template #columns>
        <a-table-column title="ID" data-index="id" :width="80" />
        <a-table-column title="用户名" data-index="username" />
        <a-table-column title="昵称" data-index="nickname" />
        <a-table-column title="邮箱" data-index="email" />
        <a-table-column title="状态" :width="100">
          <template #cell="{ record }">
            <a-tag :color="record.status === 1 ? 'green' : 'red'">
              {{ record.status === 1 ? '正常' : '禁用' }}
            </a-tag>
          </template>
        </a-table-column>
        <a-table-column title="管理员" :width="80">
          <template #cell="{ record }">
            <a-tag v-if="record.admin" color="blue">是</a-tag>
          </template>
        </a-table-column>
        <a-table-column title="操作" :width="200">
          <template #cell="{ record }">
            <a-space>
              <a-button size="small" @click="toggleStatus(record)">
                {{ record.status === 1 ? '禁用' : '启用' }}
              </a-button>
              <a-button size="small" @click="toggleAdmin(record)">
                {{ record.admin ? '取消管理员' : '设为管理员' }}
              </a-button>
            </a-space>
          </template>
        </a-table-column>
      </template>
    </a-table>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { listUsers, updateUserStatus, setUserAdmin, type AdminUser } from '@/api/admin'
import { Message } from '@arco-design/web-vue'

const loading = ref(false)
const users = ref<AdminUser[]>([])
const pagination = reactive({ current: 1, pageSize: 20, total: 0 })

async function fetchUsers() {
  loading.value = true
  try {
    const res = await listUsers({ page: pagination.current, size: pagination.pageSize })
    users.value = res.records
    pagination.total = res.total
  } finally {
    loading.value = false
  }
}

function handlePageChange(page: number) {
  pagination.current = page
  fetchUsers()
}

async function toggleStatus(user: AdminUser) {
  await updateUserStatus(user.id, user.status === 1 ? 0 : 1)
  Message.success('操作成功')
  fetchUsers()
}

async function toggleAdmin(user: AdminUser) {
  await setUserAdmin(user.id, !user.admin)
  Message.success('操作成功')
  fetchUsers()
}

onMounted(fetchUsers)
</script>

<style scoped>
h1 { margin-bottom: 24px; }
</style>
