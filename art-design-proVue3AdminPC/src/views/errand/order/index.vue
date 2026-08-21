<template>
  <div class="errand-order-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams">
      <template #keyword>
        <ElSelect
          v-model="searchForm.id"
          filterable
          remote
          clearable
          placeholder="输入订单号/标题搜索订单"
          :remote-method="(kw: string) => remoteSearch(kw)"
          :loading="searching"
          :label="selectedOrderLabel"
          @focus="remoteSearch('')"
        >
          <ElOption
            v-for="o in orderOptions"
            :key="o.id"
            :value="o.id"
            :label="`${o.orderNo || ''} ${o.title || ''}`"
          >
            <OrderOptionItem :order="o" />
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

    <!-- 订单详情弹窗 -->
    <ElDialog v-model="detailVisible" title="订单详情" width="640px" align-center>
      <template v-if="currentOrder">
        <ElDescriptions :column="2" border>
          <ElDescriptionsItem label="订单编号">{{ currentOrder.orderNo }}</ElDescriptionsItem>
          <ElDescriptionsItem label="类型">{{ typeText(currentOrder.type) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="任务标题" :span="2">{{ currentOrder.title }}</ElDescriptionsItem>
          <ElDescriptionsItem label="发布人">{{ currentOrder.publisher?.nickname || `#${currentOrder.publisherId}` }}</ElDescriptionsItem>
          <ElDescriptionsItem label="接单人">{{ currentOrder.runner?.nickname || (currentOrder.runnerId ? `#${currentOrder.runnerId}` : '--') }}</ElDescriptionsItem>
          <ElDescriptionsItem label="取件地点">{{ currentOrder.pickup || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="送达地点">{{ currentOrder.delivery || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem label="赏金">{{ formatFenMoney(currentOrder.priceFen) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="手续费">{{ formatFenMoney(currentOrder.commissionFen) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="实付">{{ formatFenMoney(currentOrder.totalPayFen) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="状态">
            <ElTag :type="tagTypeOf(currentOrder.status, ERRAND_STATUS_MAP)">
              {{ ERRAND_STATUS_TEXT[currentOrder.status] || currentOrder.status }}
            </ElTag>
          </ElDescriptionsItem>
          <ElDescriptionsItem label="创建时间">{{ formatTime(currentOrder.createdAt) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="接单截止">{{ formatTime(currentOrder.deadlineAt) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="接单时间">{{ formatTime(currentOrder.acceptedAt) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="送达时间">{{ formatTime(currentOrder.deliveredAt) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="确认时间">{{ formatTime(currentOrder.confirmedAt) }}</ElDescriptionsItem>
          <ElDescriptionsItem label="任务详情" :span="2">{{ currentOrder.detail || '--' }}</ElDescriptionsItem>
          <ElDescriptionsItem v-if="currentOrder.cancelReason" label="取消原因" :span="2">{{ currentOrder.cancelReason }}</ElDescriptionsItem>
          <ElDescriptionsItem v-if="currentOrder.reviewContent" label="评价内容" :span="2">
            {{ currentOrder.reviewContent }}（{{ currentOrder.rating }}星）
          </ElDescriptionsItem>
        </ElDescriptions>
      </template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { h, defineComponent, type PropType } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, ElSelect, ElOption } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import { fetchErrandPage, fetchCancelErrand } from '@/api/admin/errand'
  import {
    formatTime,
    formatFenMoney,
    ERRAND_STATUS_MAP,
    ERRAND_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ErrandOrder' })

  type ErrandItem = Api.Errand.Item

  const searchForm = ref({
    id: undefined as number | undefined,
    status: undefined as string | undefined,
    paymentStatus: undefined as string | undefined
  })

  // ---------- 远程搜索下拉：输入订单号/标题模糊搜索，选中后按订单 ID 精确筛选 ----------
  const searching = ref(false)
  const orderOptions = ref<ErrandItem[]>([])
  const orderCache = new Map<number, ErrandItem>()

  const selectedOrderLabel = computed(() => {
    if (searchForm.value.id == null) return undefined
    const o = orderCache.get(searchForm.value.id)
    return o ? `${o.orderNo || ''} ${o.title || ''}` : undefined
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchOrderOptions(keyword.trim())
    }, 300)
  }

  const fetchOrderOptions = async (keyword: string) => {
    searching.value = true
    try {
      const res = await fetchErrandPage({ page: 1, size: 20, keyword: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((o) => orderCache.set(o.id, o))
      orderOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：订单号 + 标题 + 发布人 + 类型
  const OrderOptionItem = defineComponent({
    name: 'OrderOptionItem',
    props: { order: { type: Object as PropType<ErrandItem>, required: true } },
    setup(props) {
      const typeMap: Record<string, string> = { FETCH: '代取', SEND: '代送', HELP: '代办' }
      return () =>
        h('div', { style: 'padding: 4px 0' }, [
          h('p', { class: 'option-main' }, `${props.order.orderNo || '--'} · ${props.order.title || '--'}`),
          h(
            'p',
            { class: 'option-sub' },
            `${typeMap[props.order.type] || props.order.type} · 发布人：${props.order.publisher?.nickname || `#${props.order.publisherId}`}`
          )
        ])
    }
  })

  const formItems = computed(() => [
    { label: '订单', key: 'keyword' },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: Object.entries(ERRAND_STATUS_TEXT).map(([value, label]) => ({ label, value }))
      }
    },
    {
      label: '支付状态',
      key: 'paymentStatus',
      type: 'select',
      props: {
        placeholder: '请选择支付状态',
        clearable: true,
        options: [
          { label: '已支付', value: 'paid' },
          { label: '未支付', value: 'unpaid' },
          { label: '已退款', value: 'refunded' }
        ]
      }
    }
  ])

  const detailVisible = ref(false)
  const currentOrder = ref<ErrandItem | null>(null)

  const typeText = (type: string) => {
    const map: Record<string, string> = { FETCH: '代取', SEND: '代送', HELP: '代办' }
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
      apiFn: fetchErrandPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        { prop: 'orderNo', label: '订单号', width: 180, showOverflowTooltip: true },
        {
          prop: 'title',
          label: '任务标题',
          minWidth: 180,
          showOverflowTooltip: true,
          formatter: (row: ErrandItem) =>
            h('div', [
              h('span', row.title || '--'),
              h('div', { class: 'order-sub' }, `${typeText(row.type)} · #${row.id}`)
            ])
        },
        {
          prop: 'publisher',
          label: '发布人',
          width: 130,
          formatter: (row: ErrandItem) => row.publisher?.nickname || `#${row.publisherId}`
        },
        {
          prop: 'runner',
          label: '接单人',
          width: 130,
          formatter: (row: ErrandItem) => row.runner?.nickname || (row.runnerId ? `#${row.runnerId}` : '--')
        },
        {
          prop: 'totalPayFen',
          label: '实付',
          width: 100,
          align: 'right',
          formatter: (row: ErrandItem) => formatFenMoney(row.totalPayFen)
        },
        {
          prop: 'status',
          label: '状态',
          width: 110,
          formatter: (row: ErrandItem) =>
            h(ElTag, { type: tagTypeOf(row.status, ERRAND_STATUS_MAP) }, () => ERRAND_STATUS_TEXT[row.status] || row.status)
        },
        {
          prop: 'createdAt',
          label: '创建时间',
          width: 160,
          formatter: (row: ErrandItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: ErrandItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDetail(row) }, () => '详情'),
              row.status !== 'completed' && row.status !== 'cancelled'
                ? h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => cancelOrder(row) }, () => '取消')
                : null
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDetail = (row: ErrandItem) => {
    currentOrder.value = row
    detailVisible.value = true
  }

  const cancelOrder = async (row: ErrandItem) => {
    const { value } = await ElMessageBox.prompt('请输入取消原因', '取消订单', {
      inputPlaceholder: '取消原因（可选）',
      type: 'warning'
    })
    await fetchCancelErrand(row.id, { reason: value })
    ElMessage.success('订单已取消')
    refreshData()
  }
</script>

<style lang="scss" scoped>
  .order-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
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
