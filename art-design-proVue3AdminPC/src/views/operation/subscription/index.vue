<template>
  <div class="operation-subscription-page art-full-height">
    <ElCard class="art-table-card">
      <template #header>
        <ElTabs v-model="activeTab" @tab-change="handleTabChange">
          <ElTabPane label="订阅流水" name="subscribeLog" />
          <ElTabPane label="订阅模板" name="template" />
        </ElTabs>
      </template>

      <!-- 订阅流水 -->
      <template v-if="activeTab === 'subscribeLog'">
        <div class="tab-toolbar">
          <ElSpace wrap>
            <ElButton @click="loadSubscribeLogs" v-ripple>刷新</ElButton>
          </ElSpace>
        </div>
        <ArtTable
          :loading="subscribeLoading"
          :data="subscribeData"
          :columns="subscribeColumns"
          :pagination="subscribePagination"
          @pagination:size-change="handleSubscribeSizeChange"
          @pagination:current-change="handleSubscribeCurrentChange"
        />
      </template>

      <!-- 订阅模板 -->
      <template v-else>
        <div class="tab-toolbar">
          <ElSpace wrap>
            <ElButton type="primary" @click="showTemplateDialog('add')" v-ripple>新增模板</ElButton>
          </ElSpace>
        </div>
        <ArtTable
          :loading="templateLoading"
          :data="templateData"
          :columns="templateColumns"
          :pagination="templatePagination"
          @pagination:size-change="handleTemplateSizeChange"
          @pagination:current-change="handleTemplateCurrentChange"
        />
      </template>
    </ElCard>

    <!-- 订阅模板编辑弹窗 -->
    <ElDialog v-model="templateDialogVisible" :title="templateDialogType === 'add' ? '新增模板' : '编辑模板'" width="520px" align-center>
      <ElForm ref="templateFormRef" :model="templateForm" :rules="templateRules" label-width="100px">
        <ElFormItem label="订阅类型" prop="subType">
          <ElSelect v-model="templateForm.subType" style="width: 100%">
            <ElOption label="帖子推送" value="post_push" />
            <ElOption label="跑腿通知" value="errand_notify" />
            <ElOption label="系统通知" value="system_notify" />
            <ElOption label="活动通知" value="activity_notify" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="模板ID" prop="templateId">
          <ElInput v-model="templateForm.templateId" placeholder="请输入模板ID" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="模板标题" prop="title">
          <ElInput v-model="templateForm.title" placeholder="请输入模板标题" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="模板说明" prop="description">
          <ElInput v-model="templateForm.description" type="textarea" :rows="2" placeholder="请输入模板说明" maxlength="255" />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="templateForm.enabled" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="templateDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="templateSubmitting" @click="submitTemplate">提交</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { h, reactive } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, type FormInstance, type FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchSubscribeLogPage,
    fetchPushTemplatePage,
    fetchCreatePushTemplate,
    fetchUpdatePushTemplate,
    fetchDeletePushTemplate
  } from '@/api/admin/push'
  import { SUBSCRIBE_STATUS_MAP, SUBSCRIBE_STATUS_TEXT, tagTypeOf, formatTime } from '@/utils/admin/formatters'

  defineOptions({ name: 'OperationSubscription' })

  const activeTab = ref('subscribeLog')

  const handleTabChange = () => {
    if (activeTab.value === 'subscribeLog') loadSubscribeLogs()
    else if (activeTab.value === 'template') loadTemplates()
  }

  /* ==================== 订阅流水 ==================== */
  const subscribeLoading = ref(false)
  const subscribeData = ref<Api.Push.SubscribeLogItem[]>([])
  const subscribePagination = reactive({ current: 1, size: 20, total: 0 })

  const loadSubscribeLogs = async () => {
    subscribeLoading.value = true
    try {
      const res = await fetchSubscribeLogPage({
        page: subscribePagination.current,
        size: subscribePagination.size
      })
      subscribeData.value = res.list
      subscribePagination.total = res.total
    } finally {
      subscribeLoading.value = false
    }
  }

  const handleSubscribeSizeChange = (size: number) => {
    subscribePagination.size = size
    subscribePagination.current = 1
    loadSubscribeLogs()
  }
  const handleSubscribeCurrentChange = (current: number) => {
    subscribePagination.current = current
    loadSubscribeLogs()
  }

  const subscribeColumns = computed<ColumnOption<Api.Push.SubscribeLogItem>[]>(() => [
    { type: 'index', width: 60, label: '序号' },
    { prop: 'userId', label: '用户ID', width: 100 },
    {
      prop: 'subType',
      label: '订阅类型',
      width: 120,
      formatter: (row: Api.Push.SubscribeLogItem) => row.subType || '--'
    },
    { prop: 'templateId', label: '模板ID', minWidth: 140, showOverflowTooltip: true },
    {
      prop: 'sendStatus',
      label: '发送状态',
      width: 100,
      formatter: (row: Api.Push.SubscribeLogItem) =>
        h(ElTag, { type: tagTypeOf(row.sendStatus, SUBSCRIBE_STATUS_MAP) }, () =>
          SUBSCRIBE_STATUS_TEXT[row.sendStatus] || row.sendStatus
        )
    },
    {
      prop: 'errmsg',
      label: '错误信息',
      minWidth: 180,
      showOverflowTooltip: true,
      formatter: (row: Api.Push.SubscribeLogItem) => row.errmsg || '--'
    },
    {
      prop: 'sentAt',
      label: '发送时间',
      width: 160,
      formatter: (row: Api.Push.SubscribeLogItem) => formatTime(row.sentAt)
    }
  ])

  /* ==================== 订阅模板 ==================== */
  const templateLoading = ref(false)
  const templateData = ref<Api.Push.TemplateItem[]>([])
  const templatePagination = reactive({ current: 1, size: 20, total: 0 })

  const loadTemplates = async () => {
    templateLoading.value = true
    try {
      const res = await fetchPushTemplatePage({
        page: templatePagination.current,
        size: templatePagination.size
      })
      templateData.value = res.list
      templatePagination.total = res.total
    } finally {
      templateLoading.value = false
    }
  }

  const handleTemplateSizeChange = (size: number) => {
    templatePagination.size = size
    templatePagination.current = 1
    loadTemplates()
  }
  const handleTemplateCurrentChange = (current: number) => {
    templatePagination.current = current
    loadTemplates()
  }

  const templateColumns = computed<ColumnOption<Api.Push.TemplateItem>[]>(() => [
    { type: 'index', width: 60, label: '序号' },
    {
      prop: 'subType',
      label: '订阅类型',
      width: 130,
      formatter: (row: Api.Push.TemplateItem) => row.subType || '--'
    },
    { prop: 'templateId', label: '模板ID', minWidth: 160, showOverflowTooltip: true },
    {
      prop: 'title',
      label: '模板标题',
      minWidth: 160,
      showOverflowTooltip: true,
      formatter: (row: Api.Push.TemplateItem) => h('span', row.title || '--')
    },
    { prop: 'description', label: '说明', minWidth: 180, showOverflowTooltip: true },
    {
      prop: 'enabled',
      label: '启用',
      width: 90,
      formatter: (row: Api.Push.TemplateItem) =>
        h(ElTag, { type: row.enabled ? 'success' : 'info' }, () => (row.enabled ? '启用' : '停用'))
    },
    {
      prop: 'operation',
      label: '操作',
      width: 140,
      fixed: 'right',
      formatter: (row: Api.Push.TemplateItem) =>
        h('div', [
          h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showTemplateDialog('edit', row) }, () => '编辑'),
          h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteTemplate(row) }, () => '删除')
        ])
    }
  ])

  const templateDialogVisible = ref(false)
  const templateDialogType = ref<'add' | 'edit'>('add')
  const templateSubmitting = ref(false)
  const templateFormRef = ref<FormInstance>()
  const templateCurrentId = ref<number | null>(null)
  const templateForm = reactive<Api.Push.TemplateSaveParams>({
    subType: 'post_push',
    templateId: '',
    title: '',
    description: '',
    enabled: true
  })

  const templateRules: FormRules = {
    subType: [{ required: true, message: '请选择订阅类型', trigger: 'change' }],
    templateId: [{ required: true, message: '请输入模板ID', trigger: 'blur' }]
  }

  const showTemplateDialog = (type: 'add' | 'edit', row?: Api.Push.TemplateItem) => {
    templateDialogType.value = type
    templateCurrentId.value = row?.id ?? null
    Object.assign(templateForm, {
      subType: row?.subType || 'post_push',
      templateId: row?.templateId || '',
      title: row?.title || '',
      description: row?.description || '',
      enabled: row ? Boolean(row.enabled) : true
    })
    templateDialogVisible.value = true
    nextTick(() => templateFormRef.value?.clearValidate())
  }

  const deleteTemplate = async (row: Api.Push.TemplateItem) => {
    await ElMessageBox.confirm(`确定删除模板「${row.title || row.templateId}」吗？`, '删除模板', { type: 'warning' })
    await fetchDeletePushTemplate(row.id)
    ElMessage.success('已删除')
    loadTemplates()
  }

  const submitTemplate = async () => {
    if (!templateFormRef.value) return
    await templateFormRef.value.validate(async (valid) => {
      if (!valid) return
      templateSubmitting.value = true
      try {
        if (templateDialogType.value === 'add') {
          await fetchCreatePushTemplate(templateForm)
        } else if (templateCurrentId.value) {
          await fetchUpdatePushTemplate(templateCurrentId.value, templateForm)
        }
        ElMessage.success(templateDialogType.value === 'add' ? '新增成功' : '更新成功')
        templateDialogVisible.value = false
        loadTemplates()
      } finally {
        templateSubmitting.value = false
      }
    })
  }

  onMounted(() => {
    loadSubscribeLogs()
    loadTemplates()
  })
</script>

<style lang="scss" scoped>
  .tab-toolbar {
    margin-bottom: 12px;
  }
</style>