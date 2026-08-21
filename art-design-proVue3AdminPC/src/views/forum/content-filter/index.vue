<template>
  <div class="forum-filter-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams" />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增规则</ElButton>
            <ElButton @click="refreshCache" v-ripple>刷新缓存</ElButton>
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

    <!-- 规则编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增规则' : '编辑规则'" width="560px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="90px">
        <ElFormItem label="规则名称" prop="name">
          <ElInput v-model="formData.name" placeholder="请输入规则名称" maxlength="100" />
        </ElFormItem>
        <ElFormItem label="规则类型" prop="ruleType">
          <ElSelect v-model="formData.ruleType" style="width: 100%">
            <ElOption label="关键词" value="keyword" />
            <ElOption label="前缀" value="prefix" />
            <ElOption label="正则" value="regex" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="匹配模式" prop="pattern">
          <ElInput v-model="formData.pattern" type="textarea" :rows="2" placeholder="请输入匹配模式" maxlength="500" />
        </ElFormItem>
        <ElFormItem label="处理动作" prop="action">
          <ElSelect v-model="formData.action" style="width: 100%">
            <ElOption label="拦截" value="block" />
            <ElOption label="替换" value="replace" />
            <ElOption label="转人工" value="review" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem v-if="formData.action === 'replace'" label="替换文本" prop="maskText">
          <ElInput v-model="formData.maskText" placeholder="请输入替换文本" maxlength="100" />
        </ElFormItem>
        <ElFormItem label="应用范围" prop="scope">
          <ElSelect v-model="formData.scope" style="width: 100%">
            <ElOption label="全部" value="all" />
            <ElOption label="帖子" value="post" />
            <ElOption label="评论" value="comment" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="优先级" prop="sortOrder">
          <ElInputNumber v-model="formData.sortOrder" :min="0" :max="9999" />
          <span class="form-tip">越小越先匹配</span>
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
  import { h, reactive } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, type FormInstance, type FormRules } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchContentFilterPage,
    fetchCreateContentFilter,
    fetchUpdateContentFilter,
    fetchDeleteContentFilter,
    fetchRefreshContentFilter
  } from '@/api/admin/content-filter'
  import {
    formatTime,
    FILTER_RULE_TYPE_TEXT,
    FILTER_ACTION_TEXT,
    FILTER_SCOPE_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ForumContentFilter' })

  type FilterItem = Api.ContentFilter.Item

  const searchForm = ref({
    keyword: undefined as string | undefined,
    scope: undefined as string | undefined,
    enabled: undefined as number | undefined
  })

  const formItems = computed(() => [
    {
      label: '关键字',
      key: 'keyword',
      type: 'input',
      props: { placeholder: '规则名/匹配模式', clearable: true }
    },
    {
      label: '应用范围',
      key: 'scope',
      type: 'select',
      props: {
        placeholder: '请选择范围',
        clearable: true,
        options: [
          { label: '全部', value: 'all' },
          { label: '帖子', value: 'post' },
          { label: '评论', value: 'comment' }
        ]
      }
    },
    {
      label: '状态',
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

  const formData = reactive<Api.ContentFilter.SaveParams>({
    name: '',
    ruleType: 'keyword',
    pattern: '',
    action: 'block',
    maskText: '',
    scope: 'all',
    enabled: 1,
    sortOrder: 100
  })

  const rules: FormRules = {
    name: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
    pattern: [{ required: true, message: '请输入匹配模式', trigger: 'blur' }]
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
      apiFn: fetchContentFilterPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        { prop: 'name', label: '规则名称', minWidth: 140, showOverflowTooltip: true },
        {
          prop: 'ruleType',
          label: '类型',
          width: 90,
          formatter: (row: FilterItem) => h(ElTag, { type: 'primary' }, () => FILTER_RULE_TYPE_TEXT[row.ruleType] || row.ruleType)
        },
        { prop: 'pattern', label: '匹配模式', minWidth: 180, showOverflowTooltip: true },
        {
          prop: 'action',
          label: '动作',
          width: 90,
          formatter: (row: FilterItem) =>
            h(
              ElTag,
              { type: row.action === 'block' ? 'danger' : row.action === 'replace' ? 'warning' : 'info' },
              () => FILTER_ACTION_TEXT[row.action] || row.action
            )
        },
        {
          prop: 'scope',
          label: '范围',
          width: 90,
          formatter: (row: FilterItem) => FILTER_SCOPE_TEXT[row.scope] || row.scope
        },
        { prop: 'hitCount', label: '命中', width: 80, align: 'center' },
        { prop: 'sortOrder', label: '优先级', width: 80, align: 'center' },
        {
          prop: 'enabled',
          label: '状态',
          width: 90,
          formatter: (row: FilterItem) =>
            h(ElTag, { type: tagTypeOf(row.enabled, { '1': 'success', '0': 'info' }) }, () =>
              row.enabled === 1 ? '启用' : '停用'
            )
        },
        {
          prop: 'updatedAt',
          label: '更新时间',
          width: 160,
          formatter: (row: FilterItem) => formatTime(row.updatedAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: FilterItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteRule(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDialog = (type: 'add' | 'edit', row?: FilterItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      name: row?.name || '',
      ruleType: row?.ruleType || 'keyword',
      pattern: row?.pattern || '',
      action: row?.action || 'block',
      maskText: row?.maskText || '',
      scope: row?.scope || 'all',
      enabled: row?.enabled ?? 1,
      sortOrder: row?.sortOrder ?? 100
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const deleteRule = async (row: FilterItem) => {
    await ElMessageBox.confirm(`确定删除规则「${row.name}」吗？`, '删除规则', { type: 'warning' })
    await fetchDeleteContentFilter(row.id)
    ElMessage.success('已删除')
    refreshData()
  }

  const refreshCache = async () => {
    await ElMessageBox.confirm('确定刷新内容过滤规则缓存吗？', '刷新缓存', { type: 'info' })
    await fetchRefreshContentFilter()
    ElMessage.success('缓存已刷新')
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (dialogType.value === 'add') {
          await fetchCreateContentFilter(formData)
        } else if (currentId.value) {
          await fetchUpdateContentFilter(currentId.value, formData)
        }
        ElMessage.success(dialogType.value === 'add' ? '新增成功' : '更新成功')
        dialogVisible.value = false
        refreshData()
      } finally {
        submitting.value = false
      }
    })
  }
</script>

<style lang="scss" scoped>
  .form-tip {
    margin-left: 8px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
</style>
