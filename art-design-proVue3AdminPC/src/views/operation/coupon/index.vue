<template>
  <div class="operation-coupon-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams" />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增模板</ElButton>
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

    <!-- 模板编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增模板' : '编辑模板'" width="560px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <ElFormItem label="模板名称" prop="name">
          <ElInput v-model="formData.name" placeholder="请输入模板名称" maxlength="64" />
        </ElFormItem>
        <ElFormItem label="券类型" prop="couponType">
          <ElRadioGroup v-model="formData.couponType">
            <ElRadio value="fixed">满减券</ElRadio>
            <ElRadio value="percent">折扣券</ElRadio>
          </ElRadioGroup>
        </ElFormItem>
        <template v-if="formData.couponType === 'fixed'">
          <ElFormItem label="优惠金额" prop="discountFen">
            <ElInputNumber v-model="formData.discountFen" :min="1" :step="100" :precision="0" style="width: 200px" />
            <span class="unit">分</span>
          </ElFormItem>
        </template>
        <template v-else>
          <ElFormItem label="折扣" prop="discountPct">
            <ElInputNumber v-model="formData.discountPct" :min="1" :max="99" :precision="0" style="width: 200px" />
            <span class="unit">折（如 85 表示 8.5 折）</span>
          </ElFormItem>
          <ElFormItem label="最高优惠" prop="maxDiscountFen">
            <ElInputNumber v-model="formData.maxDiscountFen" :min="0" :step="100" :precision="0" style="width: 200px" />
            <span class="unit">分</span>
          </ElFormItem>
        </template>
        <ElFormItem label="使用门槛" prop="minOrderFen">
          <ElInputNumber v-model="formData.minOrderFen" :min="0" :step="100" :precision="0" style="width: 200px" />
          <span class="unit">分（0 表示无门槛）</span>
        </ElFormItem>
        <ElFormItem label="发行总量" prop="totalCount">
          <ElInputNumber v-model="formData.totalCount" :min="0" :precision="0" style="width: 200px" />
        </ElFormItem>
        <ElFormItem label="每人限领" prop="perUserLimit">
          <ElInputNumber v-model="formData.perUserLimit" :min="1" :precision="0" style="width: 200px" />
        </ElFormItem>
        <ElFormItem label="所需积分" prop="pointsRequired">
          <ElInputNumber v-model="formData.pointsRequired" :min="0" :precision="0" style="width: 200px" />
          <span class="unit">0 表示免费领取</span>
        </ElFormItem>
        <ElFormItem label="适用范围" prop="scope">
          <ElSelect v-model="formData.scope" style="width: 100%">
            <ElOption label="全部" value="all" />
            <ElOption label="跑腿订单" value="errand" />
            <ElOption label="商城" value="shop" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="有效期" prop="timeRange">
          <ElDatePicker
            v-model="timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="x"
            style="width: 100%"
          />
        </ElFormItem>
        <ElFormItem label="状态" prop="status">
          <ElSelect v-model="formData.status" style="width: 100%">
            <ElOption label="草稿" value="draft" />
            <ElOption label="生效中" value="active" />
            <ElOption label="停用" value="disabled" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="说明" prop="description">
          <ElInput v-model="formData.description" type="textarea" :rows="2" placeholder="请输入模板说明" maxlength="255" />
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
    fetchCouponTemplatePage,
    fetchCreateCouponTemplate,
    fetchUpdateCouponTemplate,
    fetchDeleteCouponTemplate
  } from '@/api/admin/coupon'
  import {
    formatFen,
    formatTime,
    COUPON_TYPE_TEXT,
    COUPON_STATUS_MAP,
    COUPON_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'OperationCoupon' })

  type CouponItem = Api.Coupon.Item

  const searchForm = ref({
    status: undefined as string | undefined,
    couponType: undefined as string | undefined
  })

  const formItems = computed(() => [
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: Object.entries(COUPON_STATUS_TEXT).map(([value, label]) => ({ label, value }))
      }
    },
    {
      label: '券类型',
      key: 'couponType',
      type: 'select',
      props: {
        placeholder: '请选择类型',
        clearable: true,
        options: Object.entries(COUPON_TYPE_TEXT).map(([value, label]) => ({ label, value }))
      }
    }
  ])

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)
  const timeRange = ref<[number, number] | null>(null)

  const formData = reactive<Api.Coupon.SaveParams>({
    name: '',
    couponType: 'fixed',
    discountFen: 100,
    discountPct: 85,
    minOrderFen: 0,
    maxDiscountFen: 0,
    totalCount: 100,
    perUserLimit: 1,
    pointsRequired: 0,
    scope: 'all',
    status: 'draft',
    description: ''
  })

  const rules: FormRules = {
    name: [{ required: true, message: '请输入模板名称', trigger: 'blur' }],
    couponType: [{ required: true, message: '请选择券类型', trigger: 'change' }]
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
      apiFn: fetchCouponTemplatePage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'name',
          label: '模板名称',
          minWidth: 160,
          showOverflowTooltip: true,
          formatter: (row: CouponItem) =>
            h('div', [
              h('span', row.name || '--'),
              h('div', { class: 'coupon-sub' }, `#${row.id} · ${COUPON_TYPE_TEXT[row.couponType] || row.couponType}`)
            ])
        },
        {
          prop: 'discount',
          label: '优惠',
          width: 110,
          formatter: (row: CouponItem) =>
            row.couponType === 'fixed'
              ? `减 ${formatFen(row.discountFen)} 元`
              : `${row.discountPct} 折${row.maxDiscountFen ? `（最高减${formatFen(row.maxDiscountFen)}元）` : ''}`
        },
        {
          prop: 'minOrderFen',
          label: '门槛',
          width: 100,
          align: 'right',
          formatter: (row: CouponItem) => (row.minOrderFen ? `满 ${formatFen(row.minOrderFen)} 元` : '无门槛')
        },
        {
          prop: 'stock',
          label: '库存/领取/使用',
          width: 140,
          align: 'center',
          formatter: (row: CouponItem) => `${row.totalCount} / ${row.claimedCount} / ${row.usedCount}`
        },
        {
          prop: 'validity',
          label: '有效期',
          minWidth: 170,
          formatter: (row: CouponItem) => `${formatTime(row.startTime)} ~ ${formatTime(row.endTime)}`
        },
        {
          prop: 'status',
          label: '状态',
          width: 90,
          formatter: (row: CouponItem) =>
            h(ElTag, { type: tagTypeOf(row.status, COUPON_STATUS_MAP) }, () => COUPON_STATUS_TEXT[row.status] || row.status)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: CouponItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteCoupon(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDialog = (type: 'add' | 'edit', row?: CouponItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      name: row?.name || '',
      couponType: row?.couponType || 'fixed',
      discountFen: row?.discountFen ?? 100,
      discountPct: row?.discountPct ?? 85,
      minOrderFen: row?.minOrderFen ?? 0,
      maxDiscountFen: row?.maxDiscountFen ?? 0,
      totalCount: row?.totalCount ?? 100,
      perUserLimit: row?.perUserLimit ?? 1,
      pointsRequired: row?.pointsRequired ?? 0,
      scope: row?.scope || 'all',
      status: row?.status || 'draft',
      description: row?.description || ''
    })
    timeRange.value =
      row?.startTime && row?.endTime ? ([row.startTime, row.endTime] as [number, number]) : null
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const deleteCoupon = async (row: CouponItem) => {
    await ElMessageBox.confirm(`确定删除模板「${row.name}」吗？`, '删除模板', { type: 'warning' })
    await fetchDeleteCouponTemplate(row.id)
    ElMessage.success('已删除')
    refreshData()
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        const params: Api.Coupon.SaveParams = { ...formData }
        if (timeRange.value) {
          params.startTime = timeRange.value[0]
          params.endTime = timeRange.value[1]
        }
        if (dialogType.value === 'add') {
          await fetchCreateCouponTemplate(params)
        } else if (currentId.value) {
          await fetchUpdateCouponTemplate(currentId.value, params)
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
  .coupon-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
  .unit {
    margin-left: 8px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
</style>
