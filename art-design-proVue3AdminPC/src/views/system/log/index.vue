<template>
  <div class="system-log-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams" />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton @click="refreshData" v-ripple>刷新</ElButton>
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

    <!-- 日志详情弹窗 -->
    <ElDialog v-model="detailVisible" title="日志详情" width="680px" align-center>
      <template v-if="currentLog">
        <ElDescriptions :column="2" border>
          <ElDescriptionsItem label="模块">{{ LOG_MODULE_TEXT[currentLog.module] || currentLog.module }}</ElDescriptionsItem>
          <ElDescriptionsItem label="操作">{{ currentLog.action }}</ElDescriptionsItem>
          <ElDescriptionsItem label="操作人">{{ currentLog.operatorName || `#${currentLog.operatorId}` }}</ElDescriptionsItem>
          <ElDescriptionsItem label="响应码">{{ currentLog.responseCode }}</ElDescriptionsItem>
          <ElDescriptionsItem label="请求方法">{{ currentLog.requestMethod }}</ElDescriptionsItem>
          <ElDescriptionsItem label="耗时">{{ currentLog.duration }}ms</ElDescriptionsItem>
          <ElDescriptionsItem label="客户端IP">{{ currentLog.clientIp || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="目标ID">{{ currentLog.targetId || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="请求路径" :span="2">{{ currentLog.requestPath }}</ElDescriptionsItem>
          <ElDescriptionsItem v-if="currentLog.description" label="描述" :span="2">{{ currentLog.description }}</ElDescriptionsItem>
          <ElDescriptionsItem v-if="currentLog.requestParams" label="请求参数" :span="2">
            <pre class="log-params">{{ currentLog.requestParams }}</pre>
          </ElDescriptionsItem>
        </ElDescriptions>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { h } from 'vue'
  import { ElTag, ElButton } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import { fetchLogPage } from '@/api/admin/log'
  import { formatTime, LOG_MODULE_TEXT } from '@/utils/admin/formatters'

  defineOptions({ name: 'SystemLog' })

  type LogItem = Api.Log.Item

  const searchForm = ref({
    module: undefined as string | undefined,
    operatorId: undefined as number | undefined
  })

  const formItems = computed(() => [
    {
      label: '模块',
      key: 'module',
      type: 'select',
      props: {
        placeholder: '请选择模块',
        clearable: true,
        options: Object.entries(LOG_MODULE_TEXT).map(([value, label]) => ({ label, value }))
      }
    },
    {
      label: '操作人ID',
      key: 'operatorId',
      type: 'input-number',
      props: { placeholder: '请输入操作人ID', min: 1, controls: false, style: 'width: 100%' }
    }
  ])

  const detailVisible = ref(false)
  const currentLog = ref<LogItem | null>(null)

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
      apiFn: fetchLogPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'module',
          label: '模块',
          width: 110,
          formatter: (row: LogItem) =>
            h(ElTag, { type: 'info' }, () => LOG_MODULE_TEXT[row.module] || row.module)
        },
        { prop: 'action', label: '操作', width: 120, showOverflowTooltip: true },
        { prop: 'description', label: '描述', minWidth: 200, showOverflowTooltip: true },
        {
          prop: 'operator',
          label: '操作人',
          width: 130,
          formatter: (row: LogItem) => row.operatorName || `#${row.operatorId}`
        },
        {
          prop: 'requestMethod',
          label: '方法',
          width: 80,
          align: 'center',
          formatter: (row: LogItem) =>
            h(ElTag, { type: methodType(row.requestMethod), size: 'small' }, () => row.requestMethod)
        },
        { prop: 'requestPath', label: '请求路径', minWidth: 200, showOverflowTooltip: true },
        {
          prop: 'responseCode',
          label: '响应码',
          width: 90,
          align: 'center',
          formatter: (row: LogItem) =>
            h(ElTag, { type: row.responseCode === 200 ? 'success' : 'danger', size: 'small' }, () => row.responseCode)
        },
        {
          prop: 'duration',
          label: '耗时',
          width: 90,
          align: 'right',
          formatter: (row: LogItem) => `${row.duration}ms`
        },
        {
          prop: 'createdAt',
          label: '操作时间',
          width: 160,
          formatter: (row: LogItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 90,
          fixed: 'right',
          formatter: (row: LogItem) =>
            h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDetail(row) }, () => '详情')
        }
      ]
    }
  })

  const methodType = (method: string) => {
    const map: Record<string, any> = {
      GET: 'success',
      POST: 'primary',
      PUT: 'warning',
      DELETE: 'danger'
    }
    return map[method] || 'info'
  }

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDetail = (row: LogItem) => {
    currentLog.value = row
    detailVisible.value = true
  }
</script>

<style lang="scss" scoped>
  .log-params {
    margin: 0;
    padding: 8px;
    background: var(--el-fill-color-light);
    border-radius: 4px;
    font-size: 12px;
    max-height: 200px;
    overflow: auto;
    white-space: pre-wrap;
    word-break: break-all;
  }
</style>
