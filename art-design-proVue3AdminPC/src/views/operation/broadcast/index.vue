<template>
  <div class="operation-broadcast-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams" />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增公告</ElButton>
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

    <!-- 公告编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增公告' : '编辑公告'" width="600px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="90px">
        <ElFormItem label="公告标题" prop="title">
          <ElInput v-model="formData.title" placeholder="请输入公告标题" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="公告内容" prop="content">
          <ElInput v-model="formData.content" type="textarea" :rows="6" placeholder="请输入公告内容" maxlength="5000" />
        </ElFormItem>
        <ElFormItem label="所属学校" prop="schoolId">
          <ElSelect v-model="formData.schoolId" style="width: 100%" clearable>
            <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="所属校区" prop="campusId">
          <ElSelect v-model="formData.campusId" style="width: 100%" clearable>
            <ElOption v-for="c in campusOptions" :key="c.id" :label="c.name" :value="c.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem v-if="isGlobal" label-width="0">
          <ElAlert
            type="info"
            :closable="false"
            show-icon
            title="学校校区未选择，该公告属于全局公告，对所有用户可见"
          />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="formData.enabled" />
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
  import { ElTag, ElMessageBox, ElMessage, ElButton, ElSwitch, type FormInstance, type FormRules } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchBroadcastPage,
    fetchCreateBroadcast,
    fetchUpdateBroadcast,
    fetchDeleteBroadcast,
    fetchToggleBroadcast
  } from '@/api/admin/broadcast'
  import { fetchSchoolTree } from '@/api/admin/school'
  import { formatTime, BROADCAST_ENABLED_MAP, tagTypeOf } from '@/utils/admin/formatters'

  defineOptions({ name: 'OperationBroadcast' })

  type BroadcastItem = Api.Broadcast.Item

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

  // 学校与校区均未选择时，公告视为全局公告
  const isGlobal = computed(() => !formData.schoolId && !formData.campusId)

  const searchForm = ref({
    enabled: undefined as number | undefined
  })

  const formItems = computed(() => [
    {
      label: '启用状态',
      key: 'enabled',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: [
          { label: '启用', value: 1 },
          { label: '停用', value: 0 }
        ]
      }
    }
  ])

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)

  const formData = reactive<Api.Broadcast.SaveParams>({
    title: '',
    content: '',
    enabled: true,
    schoolId: undefined,
    campusId: undefined
  })

  const rules: FormRules = {
    title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }]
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
      apiFn: fetchBroadcastPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'title',
          label: '公告标题',
          minWidth: 200,
          showOverflowTooltip: true,
          formatter: (row: BroadcastItem) => h('span', row.title || '--')
        },
        { prop: 'content', label: '公告内容', minWidth: 260, showOverflowTooltip: true },
        {
          prop: 'enabled',
          label: '启用状态',
          width: 100,
          formatter: (row: BroadcastItem) =>
            h(ElTag, { type: tagTypeOf(row.enabled, BROADCAST_ENABLED_MAP) }, () =>
              Number(row.enabled) === 1 ? '启用' : '停用'
            )
        },
        {
          prop: 'createdAt',
          label: '创建时间',
          width: 160,
          formatter: (row: BroadcastItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 180,
          fixed: 'right',
          formatter: (row: BroadcastItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(
                ElButton,
                {
                  size: 'small',
                  link: true,
                  type: Number(row.enabled) === 1 ? 'warning' : 'success',
                  onClick: () => toggleBroadcast(row)
                },
                () => (Number(row.enabled) === 1 ? '停用' : '启用')
              ),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteBroadcast(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDialog = (type: 'add' | 'edit', row?: BroadcastItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      title: row?.title || '',
      content: row?.content || '',
      enabled: Number(row?.enabled) === 1,
      schoolId: row?.schoolId ?? undefined,
      campusId: row?.campusId ?? undefined
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const toggleBroadcast = async (row: BroadcastItem) => {
    const next = Number(row.enabled) === 1 ? 0 : 1
    await ElMessageBox.confirm(`确定${next === 1 ? '启用' : '停用'}公告「${row.title}」吗？`, '变更状态', { type: 'warning' })
    await fetchToggleBroadcast(row.id, next)
    ElMessage.success('已更新')
    refreshData()
  }

  const deleteBroadcast = async (row: BroadcastItem) => {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', { type: 'warning' })
    await fetchDeleteBroadcast(row.id)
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
          await fetchCreateBroadcast(formData)
        } else if (currentId.value) {
          await fetchUpdateBroadcast(currentId.value, formData)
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
  </style>
