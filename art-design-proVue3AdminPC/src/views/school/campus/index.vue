<template>
  <div class="school-campus-page art-full-height">
    <ElCard class="art-table-card">
      <ArtTableHeader :loading="loading" @refresh="loadData">
        <template #left>
          <ElSpace wrap>
            <ElSelect
              v-model="schoolId"
              filterable
              clearable
              placeholder="选择学校"
              style="width: 240px"
              @change="loadData"
            >
              <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
            </ElSelect>
            <ElButton type="primary" :disabled="!schoolId" @click="openDialog('add')" v-ripple>新增校区</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ElTable v-loading="loading" :data="campuses" stripe>
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn prop="name" label="校区名称" min-width="200" />
        <ElTableColumn prop="location" label="地理位置" min-width="240">
          <template #default="{ row }">{{ row.location || '--' }}</template>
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
            <ElButton size="small" link type="danger" @click="removeCampus(row)">删除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>

      <ElEmpty v-if="!schoolId" description="请先选择学校" :image-size="80" />
    </ElCard>

    <!-- 校区编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增校区' : '编辑校区'" width="520px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="90px">
        <ElFormItem label="所属学校" prop="schoolId">
          <ElSelect v-model="formData.schoolId" style="width: 100%" disabled>
            <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="校区名称" prop="name">
          <ElInput v-model="formData.name" placeholder="请输入校区名称" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="地理位置" prop="location">
          <ElInput v-model="formData.location" placeholder="请输入地理位置" maxlength="256" />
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
    fetchCreateCampus,
    fetchUpdateCampus,
    fetchDeleteCampus
  } from '@/api/admin/school'

  defineOptions({ name: 'SchoolCampus' })

  type CampusRow = Api.School.CampusItem

  const loading = ref(false)
  const schoolOptions = ref<{ id: number; name: string }[]>([])
  const schoolId = ref<number>()
  const campuses = ref<CampusRow[]>([])

  const loadSchools = async () => {
    const list = await fetchSchoolTree()
    schoolOptions.value = (list || []).map((s) => ({ id: s.id, name: s.name }))
  }

  const loadData = async () => {
    if (!schoolId.value) {
      campuses.value = []
      return
    }
    loading.value = true
    try {
      const list = await fetchSchoolTree()
      const school = (list || []).find((s) => s.id === schoolId.value)
      campuses.value = school?.campuses || []
    } finally {
      loading.value = false
    }
  }

  const dialogVisible = ref(false)
  const dialogType = ref<'add' | 'edit'>('add')
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)

  const formData = reactive<Record<string, any>>({
    schoolId: undefined,
    name: '',
    location: '',
    sort: 0,
    enabled: 1
  })

  const rules: FormRules = {
    name: [{ required: true, message: '请输入校区名称', trigger: 'blur' }]
  }

  const openDialog = (type: 'add' | 'edit', row?: CampusRow) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      schoolId: row?.schoolId ?? schoolId.value,
      name: row?.name || '',
      location: row?.location || '',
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
          await fetchUpdateCampus(currentId.value, formData as Api.School.CampusSaveParams)
        } else {
          await fetchCreateCampus(formData as Api.School.CampusSaveParams)
        }
        ElMessage.success(dialogType.value === 'edit' ? '更新成功' : '新增成功')
        dialogVisible.value = false
        loadData()
      } finally {
        submitting.value = false
      }
    })
  }

  const removeCampus = async (row: CampusRow) => {
    await ElMessageBox.confirm(
      `确定删除「${row.name}」吗？删除后该校区关联的用户、历史帖子和跑腿记录不会删除，仅显示已删除校区兜底文案。`,
      '删除校区',
      { type: 'warning' }
    )
    await fetchDeleteCampus(row.id)
    ElMessage.success('已删除')
    loadData()
  }

  onMounted(() => {
    loadSchools()
  })
</script>
