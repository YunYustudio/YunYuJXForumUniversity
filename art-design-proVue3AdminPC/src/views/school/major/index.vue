<template>
  <div class="school-major-page art-full-height">
    <ElCard class="art-table-card">
      <ArtTableHeader :loading="loading" @refresh="loadData">
        <template #left>
          <ElSpace wrap>
            <ElSelect
              v-model="schoolId"
              filterable
              clearable
              placeholder="选择学校"
              style="width: 220px"
              @change="onSchoolChange"
            >
              <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
            </ElSelect>
            <ElSelect
              v-model="collegeId"
              filterable
              clearable
              placeholder="选择院系"
              style="width: 220px"
              :disabled="!schoolId"
              @change="loadData"
            >
              <ElOption v-for="c in collegeOptions" :key="c.id" :label="c.name" :value="c.id" />
            </ElSelect>
            <ElButton type="primary" :disabled="!schoolId" @click="openCollegeDialog('add')" v-ripple>新增院系</ElButton>
            <ElButton type="primary" :disabled="!collegeId" plain @click="openMajorDialog('add')" v-ripple>新增专业</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ElTable v-loading="loading" :data="majors" stripe>
        <ElTableColumn prop="id" label="ID" width="80" />
        <ElTableColumn prop="name" label="专业名称" min-width="220" />
        <ElTableColumn prop="sort" label="排序" width="90" />
        <ElTableColumn label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <ElButton size="small" link type="primary" @click="openMajorDialog('edit', row)">编辑</ElButton>
            <ElButton size="small" link type="danger" @click="removeMajor(row)">删除</ElButton>
          </template>
        </ElTableColumn>
      </ElTable>

      <ElEmpty v-if="!schoolId" description="请先选择学校" :image-size="80" />
    </ElCard>

    <!-- 院系编辑弹窗 -->
    <ElDialog v-model="collegeDialogVisible" :title="collegeDialogType === 'add' ? '新增院系' : '编辑院系'" width="520px" align-center>
      <ElForm ref="collegeFormRef" :model="collegeForm" :rules="nameRules" label-width="90px">
        <ElFormItem label="所属学校" prop="schoolId">
          <ElSelect v-model="collegeForm.schoolId" style="width: 100%" disabled>
            <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="院系名称" prop="name">
          <ElInput v-model="collegeForm.name" placeholder="请输入院系名称" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="collegeForm.sort" :min="0" :max="9999" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="collegeDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="submitting" @click="handleCollegeSubmit">提交</ElButton>
      </template>
    </ElDialog>

    <!-- 专业编辑弹窗 -->
    <ElDialog v-model="majorDialogVisible" :title="majorDialogType === 'add' ? '新增专业' : '编辑专业'" width="520px" align-center>
      <ElForm ref="majorFormRef" :model="majorForm" :rules="nameRules" label-width="90px">
        <ElFormItem label="所属院系" prop="collegeId">
          <ElSelect v-model="majorForm.collegeId" style="width: 100%" disabled>
            <ElOption v-for="c in collegeOptions" :key="c.id" :label="c.name" :value="c.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="专业名称" prop="name">
          <ElInput v-model="majorForm.name" placeholder="请输入专业名称" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="majorForm.sort" :min="0" :max="9999" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="majorDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="submitting" @click="handleMajorSubmit">提交</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { reactive } from 'vue'
  import { ElMessageBox, ElMessage, ElButton, type FormInstance, type FormRules } from 'element-plus'
  import {
    fetchSchoolTree,
    fetchCreateCollege,
    fetchUpdateCollege,
    fetchDeleteCollege,
    fetchCreateMajor,
    fetchUpdateMajor,
    fetchDeleteMajor
  } from '@/api/admin/school'

  defineOptions({ name: 'SchoolMajor' })

  type MajorRow = Api.School.MajorItem
  type CollegeRow = Api.School.CollegeItem

  const loading = ref(false)
  const schoolOptions = ref<{ id: number; name: string }[]>([])
  const collegeOptions = ref<CollegeRow[]>([])
  const schoolId = ref<number>()
  const collegeId = ref<number>()
  const majors = ref<MajorRow[]>([])

  const loadSchools = async () => {
    const list = await fetchSchoolTree()
    schoolOptions.value = (list || []).map((s) => ({ id: s.id, name: s.name }))
  }

  const onSchoolChange = () => {
    collegeId.value = undefined
    majors.value = []
    if (!schoolId.value) {
      collegeOptions.value = []
      return
    }
    loadColleges()
  }

  const loadColleges = async () => {
    loading.value = true
    try {
      const list = await fetchSchoolTree()
      const school = (list || []).find((s) => s.id === schoolId.value)
      collegeOptions.value = school?.colleges || []
    } finally {
      loading.value = false
    }
  }

  const loadData = async () => {
    if (!schoolId.value || !collegeId.value) {
      majors.value = []
      return
    }
    loading.value = true
    try {
      const list = await fetchSchoolTree()
      const school = (list || []).find((s) => s.id === schoolId.value)
      const college = school?.colleges?.find((c) => c.id === collegeId.value)
      majors.value = college?.majors || []
    } finally {
      loading.value = false
    }
  }

  /* ---------- 院系 ---------- */

  const collegeDialogVisible = ref(false)
  const collegeDialogType = ref<'add' | 'edit'>('add')
  const collegeFormRef = ref<FormInstance>()
  const currentCollegeId = ref<number | null>(null)

  const collegeForm = reactive<Record<string, any>>({
    schoolId: undefined,
    name: '',
    sort: 0
  })

  const nameRules: FormRules = {
    name: [{ required: true, message: '请输入名称', trigger: 'blur' }]
  }

  const openCollegeDialog = (type: 'add' | 'edit', row?: CollegeRow) => {
    collegeDialogType.value = type
    currentCollegeId.value = row?.id ?? null
    Object.assign(collegeForm, {
      schoolId: row?.schoolId ?? schoolId.value,
      name: row?.name || '',
      sort: row?.sort ?? 0
    })
    collegeDialogVisible.value = true
    nextTick(() => collegeFormRef.value?.clearValidate())
  }

  const handleCollegeSubmit = async () => {
    if (!collegeFormRef.value) return
    await collegeFormRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (collegeDialogType.value === 'edit' && currentCollegeId.value) {
          await fetchUpdateCollege(currentCollegeId.value, collegeForm as Api.School.CollegeSaveParams)
        } else {
          await fetchCreateCollege(collegeForm as Api.School.CollegeSaveParams)
        }
        ElMessage.success(collegeDialogType.value === 'edit' ? '更新成功' : '新增成功')
        collegeDialogVisible.value = false
        loadColleges()
      } finally {
        submitting.value = false
      }
    })
  }

  const removeCollege = async (row: CollegeRow) => {
    await ElMessageBox.confirm(
      `确定删除「${row.name}」吗？该院系下的专业会一并受影响，后端会拒绝删除含专业的院系，请先删除专业。`,
      '删除院系',
      { type: 'warning' }
    )
    await fetchDeleteCollege(row.id)
    ElMessage.success('已删除')
    loadColleges()
  }

  /* ---------- 专业 ---------- */

  const majorDialogVisible = ref(false)
  const majorDialogType = ref<'add' | 'edit'>('add')
  const majorFormRef = ref<FormInstance>()
  const currentMajorId = ref<number | null>(null)
  const submitting = ref(false)

  const majorForm = reactive<Record<string, any>>({
    collegeId: undefined,
    name: '',
    sort: 0
  })

  const openMajorDialog = (type: 'add' | 'edit', row?: MajorRow) => {
    majorDialogType.value = type
    currentMajorId.value = row?.id ?? null
    Object.assign(majorForm, {
      collegeId: row?.collegeId ?? collegeId.value,
      name: row?.name || '',
      sort: row?.sort ?? 0
    })
    majorDialogVisible.value = true
    nextTick(() => majorFormRef.value?.clearValidate())
  }

  const handleMajorSubmit = async () => {
    if (!majorFormRef.value) return
    await majorFormRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (majorDialogType.value === 'edit' && currentMajorId.value) {
          await fetchUpdateMajor(currentMajorId.value, majorForm as Api.School.MajorSaveParams)
        } else {
          await fetchCreateMajor(majorForm as Api.School.MajorSaveParams)
        }
        ElMessage.success(majorDialogType.value === 'edit' ? '更新成功' : '新增成功')
        majorDialogVisible.value = false
        loadData()
      } finally {
        submitting.value = false
      }
    })
  }

  const removeMajor = async (row: MajorRow) => {
    await ElMessageBox.confirm(`确定删除「${row.name}」吗？`, '删除专业', { type: 'warning' })
    await fetchDeleteMajor(row.id)
    ElMessage.success('已删除')
    loadData()
  }

  onMounted(() => {
    loadSchools()
  })
</script>
