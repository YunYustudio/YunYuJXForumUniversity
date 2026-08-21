<template>
  <div class="errand-review-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams">
      <template #keyword>
        <ElSelect
          v-model="searchForm.id"
          filterable
          remote
          clearable
          placeholder="输入评价内容搜索"
          :remote-method="(kw: string) => remoteSearch(kw)"
          :loading="searching"
          :label="selectedReviewLabel"
          @focus="remoteSearch('')"
        >
          <ElOption
            v-for="r in reviewOptions"
            :key="r.id"
            :value="r.id"
            :label="r.content || `评价 #${r.id}`"
          >
            <ReviewOptionItem :review="r" />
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
  import { ElTag, ElRate, ElButton, ElMessageBox, ElSelect, ElOption } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import { fetchErrandReviewPage } from '@/api/admin/errand'
  import { formatTime } from '@/utils/admin/formatters'

  defineOptions({ name: 'ErrandReview' })

  type ReviewItem = Api.ErrandReview.Item

  const searchForm = ref({
    id: undefined as number | undefined,
    auditStatus: undefined as string | undefined
  })

  // ---------- 远程搜索下拉：输入评价内容模糊搜索，选中后按评价 ID 精确筛选 ----------
  const searching = ref(false)
  const reviewOptions = ref<ReviewItem[]>([])
  const reviewCache = new Map<number, ReviewItem>()

  const selectedReviewLabel = computed(() => {
    if (searchForm.value.id == null) return undefined
    const r = reviewCache.get(searchForm.value.id)
    return r ? r.content || `评价 #${r.id}` : undefined
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchReviewOptions(keyword.trim())
    }, 300)
  }

  const fetchReviewOptions = async (keyword: string) => {
    searching.value = true
    try {
      const res = await fetchErrandReviewPage({ page: 1, size: 20, keyword: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((r) => reviewCache.set(r.id, r))
      reviewOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：评价内容 + 发布人→跑腿员
  const ReviewOptionItem = defineComponent({
    name: 'ReviewOptionItem',
    props: { review: { type: Object as PropType<ReviewItem>, required: true } },
    setup(props) {
      return () =>
        h('div', { style: 'padding: 4px 0' }, [
          h('p', { class: 'option-main' }, props.review.content || `评价 #${props.review.id}`),
          h(
            'p',
            { class: 'option-sub' },
            `订单 ${props.review.orderId} · ${props.review.publisher?.nickname || props.review.publisherId} → ${props.review.runner?.nickname || props.review.runnerId}`
          )
        ])
    }
  })

  const formItems = computed(() => [
    { label: '评价', key: 'keyword' },
    {
      label: '安全状态',
      key: 'auditStatus',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: [
          { label: '通过', value: 'pass' },
          { label: '待审', value: 'pending' },
          { label: '拦截', value: 'blocked' }
        ]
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
      apiFn: fetchErrandReviewPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        { prop: 'id', label: 'ID', width: 80 },
        { prop: 'orderId', label: '订单ID', width: 90 },
        {
          prop: 'content',
          label: '评价内容',
          minWidth: 220,
          showOverflowTooltip: true,
          formatter: (row: ReviewItem) =>
            h('div', [
              h('span', row.content || '--'),
              h('div', { class: 'review-sub' }, `发布人：${row.publisher?.nickname || row.publisherId} → 跑腿员：${row.runner?.nickname || row.runnerId}`)
            ])
        },
        {
          prop: 'overallRating',
          label: '综合评分',
          width: 180,
          formatter: (row: ReviewItem) =>
            h(ElRate, { modelValue: row.overallRating, disabled: true, size: 'small' })
        },
        {
          prop: 'auditStatus',
          label: '安全状态',
          width: 100,
          formatter: (row: ReviewItem) =>
            h(
              ElTag,
              {
                type: row.auditStatus === 'pass' ? 'success' : row.auditStatus === 'pending' ? 'warning' : 'danger'
              },
              () => (row.auditStatus === 'pass' ? '通过' : row.auditStatus === 'pending' ? '待审' : '拦截')
            )
        },
        {
          prop: 'createdAt',
          label: '评价时间',
          width: 160,
          formatter: (row: ReviewItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 100,
          fixed: 'right',
          formatter: (row: ReviewItem) =>
            h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDetail(row) }, () => '详情')
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDetail = (row: ReviewItem) => {
    ElMessageBox.alert(
      `订单ID：${row.orderId}\n\n速度：${row.speedRating} 态度：${row.attitudeRating} 物品完好：${row.integrityRating}\n\n${row.content || '（无内容）'}`,
      `评价详情 #${row.id}`,
      { confirmButtonText: '关闭' }
    )
  }
</script>

<style lang="scss" scoped>
  .review-sub {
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
