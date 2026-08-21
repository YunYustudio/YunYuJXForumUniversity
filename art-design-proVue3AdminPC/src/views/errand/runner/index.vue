<template>
  <div class="errand-runner-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams">
      <template #keyword>
        <ElSelect
          v-model="searchForm.userId"
          filterable
          remote
          clearable
          placeholder="输入昵称/学号搜索跑腿员"
          :remote-method="(kw: string) => remoteSearch(kw)"
          :loading="searching"
          :label="selectedRunnerLabel"
          @focus="remoteSearch('')"
        >
          <ElOption
            v-for="r in runnerOptions"
            :key="r.userId"
            :value="r.userId"
            :label="r.nickname || `#${r.userId}`"
          >
            <RunnerOptionItem :runner="r" />
          </ElOption>
        </ElSelect>
      </template>
    </ArtSearchBar>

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
  </div>
</template>

<script setup lang="ts">
  import { h, defineComponent, type PropType } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, ElSelect, ElOption } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import { fetchRunnerPage, fetchAuditRunner } from '@/api/admin/errand'
  import {
    formatTime,
    RUNNER_STATUS_MAP,
    RUNNER_STATUS_TEXT,
    REALNAME_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ErrandRunner' })

  type RunnerItem = Api.Runner.Item

  const searchForm = ref({
    userId: undefined as number | undefined,
    certifyStatus: undefined as string | undefined
  })

  // ---------- 远程搜索下拉：输入昵称/学号模糊搜索，选中后按用户 ID 精确筛选 ----------
  const searching = ref(false)
  const runnerOptions = ref<RunnerItem[]>([])
  const runnerCache = new Map<number, RunnerItem>()

  const selectedRunnerLabel = computed(() => {
    if (searchForm.value.userId == null) return undefined
    const r = runnerCache.get(searchForm.value.userId)
    return r ? r.nickname || `#${r.userId}` : undefined
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchRunnerOptions(keyword.trim())
    }, 300)
  }

  const fetchRunnerOptions = async (keyword: string) => {
    searching.value = true
    try {
      const res = await fetchRunnerPage({ page: 1, size: 20, keyword: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((r) => runnerCache.set(r.userId, r))
      runnerOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：昵称 + 学号 + 认证状态
  const RunnerOptionItem = defineComponent({
    name: 'RunnerOptionItem',
    props: { runner: { type: Object as PropType<RunnerItem>, required: true } },
    setup(props) {
      return () =>
        h('div', { style: 'padding: 4px 0' }, [
          h('p', { class: 'option-main' }, `${props.runner.nickname || `#${props.runner.userId}`} · ${props.runner.studentId || '无学号'}`),
          h(
            'p',
            { class: 'option-sub' },
            `ID：${props.runner.userId} · ${RUNNER_STATUS_TEXT[props.runner.certifyStatus] || props.runner.certifyStatus}`
          )
        ])
    }
  })

  const formItems = computed(() => [
    { label: '跑腿员', key: 'keyword' },
    {
      label: '认证状态',
      key: 'certifyStatus',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: Object.entries(RUNNER_STATUS_TEXT).map(([value, label]) => ({ label, value }))
      }
    }
  ])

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
      apiFn: fetchRunnerPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'nickname',
          label: '跑腿员',
          minWidth: 160,
          formatter: (row: RunnerItem) =>
            h('div', [
              h('span', row.nickname || `#${row.userId}`),
              h('div', { class: 'runner-sub' }, `用户ID：${row.userId}`)
            ])
        },
        { prop: 'studentId', label: '学号', width: 130, formatter: (row: RunnerItem) => row.studentId || '--' },
        {
          prop: 'certifyStatus',
          label: '认证状态',
          width: 110,
          formatter: (row: RunnerItem) =>
            h(ElTag, { type: tagTypeOf(row.certifyStatus, RUNNER_STATUS_MAP) }, () => RUNNER_STATUS_TEXT[row.certifyStatus] || row.certifyStatus)
        },
        {
          prop: 'realnameStatus',
          label: '实名',
          width: 100,
          formatter: (row: RunnerItem) => REALNAME_STATUS_TEXT[row.realnameStatus] || row.realnameStatus
        },
        { prop: 'identityName', label: '实名姓名', width: 110, formatter: (row: RunnerItem) => row.identityName || '--' },
        { prop: 'identityIdLast4', label: '证件后4位', width: 100, formatter: (row: RunnerItem) => row.identityIdLast4 || '--' },
        { prop: 'totalOrders', label: '接单', width: 70, align: 'center' },
        { prop: 'totalCompleted', label: '完成', width: 70, align: 'center' },
        { prop: 'totalCancelled', label: '取消', width: 70, align: 'center' },
        {
          prop: 'certifiedAt',
          label: '认证时间',
          width: 160,
          formatter: (row: RunnerItem) => formatTime(row.certifiedAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 160,
          fixed: 'right',
          formatter: (row: RunnerItem) =>
            row.certifyStatus === 'submitted'
              ? h('div', [
                  h(ElButton, { size: 'small', link: true, type: 'success', onClick: () => audit(row, 'approved') }, () => '通过'),
                  h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => audit(row, 'rejected') }, () => '驳回')
                ])
              : h('span', { class: 'no-op' }, '--')
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const audit = async (row: RunnerItem, status: string) => {
    if (status === 'approved') {
      await ElMessageBox.confirm(`确定通过「${row.nickname || row.userId}」的跑腿员认证吗？`, '审核认证', { type: 'success' })
      await fetchAuditRunner(row.userId, { status })
    } else {
      const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回认证', {
        inputPlaceholder: '驳回原因',
        inputValidator: (v: string) => (v ? true : '请输入驳回原因'),
        type: 'warning'
      })
      await fetchAuditRunner(row.userId, { status, rejectReason: value })
    }
    ElMessage.success(status === 'approved' ? '已通过认证' : '已驳回')
    refreshData()
  }
</script>

<style lang="scss" scoped>
  .runner-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
  .no-op {
    color: var(--el-text-color-placeholder);
  }
  .option-main {
    font-size: 13px;
    line-height: 1.4;
  }
  .option-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
</style>
