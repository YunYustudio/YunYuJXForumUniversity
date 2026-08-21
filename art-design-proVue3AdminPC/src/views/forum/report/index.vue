<template>
  <div class="forum-report-page art-full-height">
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

    <!-- 举报详情弹窗 -->
    <ElDialog v-model="detailVisible" title="举报详情" width="560px" align-center>
      <template v-if="currentReport">
        <ElDescriptions :column="1" border>
          <ElDescriptionsItem label="举报类型">
            <ElTag>{{ targetTypeText(currentReport.targetType) }}</ElTag>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="目标ID">{{ currentReport.targetId }}</ElDescriptionsItem>
          <ElDescriptionsItem label="举报人">{{ currentReport.reporter?.nickname || `#${currentReport.reporterId}` }}</ElDescriptionsItem>
          <ElDescriptionsItem label="举报原因">{{ currentReport.reason }}</ElDescriptionsItem>
          <ElDescriptionsItem label="补充说明">{{ currentReport.description || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="目标摘要">{{ currentReport.targetSummary || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="举报时间">{{ formatTime(currentReport.createdAt) }}</ElDescriptionsItem>
          <ElDescriptionsItem v-if="currentReport.handleNote" label="处理备注">{{ currentReport.handleNote }}</ElDescriptionsItem>
        </ElDescriptions>
      </template>
      <template #footer>
        <ElButton @click="detailVisible = false">关闭</ElButton>
        <ElButton v-if="currentReport?.status === 'pending'" type="primary" @click="handleReport(currentReport, 'resolved')">
          标记已处理
        </ElButton>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { h } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, ElDropdown, ElDropdownMenu, ElDropdownItem } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import { fetchReportPage, fetchHandleReport } from '@/api/admin/report'
  import {
    formatTime,
    REPORT_STATUS_MAP,
    REPORT_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ForumReport' })

  type ReportItem = Api.Report.Item

  const searchForm = ref({
    status: undefined as string | undefined,
    targetType: undefined as string | undefined
  })

  const formItems = computed(() => [
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: [
          { label: '待处理', value: 'pending' },
          { label: '处理中', value: 'processing' },
          { label: '已处理', value: 'resolved' },
          { label: '已驳回', value: 'rejected' }
        ]
      }
    },
    {
      label: '举报类型',
      key: 'targetType',
      type: 'select',
      props: {
        placeholder: '请选择类型',
        clearable: true,
        options: [
          { label: '帖子', value: 'post' },
          { label: '评论', value: 'comment' },
          { label: '用户', value: 'user' }
        ]
      }
    }
  ])

  const detailVisible = ref(false)
  const currentReport = ref<ReportItem | null>(null)

  const targetTypeText = (type: string) => {
    const map: Record<string, string> = { post: '帖子', comment: '评论', user: '用户' }
    return map[type] || type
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
      apiFn: fetchReportPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        { prop: 'id', label: 'ID', width: 80 },
        {
          prop: 'targetType',
          label: '类型',
          width: 90,
          formatter: (row: ReportItem) => h(ElTag, { type: 'primary' }, () => targetTypeText(row.targetType))
        },
        { prop: 'targetId', label: '目标ID', width: 90 },
        {
          prop: 'reason',
          label: '举报原因',
          minWidth: 160,
          showOverflowTooltip: true
        },
        {
          prop: 'reporter',
          label: '举报人',
          width: 140,
          formatter: (row: ReportItem) => row.reporter?.nickname || `#${row.reporterId}`
        },
        {
          prop: 'status',
          label: '状态',
          width: 100,
          formatter: (row: ReportItem) =>
            h(ElTag, { type: tagTypeOf(row.status, REPORT_STATUS_MAP) }, () => REPORT_STATUS_TEXT[row.status] || row.status)
        },
        {
          prop: 'createdAt',
          label: '举报时间',
          width: 160,
          formatter: (row: ReportItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 160,
          fixed: 'right',
          formatter: (row: ReportItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDetail(row) }, () => '详情'),
              h(
                ElDropdown,
                {
                  trigger: 'click',
                  onCommand: (cmd: string) => handleCommand(cmd, row)
                },
                () => [
                  h(ElButton, { size: 'small', link: true, type: 'primary' }, () => '处理'),
                  h(
                    ElDropdownMenu,
                    () => [
                      h(ElDropdownItem, { command: 'resolved' }, () => '标记已处理'),
                      h(ElDropdownItem, { command: 'rejected' }, () => '驳回举报')
                    ]
                  )
                ]
              )
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDetail = (row: ReportItem) => {
    currentReport.value = row
    detailVisible.value = true
  }

  const handleReport = async (row: ReportItem, status: string) => {
    const { value } = await ElMessageBox.prompt(
      status === 'resolved' ? '请输入处理备注' : '请输入驳回原因',
      status === 'resolved' ? '处理举报' : '驳回举报',
      {
        inputPlaceholder: status === 'resolved' ? '处理备注（可选）' : '驳回原因',
        type: status === 'resolved' ? 'success' : 'warning'
      }
    )
    await fetchHandleReport(row.id, { status, handleNote: value })
    ElMessage.success('操作成功')
    detailVisible.value = false
    refreshData()
  }

  const handleCommand = async (cmd: string, row: ReportItem) => {
    await handleReport(row, cmd)
  }
</script>
