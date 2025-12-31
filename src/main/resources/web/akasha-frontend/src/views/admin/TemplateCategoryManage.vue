<template>
  <div class="page-container">
    <div class="page-header">
      <h1>模板分类</h1>
      <a-button type="primary" @click="openCreate">
        <template #icon><icon-plus /></template>
        新建分类
      </a-button>
    </div>

    <a-table :data="categories" :loading="loading" :pagination="false" row-key="id">
      <template #columns>
        <a-table-column title="名称" :width="220">
          <template #cell="{ record }">{{ record.name }}</template>
        </a-table-column>
        <a-table-column title="描述">
          <template #cell="{ record }">{{ record.description || '-' }}</template>
        </a-table-column>
        <a-table-column title="排序" :width="120">
          <template #cell="{ record }">{{ record.sortOrder }}</template>
        </a-table-column>
        <a-table-column title="操作" :width="220">
          <template #cell="{ record }">
            <a-space>
              <a-button size="small" @click="openEdit(record)">编辑</a-button>
              <a-button size="small" status="danger" @click="handleDelete(record.id, record.name)">删除</a-button>
            </a-space>
          </template>
        </a-table-column>
      </template>
    </a-table>

    <a-modal
      v-model:visible="modalVisible"
      :title="editingId ? '编辑分类' : '新建分类'"
      :ok-loading="saving"
      @ok="submit"
      @cancel="reset"
    >
      <a-form :model="form" layout="vertical">
        <a-form-item label="名称" required>
          <a-input v-model="form.name" placeholder="如 meeting / spec / note" />
        </a-form-item>
        <a-form-item label="描述">
          <a-input v-model="form.description" placeholder="可选" />
        </a-form-item>
        <a-form-item label="排序">
          <a-input-number v-model="form.sortOrder" :min="0" :max="9999" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { Message, Modal } from '@arco-design/web-vue'
import {
  createTemplateCategory,
  deleteTemplateCategory,
  listTemplateCategories,
  updateTemplateCategory,
  type TemplateCategory
} from '@/api/templateCategory'

const loading = ref(false)
const saving = ref(false)
const categories = ref<TemplateCategory[]>([])

async function refresh() {
  loading.value = true
  try {
    categories.value = await listTemplateCategories()
  } finally {
    loading.value = false
  }
}

onMounted(refresh)

const modalVisible = ref(false)
const editingId = ref<number | null>(null)
const form = reactive<{ name: string; description: string; sortOrder: number }>({
  name: '',
  description: '',
  sortOrder: 0
})

function openCreate() {
  editingId.value = null
  form.name = ''
  form.description = ''
  form.sortOrder = 0
  modalVisible.value = true
}

function openEdit(c: TemplateCategory) {
  editingId.value = c.id
  form.name = c.name
  form.description = c.description || ''
  form.sortOrder = c.sortOrder || 0
  modalVisible.value = true
}

function reset() {
  modalVisible.value = false
  editingId.value = null
}

async function submit() {
  if (!form.name.trim()) return Message.warning('请输入名称')
  saving.value = true
  try {
    if (editingId.value) {
      await updateTemplateCategory(editingId.value, {
        name: form.name.trim(),
        description: form.description.trim() || undefined,
        sortOrder: form.sortOrder
      })
      Message.success('已更新')
    } else {
      await createTemplateCategory({
        name: form.name.trim(),
        description: form.description.trim() || undefined,
        sortOrder: form.sortOrder
      })
      Message.success('已创建')
    }
    reset()
    await refresh()
  } finally {
    saving.value = false
  }
}

function handleDelete(id: number, name: string) {
  Modal.confirm({
    title: '确认删除分类？',
    content: name,
    okButtonProps: { status: 'danger' },
    onOk: async () => {
      await deleteTemplateCategory(id)
      Message.success('已删除')
      await refresh()
    }
  })
}
</script>

<style scoped>
.page-container { max-width: 1100px; margin: 0 auto; padding: 24px; }
.page-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 16px; }
.page-header h1 { margin: 0; }
</style>

