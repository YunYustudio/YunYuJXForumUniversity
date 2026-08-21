<template>
  <div class="operation-push-page art-full-height">
    <ElCard class="art-table-card">
      <template #header>
        <ElTabs v-model="activeTab" @tab-change="handleTabChange">
          <ElTabPane label="群绑定" name="binding" />
          <ElTabPane label="推送流水" name="pushLog" />
        </ElTabs>
      </template>

      <!-- 群绑定 -->
      <template v-if="activeTab === 'binding'">
        <div class="tab-toolbar">
          <ElSpace wrap>
            <ElButton type="primary" @click="showBindingDialog('add')" v-ripple>新增群绑定</ElButton>
          </ElSpace>
        </div>
        <ArtTable
          :loading="bindingLoading"
          :data="bindingData"
          :columns="bindingColumns"
          :pagination="bindingPagination"
          @pagination:size-change="handleBindingSizeChange"
          @pagination:current-change="handleBindingCurrentChange"
        />
      </template>

      <!-- 推送流水 -->
      <template v-else-if="activeTab === 'pushLog'">
        <div class="tab-toolbar">
          <ElSpace wrap>
            <ElButton @click="loadPushLogs" v-ripple>刷新</ElButton>
          </ElSpace>
        </div>
        <ArtTable
          :loading="pushLogLoading"
          :data="pushLogData"
          :columns="pushLogColumns"
          :pagination="pushLogPagination"
          @pagination:size-change="handlePushLogSizeChange"
          @pagination:current-change="handlePushLogCurrentChange"
        />
      </template>
    </ElCard>

    <!-- 群绑定编辑弹窗 -->
    <ElDialog v-model="bindingDialogVisible" :title="bindingDialogType === 'add' ? '新增群绑定' : '编辑群绑定'" width="520px" align-center>
      <ElForm ref="bindingFormRef" :model="bindingForm" :rules="bindingRules" label-width="100px">
        <ElFormItem label="渠道" prop="channel">
          <ElSelect v-model="bindingForm.channel" style="width: 100%">
            <ElOption label="企业微信" value="wecom" />
            <ElOption label="微信群" value="wechat" />
            <ElOption label="其他" value="other" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="群ID" prop="chatId">
          <ElInput v-model="bindingForm.chatId" placeholder="请输入群ID" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="所属学校" prop="schoolId">
          <ElSelect v-model="bindingForm.schoolId" style="width: 100%">
            <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="所属校区" prop="campusId">
          <ElSelect v-model="bindingForm.campusId" style="width: 100%">
            <ElOption v-for="c in bindingCampusOptions" :key="c.id" :label="c.name" :value="c.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="推送起点" prop="pushFromAt">
          <ElDatePicker
            v-model="bindingForm.pushFromAt"
            type="datetime"
            placeholder="选择推送开始时间"
            value-format="x"
            style="width: 100%"
          />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="bindingForm.enabled" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="bindingDialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="bindingSubmitting" @click="submitBinding">提交</ElButton>
      </template>
    </ElDialog>

    <!-- 手动补推弹窗 -->
    <ElDialog v-model="retryVisible" title="手动补推" width="480px" align-center>
      <ElForm :model="retryForm" label-width="90px">
        <ElFormItem label="帖子ID" required>
          <ElInputNumber v-model="retryForm.postId" :min="1" :precision="0" style="width: 100%" />
        </ElFormItem>
        <ElFormItem label="群ID">
          <ElInput v-model="retryForm.chatId" placeholder="留空则推送到全部绑定群" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="强制补推">
          <ElSwitch v-model="retryForm.force" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="retryVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="retrySubmitting" @click="submitRetry">补推</ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { h, reactive } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, type FormInstance, type FormRules } from 'element-plus'
  import type { ColumnOption } from '@/types/component'
  import {
    fetchPushBindingPage,
    fetchCreatePushBinding,
    fetchUpdatePushBinding,
    fetchDeletePushBinding,
    fetchPushLogPage,
    fetchPushRetry
  } from '@/api/admin/push'
  import { fetchSchoolTree } from '@/api/admin/school'
  import {
    formatTime,
    PUSH_LOG_STATUS_MAP,
    PUSH_LOG_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'OperationPush' })

  const activeTab = ref('binding')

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

  const handleTabChange = () => {
    if (activeTab.value === 'pushLog') loadPushLogs()
  }

  /* ==================== 群绑定 ==================== */
  const bindingLoading = ref(false)
  const bindingData = ref<Api.Push.BindingItem[]>([])
  const bindingPagination = reactive({ current: 1, size: 20, total: 0 })

  const loadBindings = async () => {
    bindingLoading.value = true
    try {
      const res = await fetchPushBindingPage({
        page: bindingPagination.current,
        size: bindingPagination.size
      })
      bindingData.value = res.list
      bindingPagination.total = res.total
    } finally {
      bindingLoading.value = false
    }
  }

  const handleBindingSizeChange = (size: number) => {
    bindingPagination.size = size
    bindingPagination.current = 1
    loadBindings()
  }
  const handleBindingCurrentChange = (current: number) => {
    bindingPagination.current = current
    loadBindings()
  }

  const bindingColumns = computed<ColumnOption<Api.Push.BindingItem>[]>(() => [
    { type: 'index', width: 60, label: '序号' },
    {
      prop: 'chatId',
      label: '群ID',
      minWidth: 160,
      showOverflowTooltip: true,
      formatter: (row: Api.Push.BindingItem) =>
        h('div', [
          h('span', row.chatId || '--'),
          h('div', { class: 'push-sub' }, `${row.channel || '--'} · #${row.id}`)
        ])
    },
    {
      prop: 'schoolId',
      label: '所属学校',
      width: 130,
      formatter: (row: Api.Push.BindingItem) => {
        const s = schoolOptions.value.find((o) => o.id === row.schoolId)
        return s?.name || `#${row.schoolId}`
      }
    },
    {
      prop: 'pushFromAt',
      label: '推送起点',
      width: 160,
      formatter: (row: Api.Push.BindingItem) => formatTime(row.pushFromAt)
    },
    {
      prop: 'enabled',
      label: '启用',
      width: 90,
      formatter: (row: Api.Push.BindingItem) =>
        h(ElTag, { type: row.enabled ? 'success' : 'info' }, () => (row.enabled ? '启用' : '停用'))
    },
    {
      prop: 'operation',
      label: '操作',
      width: 140,
      fixed: 'right',
      formatter: (row: Api.Push.BindingItem) =>
        h('div', [
          h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showBindingDialog('edit', row) }, () => '编辑'),
          h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteBinding(row) }, () => '删除')
        ])
    }
  ])

  const bindingDialogVisible = ref(false)
  const bindingDialogType = ref<'add' | 'edit'>('add')
  const bindingSubmitting = ref(false)
  const bindingFormRef = ref<FormInstance>()
  const bindingCurrentId = ref<number | null>(null)
  const bindingForm = reactive<Api.Push.BindingSaveParams>({
    channel: 'wecom',
    chatId: '',
    schoolId: undefined,
    campusId: undefined,
    enabled: true,
    pushFromAt: undefined
  })

  const bindingCampusOptions = computed(() => {
    const school = schoolOptions.value.find((s) => s.id === bindingForm.schoolId)
    return school?.campuses || []
  })

  const bindingRules: FormRules = {
    chatId: [{ required: true, message: '请输入群ID', trigger: 'blur' }],
    schoolId: [{ required: true, message: '请选择所属学校', trigger: 'change' }]
  }

  const showBindingDialog = (type: 'add' | 'edit', row?: Api.Push.BindingItem) => {
    bindingDialogType.value = type
    bindingCurrentId.value = row?.id ?? null
    Object.assign(bindingForm, {
      channel: row?.channel || 'wecom',
      chatId: row?.chatId || '',
      schoolId: row?.schoolId ?? undefined,
      campusId: row?.campusId ?? undefined,
      enabled: row ? Boolean(row.enabled) : true,
      pushFromAt: row?.pushFromAt ?? undefined
    })
    bindingDialogVisible.value = true
    nextTick(() => bindingFormRef.value?.clearValidate())
  }

  const deleteBinding = async (row: Api.Push.BindingItem) => {
    await ElMessageBox.confirm(`确定删除群绑定「${row.chatId}」吗？`, '删除群绑定', { type: 'warning' })
    await fetchDeletePushBinding(row.id)
    ElMessage.success('已删除')
    loadBindings()
  }

  const submitBinding = async () => {
    if (!bindingFormRef.value) return
    await bindingFormRef.value.validate(async (valid) => {
      if (!valid) return
      bindingSubmitting.value = true
      try {
        if (bindingDialogType.value === 'add') {
          await fetchCreatePushBinding(bindingForm)
        } else if (bindingCurrentId.value) {
          await fetchUpdatePushBinding(bindingCurrentId.value, bindingForm)
        }
        ElMessage.success(bindingDialogType.value === 'add' ? '新增成功' : '更新成功')
        bindingDialogVisible.value = false
        loadBindings()
      } finally {
        bindingSubmitting.value = false
      }
    })
  }

  /* ==================== 推送流水 ==================== */
  const pushLogLoading = ref(false)
  const pushLogData = ref<Api.Push.PushLogItem[]>([])
  const pushLogPagination = reactive({ current: 1, size: 20, total: 0 })

  const loadPushLogs = async () => {
    pushLogLoading.value = true
    try {
      const res = await fetchPushLogPage({
        page: pushLogPagination.current,
        size: pushLogPagination.size
      })
      pushLogData.value = res.list
      pushLogPagination.total = res.total
    } finally {
      pushLogLoading.value = false
    }
  }

  const handlePushLogSizeChange = (size: number) => {
    pushLogPagination.size = size
    pushLogPagination.current = 1
    loadPushLogs()
  }
  const handlePushLogCurrentChange = (current: number) => {
    pushLogPagination.current = current
    loadPushLogs()
  }

  const pushLogColumns = computed<ColumnOption<Api.Push.PushLogItem>[]>(() => [
    { type: 'index', width: 60, label: '序号' },
    {
      prop: 'title',
      label: '推送内容',
      minWidth: 200,
      showOverflowTooltip: true,
      formatter: (row: Api.Push.PushLogItem) =>
        h('div', [
          h('span', row.title || '--'),
          h('div', { class: 'push-sub' }, `帖子 #${row.postId} · ${row.channel || '--'}`)
        ])
    },
    { prop: 'chatId', label: '群ID', minWidth: 140, showOverflowTooltip: true },
    {
      prop: 'status',
      label: '状态',
      width: 90,
      formatter: (row: Api.Push.PushLogItem) =>
        h(ElTag, { type: tagTypeOf(row.status, PUSH_LOG_STATUS_MAP) }, () => PUSH_LOG_STATUS_TEXT[row.status] || row.status)
    },
    {
      prop: 'errorMessage',
      label: '错误信息',
      minWidth: 160,
      showOverflowTooltip: true,
      formatter: (row: Api.Push.PushLogItem) => row.errorMessage || '--'
    },
    {
      prop: 'createdAt',
      label: '推送时间',
      width: 160,
      formatter: (row: Api.Push.PushLogItem) => formatTime(row.createdAt)
    },
    {
      prop: 'operation',
      label: '操作',
      width: 100,
      fixed: 'right',
      formatter: (row: Api.Push.PushLogItem) =>
        h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => openRetry(row.postId) }, () => '补推')
    }
  ])

  /* ==================== 手动补推 ==================== */
  const retryVisible = ref(false)
  const retrySubmitting = ref(false)
  const retryForm = reactive<Api.Push.RetryParams>({
    postId: 0,
    chatId: '',
    force: false
  })

  const openRetry = (postId: number) => {
    retryForm.postId = postId
    retryForm.chatId = ''
    retryForm.force = false
    retryVisible.value = true
  }

  const submitRetry = async () => {
    if (!retryForm.postId) {
      ElMessage.warning('请输入帖子ID')
      return
    }
    retrySubmitting.value = true
    try {
      await fetchPushRetry(retryForm)
      ElMessage.success('已发起补推')
      retryVisible.value = false
      loadPushLogs()
    } finally {
      retrySubmitting.value = false
    }
  }

  onMounted(() => {
    loadSchools()
    loadBindings()
  })
</script>

<style lang="scss" scoped>
  .tab-toolbar {
    margin-bottom: 12px;
  }
  .push-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
</style>
