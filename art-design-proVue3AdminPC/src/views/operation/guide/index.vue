<template>
  <div class="operation-guide-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams" />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增内容</ElButton>
          </ElSpace>
        </template>
      </ArtTableHeader>

      <ArtTable
        :loading="loading"
        :data="data"
        :columns="columns"
        :pagination="pagination"
        @pagination:size-change="handleSizeChange"
        @pagination:current-change="handleCurrentChange"
      />
    </ElCard>

    <!-- 内容编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增内容' : '编辑内容'" width="620px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <ElFormItem label="所属学校" prop="schoolId">
          <ElSelect v-model="formData.schoolId" style="width: 100%">
            <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="所属校区" prop="campusId">
          <ElSelect v-model="formData.campusId" style="width: 100%" clearable>
            <ElOption v-for="c in campusOptions" :key="c.id" :label="c.name" :value="c.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="模块" prop="moduleKey">
          <ElSelect v-model="formData.moduleKey" style="width: 100%">
            <ElOption v-for="m in moduleOptions" :key="m.value" :label="m.label" :value="m.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="标题" prop="title">
          <ElInput v-model="formData.title" placeholder="请输入标题" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="摘要" prop="summary">
          <ElInput v-model="formData.summary" type="textarea" :rows="2" placeholder="请输入摘要" maxlength="255" />
        </ElFormItem>
        <ElFormItem label="封面URL" prop="coverUrl">
          <ElInput v-model="formData.coverUrl" placeholder="请输入封面URL" />
        </ElFormItem>
        <ElFormItem label="图片来源" prop="source">
          <ElInput v-model="formData.source" placeholder="图片来源（可选）" maxlength="64" />
        </ElFormItem>
        <ElFormItem label="状态" prop="status">
          <ElSelect v-model="formData.status" style="width: 100%">
            <ElOption label="草稿" value="draft" />
            <ElOption label="已发布" value="published" />
            <ElOption label="已归档" value="archived" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="formData.sort" :min="0" :max="9999" />
        </ElFormItem>
        <ElFormItem label="正文内容" prop="content">
          <ElInput v-model="formData.content" type="textarea" :rows="6" placeholder="请输入正文内容" maxlength="10000" />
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
  import { h, reactive } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, ElImage, type FormInstance, type FormRules } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchGuidePage,
    fetchCreateGuide,
    fetchUpdateGuide,
    fetchDeleteGuide
  } from '@/api/admin/guide'
  import { fetchSchoolTree } from '@/api/admin/school'
  import { GUIDE_STATUS_TEXT, tagTypeOf } from '@/utils/admin/formatters'

  defineOptions({ name: 'OperationGuide' })

  type GuideItem = Api.Guide.Item

  const schoolOptions = ref<{ id: number; name: string; campuses: { id: number; name: string }[] }[]>([])
  const loadSchools = async () => {
    try {
      const list = await fetchSchoolTree()
      schoolOptions.value = list.map((s) => ({
        id: s.id,
        name: s.name,
        campuses: (s.campuses || []).map((c) => ({ id: c.id, name: c.name }))
      }))
    } catch {
      schoolOptions.value = []
    }
  }

  const campusOptions = computed(() => {
    const school = schoolOptions.value.find((s) => s.id === formData.schoolId)
    return school?.campuses || []
  })

  const moduleOptions = [
    { label: '新生入学', value: 'freshman' },
    { label: '校园生活', value: 'life' },
    { label: '学习指南', value: 'study' },
    { label: '交通出行', value: 'traffic' },
    { label: '社团活动', value: 'club' },
    { label: '常用电话', value: 'phone' },
    { label: '其他', value: 'other' }
  ]

  const searchForm = ref({
    moduleKey: undefined as string | undefined,
    schoolId: undefined as number | undefined,
    status: undefined as string | undefined
  })

  const formItems = computed(() => [
    {
      label: '模块',
      key: 'moduleKey',
      type: 'select',
      props: {
        placeholder: '请选择模块',
        clearable: true,
        options: moduleOptions
      }
    },
    {
      label: '所属学校',
      key: 'schoolId',
      type: 'select',
      props: {
        placeholder: '请选择学校',
        clearable: true,
        options: schoolOptions.value.map((s) => ({ label: s.name, value: s.id }))
      }
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: Object.entries(GUIDE_STATUS_TEXT).map(([value, label]) => ({ label, value }))
      }
    }
  ])

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)

  const formData = reactive<Api.Guide.SaveParams>({
    schoolId: undefined,
    campusId: undefined,
    moduleKey: 'freshman',
    title: '',
    summary: '',
    content: '',
    coverUrl: '',
    source: '',
    status: 'draft',
    sort: 0
  })

  const rules: FormRules = {
    schoolId: [{ required: true, message: '请选择所属学校', trigger: 'change' }],
    moduleKey: [{ required: true, message: '请选择模块', trigger: 'change' }],
    title: [{ required: true, message: '请输入标题', trigger: 'blur' }]
  }

  const {
    columns,
    columnChecks,
    data,
    loading,
    pagination,
    getData,
    replaceSearchParams,
    resetSearchParams,
    handleSizeChange,
    handleCurrentChange,
    refreshData
  } = useTable({
    core: {
      apiFn: fetchGuidePage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'title',
          label: '标题',
          minWidth: 200,
          formatter: (row: GuideItem) =>
            h('div', { class: 'flex-c' }, [
              row.coverUrl
                ? h(ElImage, { class: 'size-10 rounded-md', src: row.coverUrl, previewTeleported: true, fit: 'cover' })
                : null,
              h('div', { class: 'ml-2' }, [
                h('p', { class: 'guide-title' }, row.title || '--'),
                h('p', { class: 'guide-sub' }, row.summary || `#${row.id}`)
              ])
            ])
        },
        {
          prop: 'moduleKey',
          label: '模块',
          width: 110,
          formatter: (row: GuideItem) => {
            const m = moduleOptions.find((o) => o.value === row.moduleKey)
            return m?.label || row.moduleKey
          }
        },
        {
          prop: 'schoolId',
          label: '所属学校',
          width: 130,
          formatter: (row: GuideItem) => {
            const s = schoolOptions.value.find((o) => o.id === row.schoolId)
            return s?.name || `#${row.schoolId}`
          }
        },
        {
          prop: 'status',
          label: '状态',
          width: 90,
          formatter: (row: GuideItem) => {
            const map: Record<string, any> = {
              draft: 'info',
              published: 'success',
              archived: 'info'
            }
            return h(ElTag, { type: tagTypeOf(row.status, map) }, () => GUIDE_STATUS_TEXT[row.status] || row.status)
          }
        },
        { prop: 'sort', label: '排序', width: 80, align: 'center' },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: GuideItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteGuide(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDialog = (type: 'add' | 'edit', row?: GuideItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      schoolId: row?.schoolId ?? undefined,
      campusId: row?.campusId ?? undefined,
      moduleKey: row?.moduleKey || 'freshman',
      title: row?.title || '',
      summary: row?.summary || '',
      content: row?.content || '',
      coverUrl: row?.coverUrl || '',
      source: row?.source || '',
      status: row?.status || 'draft',
      sort: row?.sort ?? 0
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const deleteGuide = async (row: GuideItem) => {
    await ElMessageBox.confirm(`确定删除内容「${row.title}」吗？`, '删除内容', { type: 'warning' })
    await fetchDeleteGuide(row.id)
    ElMessage.success('已删除')
    refreshData()
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (dialogType.value === 'add') {
          await fetchCreateGuide(formData)
        } else if (currentId.value) {
          await fetchUpdateGuide(currentId.value, formData)
        }
        ElMessage.success(dialogType.value === 'add' ? '新增成功' : '更新成功')
        dialogVisible.value = false
        refreshData()
      } finally {
        submitting.value = false
      }
    })
  }

  onMounted(() => {
    loadSchools()
  })
</script>

<style lang="scss" scoped>
  .guide-title {
    font-weight: 500;
  }
  .guide-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
</style>
