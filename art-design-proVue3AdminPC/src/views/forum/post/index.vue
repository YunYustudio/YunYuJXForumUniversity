<template>
  <div class="forum-post-page art-full-height">
    <ArtSearchBar
      v-model="searchForm"
      :items="formItems"
      @search="handleSearch"
      @reset="resetSearchParams"
    >
      <template #postId>
        <ElSelect
          v-model="searchForm.postId"
          filterable
          remote
          clearable
          placeholder="输入标题搜索帖子"
          :remote-method="remoteSearch"
          :loading="searching"
          :label="selectedPost?.title"
          @focus="remoteSearch('')"
        >
          <ElOption v-for="p in postOptions" :key="p.id" :value="p.id" :label="p.title || '--'">
            <PostOptionItem :post="p" />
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

    <!-- 帖子详情弹窗 -->
    <ElDialog v-model="detailVisible" title="帖子详情" width="640px" align-center>
      <div v-loading="detailLoading" class="post-detail-loading">
        <template v-if="currentPost && !detailLoading">
          <div class="post-detail">
            <h3 class="post-title">{{ currentPost.title }}</h3>
            <div class="post-meta">
              <span>作者：{{ currentPost.author?.nickname || `#${currentPost.authorId}` }}</span>
              <span>板块ID：{{ currentPost.boardId }}</span>
              <span>发布时间：{{ formatTime(currentPost.createdAt) }}</span>
            </div>
            <div class="post-stats">
              <ElTag type="info">赞 {{ currentPost.likeCount }}</ElTag>
              <ElTag type="info">评 {{ currentPost.commentCount }}</ElTag>
              <ElTag type="info">看 {{ currentPost.viewCount }}</ElTag>
              <ElTag v-if="currentPost.pinned" type="danger">置顶</ElTag>
              <ElTag v-if="currentPost.featured" type="warning">精选</ElTag>
              <ElTag v-if="currentPost.trending" type="success">热门</ElTag>
            </div>
            <div class="post-content">{{ currentPost.content || '（无正文）' }}</div>
            <div v-if="currentPost.moderationReason" class="post-moderation">
              审核备注：{{ currentPost.moderationReason }}
            </div>
          </div>
        </template>
      </div>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
  import { h, defineComponent, type PropType } from 'vue'
  import {
    ElTag,
    ElMessageBox,
    ElMessage,
    ElButton,
    ElDropdown,
    ElDropdownMenu,
    ElDropdownItem,
    ElSelect,
    ElOption
  } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchPostPage,
    fetchPostDetail,
    fetchAuditPost,
    fetchRecallPost,
    fetchUpdatePostFlags
  } from '@/api/admin/post'
  import {
    formatTime,
    POST_STATUS_MAP,
    POST_STATUS_TEXT,
    POST_AUDIT_MAP,
    POST_AUDIT_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ForumPost' })

  type PostItem = Api.Post.Item

  const searchForm = ref({
    postId: undefined as number | undefined,
    status: undefined as string | undefined,
    auditStatus: undefined as string | undefined
  })

  // ---------- 远程搜索下拉：输入标题模糊搜索帖子，选中后按帖子 ID 精确筛选 ----------
  const searching = ref(false)
  const postOptions = ref<PostItem[]>([])
  // 帖子缓存：保证选中项在下拉数据源被替换后仍能回显 label
  const postCache = new Map<number, PostItem>()

  const selectedPost = computed(() => {
    if (searchForm.value.postId == null) return undefined
    return postCache.get(searchForm.value.postId)
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchPostOptions(keyword.trim())
    }, 300)
  }

  const fetchPostOptions = async (keyword: string) => {
    searching.value = true
    try {
      const res = await fetchPostPage({ page: 1, size: 20, keyword: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((p) => postCache.set(p.id, p))
      postOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：标题 + 作者 + ID
  const PostOptionItem = defineComponent({
    name: 'PostOptionItem',
    props: {
      post: { type: Object as PropType<PostItem>, required: true }
    },
    setup(props) {
      return () => {
        const { post } = props
        return h('div', { class: 'flex-c', style: 'padding: 4px 0' }, [
          h('div', { class: 'ml-1' }, [
            h('p', { class: 'post-option-title' }, post.title || '--'),
            h(
              'p',
              { class: 'email' },
              `#${post.id} · 作者：${post.author?.nickname || post.authorId} · ${formatTime(post.createdAt)}`
            )
          ])
        ])
      }
    }
  })

  const formItems = computed(() => [
    {
      label: '帖子',
      key: 'postId',
      type: 'input',
      props: { placeholder: '输入标题搜索帖子', clearable: true }
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: [
          { label: '已发布', value: 'published' },
          { label: '待审核', value: 'pending' },
          { label: '已屏蔽', value: 'blocked' },
          { label: '已删除', value: 'deleted' }
        ]
      }
    },
    {
      label: '审核状态',
      key: 'auditStatus',
      type: 'select',
      props: {
        placeholder: '请选择审核状态',
        clearable: true,
        options: [
          { label: '通过', value: 'pass' },
          { label: '待审', value: 'pending' },
          { label: '拦截', value: 'blocked' },
          { label: '人工复核', value: 'review' }
        ]
      }
    }
  ])

  const detailVisible = ref(false)
  const detailLoading = ref(false)
  const currentPost = ref<PostItem | null>(null)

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
      apiFn: fetchPostPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'title',
          label: '标题',
          minWidth: 220,
          showOverflowTooltip: true,
          formatter: (row: PostItem) =>
            h('div', [
              h('span', { class: 'post-title-cell' }, row.title || '--'),
              h(
                'div',
                { class: 'post-sub-cell' },
                `#${row.id} · 作者：${row.author?.nickname || row.authorId}`
              )
            ])
        },
        {
          prop: 'status',
          label: '状态',
          width: 100,
          formatter: (row: PostItem) =>
            h(
              ElTag,
              { type: tagTypeOf(row.status, POST_STATUS_MAP) },
              () => POST_STATUS_TEXT[row.status] || row.status
            )
        },
        {
          prop: 'auditStatus',
          label: '审核',
          width: 100,
          formatter: (row: PostItem) =>
            h(
              ElTag,
              { type: tagTypeOf(row.auditStatus, POST_AUDIT_MAP) },
              () => POST_AUDIT_TEXT[row.auditStatus] || row.auditStatus
            )
        },
        { prop: 'likeCount', label: '点赞', width: 80, align: 'center' },
        { prop: 'commentCount', label: '评论', width: 80, align: 'center' },
        { prop: 'viewCount', label: '浏览', width: 80, align: 'center' },
        {
          prop: 'flags',
          label: '标记',
          width: 160,
          formatter: (row: PostItem) =>
            h('div', { class: 'flex gap-1' }, [
              row.pinned ? h(ElTag, { type: 'danger', size: 'small' }, () => '置顶') : null,
              row.featured ? h(ElTag, { type: 'warning', size: 'small' }, () => '精选') : null,
              row.trending ? h(ElTag, { type: 'success', size: 'small' }, () => '热门') : null
            ])
        },
        {
          prop: 'createdAt',
          label: '发布时间',
          width: 160,
          formatter: (row: PostItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 200,
          fixed: 'right',
          formatter: (row: PostItem) =>
            h('div', [
              h(
                ElButton,
                { size: 'small', link: true, type: 'primary', onClick: () => showDetail(row) },
                () => '详情'
              ),
              h(
                ElDropdown,
                {
                  trigger: 'click',
                  onCommand: (cmd: string) => handleCommand(cmd, row)
                },
                () => [
                  h(ElButton, { size: 'small', link: true, type: 'primary' }, () => '审核'),
                  h(ElDropdownMenu, () => [
                    h(ElDropdownItem, { command: 'audit-pass' }, () => '审核通过'),
                    h(ElDropdownItem, { command: 'audit-block' }, () => '屏蔽'),
                    h(ElDropdownItem, { command: 'recall', divided: true }, () => '平台撤回'),
                    h(
                      ElDropdownItem,
                      { command: 'flag-pin', divided: true },
                      () => '置顶/取消置顶'
                    ),
                    h(ElDropdownItem, { command: 'flag-feature' }, () => '精选/取消精选'),
                    h(ElDropdownItem, { command: 'flag-trend' }, () => '热门/取消热门')
                  ])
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

  const showDetail = async (row: PostItem) => {
    currentPost.value = row
    detailVisible.value = true
    detailLoading.value = true
    try {
      const detail = await fetchPostDetail(row.id)
      currentPost.value = detail
    } finally {
      detailLoading.value = false
    }
  }

  const handleCommand = async (cmd: string, row: PostItem) => {
    if (cmd === 'audit-pass') {
      await ElMessageBox.confirm('确定审核通过该帖子吗？', '审核帖子', { type: 'success' })
      await fetchAuditPost(row.id, { status: 'published' })
      ElMessage.success('已通过')
      refreshData()
      return
    }
    if (cmd === 'audit-block') {
      const { value } = await ElMessageBox.prompt('请输入屏蔽原因', '屏蔽帖子', {
        inputPlaceholder: '屏蔽原因（可选）',
        inputValidator: (v: string) => (v ? true : '请输入屏蔽原因')
      })
      await fetchAuditPost(row.id, { status: 'blocked', reason: value })
      ElMessage.success('已屏蔽')
      refreshData()
      return
    }
    if (cmd === 'recall') {
      const { value } = await ElMessageBox.prompt('请输入撤回原因', '平台撤回', {
        inputPlaceholder: '撤回原因',
        inputValidator: (v: string) => (v ? true : '请输入撤回原因')
      })
      await fetchRecallPost(row.id, { reason: value })
      ElMessage.success('已撤回')
      refreshData()
      return
    }
    if (cmd === 'flag-pin' || cmd === 'flag-feature' || cmd === 'flag-trend') {
      const key = cmd === 'flag-pin' ? 'pinned' : cmd === 'flag-feature' ? 'featured' : 'trending'
      const current = Number(row[key as keyof PostItem]) === 1
      const label = cmd === 'flag-pin' ? '置顶' : cmd === 'flag-feature' ? '精选' : '热门'
      await ElMessageBox.confirm(`确定${current ? '取消' : '设置'}「${label}」吗？`, '运营标记', {
        type: 'warning'
      })
      await fetchUpdatePostFlags(row.id, { [key]: current ? 0 : 1 } as Api.Post.FlagParams)
      ElMessage.success('已更新')
      refreshData()
      return
    }
  }
</script>

<style lang="scss" scoped>
  .post-title-cell {
    font-weight: 500;
  }
  .post-sub-cell {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
  .post-detail-loading {
    min-height: 120px;
  }
  .post-detail {
    .post-title {
      font-size: 16px;
      font-weight: 600;
      margin-bottom: 8px;
    }
    .post-meta {
      display: flex;
      gap: 16px;
      font-size: 12px;
      color: var(--el-text-color-secondary);
      margin-bottom: 12px;
    }
    .post-stats {
      display: flex;
      gap: 8px;
      margin-bottom: 12px;
    }
    .post-content {
      background: var(--el-fill-color-light);
      border-radius: 6px;
      padding: 12px;
      line-height: 1.7;
      white-space: pre-wrap;
      word-break: break-word;
    }
    .post-moderation {
      margin-top: 12px;
      font-size: 12px;
      color: var(--el-color-warning);
    }
  }
</style>
