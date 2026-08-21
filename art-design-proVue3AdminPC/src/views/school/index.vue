<template>
  <div class="school-page art-full-height">
    <ElCard class="art-table-card">
      <ArtTableHeader :loading="loading" @refresh="loadData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="openDialog('add')" v-ripple>新增学校</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ElTable v-loading="loading" :data="schools" stripe>
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn prop="name" label="学校名称" min-width="220" />
        <ElTableColumn prop="code" label="学校编码" width="140">
          <template #default="{ row }">{{ row.code || '--' }}</template>
        </ElTableColumn>
        <ElTableColumn prop="sort" label="排序" width="90" />
        <ElTableColumn prop="enabled" label="状态" width="100">
          <template #default="{ row }">
            <ElTag :type="row.enabled === 1 ? 'success' : 'info'">{{ row.enabled === 1 ? '启用' : '停用' }}</ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <ElButton size="small" link type="primary" @click="openDialog('edit', row)">编辑</ElButton>
            <ElButton size="small" link type="danger" @click="removeSchool(row)">删除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>
    </ElCard>

    <!-- 学校编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增学校' : '编辑学校'" width="520px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="90px">
        <ElFormItem label="学校名称" prop="name">
          <ElInput v-model="formData.name" placeholder="请输入学校名称" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="学校编码" prop="code">
          <ElInput v-model="formData.code" placeholder="请输入学校编码（可选）" maxlength="32" />
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="formData.sort" :min="0" :max="9999" />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="formData.enabled" :active-value="1" :inactive-value="0" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="submitting" @click="handleSubmit">提交</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { reactive } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, type FormInstance, type FormRules } from 'element-plus'
  import {
    fetchSchoolTree,
    fetchCreateSchool,
    fetchUpdateSchool,
    fetchDeleteSchool
  } from '@/api/admin/school'

  defineOptions({ name: 'School' })

  type SchoolRow = Api.School.SchoolItem

  const loading = ref(false)
  const schools = ref<SchoolRow[]>([])

  const loadData = async () => {
    loading.value = true
    try {
      const list = await fetchSchoolTree()
      schools.value = (list || []).map((s) => ({
        id: s.id,
        name: s.name,
        code: s.code,
        sort: s.sort,
        enabled: s.enabled
      }))
    } finally {
      loading.value = false
    }
  }

  const dialogVisible = ref(false)
  const dialogType = ref<'add' | 'edit'>('add')
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)

  const formData = reactive<Api.School.SchoolSaveParams>({
    name: '',
    code: '',
    sort: 0,
    enabled: 1
  })

  const rules: FormRules = {
    name: [{ required: true, message: '请输入学校名称', trigger: 'blur' }]
  }

  const openDialog = (type: 'add' | 'edit', row?: SchoolRow) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      name: row?.name || '',
      code: row?.code || '',
      sort: row?.sort ?? 0,
      enabled: row?.enabled ?? 1
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (dialogType.value === 'edit' && currentId.value) {
          await fetchUpdateSchool(currentId.value, formData)
        } else {
          await fetchCreateSchool(formData)
        }
        ElMessage.success(dialogType.value === 'edit' ? '更新成功' : '新增成功')
        dialogVisible.value = false
        loadData()
      } finally {
        submitting.value = false
      }
    })
  }

  const removeSchool = async (row: SchoolRow) => {
    await ElMessageBox.confirm(
      `确定删除「${row.name}」吗？删除后该校区的历史帖子和跑腿记录不会删除，仅显示已删除学校兜底文案。`,
      '删除学校',
      { type: 'warning' }
    )
    await fetchDeleteSchool(row.id)
    ElMessage.success('已删除')
    loadData()
  }

  onMounted(() => {
    loadData()
  })
</script>
