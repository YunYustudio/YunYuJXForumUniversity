<template>
  <div class="operation-activity-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams">
      <template #keyword>
        <ElSelect
          v-model="searchForm.id"
          filterable
          remote
          clearable
          placeholder="输入活动标题搜索"
          :remote-method="(kw: string) => remoteSearch(kw)"
          :loading="searching"
          :label="selectedActivityLabel"
          @focus="remoteSearch('')"
        >
          <ElOption
            v-for="a in activityOptions"
            :key="a.id"
            :value="a.id"
            :label="a.title || `活动 #${a.id}`"
          >
            <ActivityOptionItem :activity="a" />
          </ElOption>
        </ElSelect>
      </template>
    </ArtSearchBar>

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增活动</ElButton>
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

    <!-- 活动编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增活动' : '编辑活动'" width="600px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <ElFormItem label="活动标题" prop="title">
          <ElInput v-model="formData.title" placeholder="请输入活动标题" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="副标题" prop="subtitle">
          <ElInput v-model="formData.subtitle" placeholder="请输入副标题（可选）" maxlength="255" />
        </ElFormItem>
        <ElFormItem label="活动类型" prop="activityType">
          <ElSelect v-model="formData.activityType" style="width: 100%">
            <ElOption label="线下活动" value="offline" />
            <ElOption label="线上活动" value="online" />
            <ElOption label="讲座" value="lecture" />
            <ElOption label="比赛" value="competition" />
            <ElOption label="其他" value="other" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="所属学校" prop="schoolId">
          <ElSelect v-model="formData.schoolId" style="width: 100%" clearable>
            <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="封面URL" prop="coverUrl">
          <ElInput v-model="formData.coverUrl" placeholder="请输入封面URL" />
        </ElFormItem>
        <ElFormItem label="活动时间" prop="timeRange">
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
        <ElFormItem label="活动地点" prop="location">
          <ElInput v-model="formData.location" placeholder="请输入活动地点" maxlength="255" />
        </ElFormItem>
        <ElFormItem label="人数上限" prop="maxParticipants">
          <ElInputNumber v-model="formData.maxParticipants" :min="0" :precision="0" style="width: 200px" />
          <span class="unit">0 表示不限</span>
        </ElFormItem>
        <ElFormItem label="奖励积分" prop="rewardPoints">
          <ElInputNumber v-model="formData.rewardPoints" :min="0" :precision="0" style="width: 200px" />
        </ElFormItem>
        <ElFormItem label="状态" prop="status">
          <ElSelect v-model="formData.status" style="width: 100%">
            <ElOption label="草稿" value="draft" />
            <ElOption label="已发布" value="published" />
            <ElOption label="已取消" value="cancelled" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="formData.sort" :min="0" :max="9999" />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="formData.enabled" :active-value="1" :inactive-value="0" />
        </ElFormItem>
        <ElFormItem label="活动内容" prop="content">
          <ElInput v-model="formData.content" type="textarea" :rows="4" placeholder="请输入活动内容" maxlength="2000" />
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
  import { h, reactive, defineComponent, type PropType } from 'vue'
  import { ElTag, ElMessageBox, ElMessage, ElButton, ElImage, ElSelect, ElOption, type FormInstance, type FormRules } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchActivityPage,
    fetchCreateActivity,
    fetchUpdateActivity,
    fetchDeleteActivity
  } from '@/api/admin/activity'
  import { fetchSchoolTree } from '@/api/admin/school'
  import {
    formatTime,
    ACTIVITY_STATUS_MAP,
    ACTIVITY_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'OperationActivity' })

  type ActivityItem = Api.Activity.Item

  const schoolOptions = ref<{ id: number; name: string }[]>([])
  const loadSchools = async () => {
    try {
      const list = await fetchSchoolTree()
      schoolOptions.value = list.map((s) => ({ id: s.id, name: s.name }))
    } catch {
      schoolOptions.value = []
    }
  }

  const searchForm = ref({
    id: undefined as number | undefined,
    status: undefined as string | undefined,
    activityType: undefined as string | undefined,
    schoolId: undefined as number | undefined
  })

  // ---------- 远程搜索下拉：输入活动标题模糊搜索，选中后按活动 ID 精确筛选 ----------
  const searching = ref(false)
  const activityOptions = ref<ActivityItem[]>([])
  const activityCache = new Map<number, ActivityItem>()

  const selectedActivityLabel = computed(() => {
    if (searchForm.value.id == null) return undefined
    const a = activityCache.get(searchForm.value.id)
    return a ? a.title || `活动 #${a.id}` : undefined
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchActivityOptions(keyword.trim())
    }, 300)
  }

  const fetchActivityOptions = async (keyword: string) => {
    searching.value = true
    try {
      const res = await fetchActivityPage({ page: 1, size: 20, keyword: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((a) => activityCache.set(a.id, a))
      activityOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：标题 + 副标题 + 类型 + 状态
  const ActivityOptionItem = defineComponent({
    name: 'ActivityOptionItem',
    props: { activity: { type: Object as PropType<ActivityItem>, required: true } },
    setup(props) {
      const typeMap: Record<string, string> = {
        offline: '线下',
        online: '线上',
        lecture: '讲座',
        competition: '比赛',
        other: '其他'
      }
      return () =>
        h('div', { style: 'padding: 4px 0' }, [
          h('p', { class: 'option-main' }, props.activity.title || `活动 #${props.activity.id}`),
          h(
            'p',
            { class: 'option-sub' },
            `${props.activity.subtitle || '无副标题'} · ${typeMap[props.activity.activityType] || props.activity.activityType} · ${ACTIVITY_STATUS_TEXT[props.activity.status] || props.activity.status}`
          )
        ])
    }
  })

  const formItems = computed(() => [
    { label: '活动', key: 'keyword' },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: Object.entries(ACTIVITY_STATUS_TEXT).map(([value, label]) => ({ label, value }))
      }
    },
    {
      label: '活动类型',
      key: 'activityType',
      type: 'select',
      props: {
        placeholder: '请选择类型',
        clearable: true,
        options: [
          { label: '线下活动', value: 'offline' },
          { label: '线上活动', value: 'online' },
          { label: '讲座', value: 'lecture' },
          { label: '比赛', value: 'competition' },
          { label: '其他', value: 'other' }
        ]
      }
    },
    {
      label: '所属学校',
      key: 'schoolId',
      type: 'select',
      props: {
        placeholder: '请选择学校',
        clearable: true,
        options: schoolOptions.value.map((s) => ({ label: s.name, value: s.id }))
      }
    }
  ])

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)
  const timeRange = ref<[number, number] | null>(null)

  const formData = reactive<Api.Activity.SaveParams>({
    title: '',
    subtitle: '',
    activityType: 'offline',
    coverUrl: '',
    content: '',
    location: '',
    maxParticipants: 0,
    status: 'draft',
    rewardPoints: 0,
    schoolId: undefined,
    sort: 0,
    enabled: 1
  })

  const rules: FormRules = {
    title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
    activityType: [{ required: true, message: '请选择活动类型', trigger: 'change' }]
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
      apiFn: fetchActivityPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'title',
          label: '活动',
          minWidth: 200,
          formatter: (row: ActivityItem) =>
            h('div', { class: 'flex-c' }, [
              row.coverUrl
                ? h(ElImage, { class: 'size-10 rounded-md', src: row.coverUrl, previewTeleported: true, fit: 'cover' })
                : null,
              h('div', { class: 'ml-2' }, [
                h('p', { class: 'activity-title' }, row.title || '--'),
                h('p', { class: 'activity-sub' }, row.subtitle || `#${row.id}`)
              ])
            ])
        },
        {
          prop: 'activityType',
          label: '类型',
          width: 100,
          formatter: (row: ActivityItem) => {
            const map: Record<string, string> = {
              offline: '线下',
              online: '线上',
              lecture: '讲座',
              competition: '比赛',
              other: '其他'
            }
            return map[row.activityType] || row.activityType
          }
        },
        {
          prop: 'time',
          label: '活动时间',
          minWidth: 170,
          formatter: (row: ActivityItem) => `${formatTime(row.startTime)} ~ ${formatTime(row.endTime)}`
        },
        { prop: 'location', label: '地点', minWidth: 120, showOverflowTooltip: true },
        {
          prop: 'participants',
          label: '人数',
          width: 100,
          align: 'center',
          formatter: (row: ActivityItem) =>
            row.maxParticipants ? `${row.currentParticipants}/${row.maxParticipants}` : `${row.currentParticipants}`
        },
        {
          prop: 'status',
          label: '状态',
          width: 90,
          formatter: (row: ActivityItem) =>
            h(ElTag, { type: tagTypeOf(row.status, ACTIVITY_STATUS_MAP) }, () => ACTIVITY_STATUS_TEXT[row.status] || row.status)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: ActivityItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteActivity(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDialog = (type: 'add' | 'edit', row?: ActivityItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      title: row?.title || '',
      subtitle: row?.subtitle || '',
      activityType: row?.activityType || 'offline',
      coverUrl: row?.coverUrl || '',
      content: row?.content || '',
      location: row?.location || '',
      maxParticipants: row?.maxParticipants ?? 0,
      status: row?.status || 'draft',
      rewardPoints: row?.rewardPoints ?? 0,
      schoolId: row?.schoolId ?? undefined,
      sort: row?.sort ?? 0,
      enabled: row?.enabled ?? 1
    })
    timeRange.value =
      row?.startTime && row?.endTime ? ([row.startTime, row.endTime] as [number, number]) : null
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const deleteActivity = async (row: ActivityItem) => {
    await ElMessageBox.confirm(`确定删除活动「${row.title}」吗？`, '删除活动', { type: 'warning' })
    await fetchDeleteActivity(row.id)
    ElMessage.success('已删除')
    refreshData()
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        const params: Api.Activity.SaveParams = { ...formData }
        if (timeRange.value) {
          params.startTime = timeRange.value[0]
          params.endTime = timeRange.value[1]
        }
        if (dialogType.value === 'add') {
          await fetchCreateActivity(params)
        } else if (currentId.value) {
          await fetchUpdateActivity(currentId.value, params)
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
  .activity-title {
    font-weight: 500;
  }
  .activity-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
  .unit {
    margin-left: 8px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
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
