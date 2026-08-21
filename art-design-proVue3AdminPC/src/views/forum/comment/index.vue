<template>
  <div class="forum-comment-page art-full-height">
    <ArtSearchBar
      v-model="searchForm"
      :items="formItems"
      @search="handleSearch"
      @reset="resetSearchParams"
    >
      <template #commentId>
        <ElSelect
          v-model="searchForm.commentId"
          filterable
          remote
          clearable
          placeholder="输入内容搜索评论"
          :remote-method="remoteSearch"
          :loading="searching"
          :label="selectedComment?.content"
          @focus="remoteSearch('')"
        >
          <ElOption
            v-for="c in commentOptions"
            :key="c.id"
            :value="c.id"
            :label="c.content || '--'"
          >
            <CommentOptionItem :comment="c" />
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
  import { fetchCommentPage, fetchDeleteComment } from '@/api/admin/comment'
  import {
    formatTime,
    COMMENT_STATUS_MAP,
    COMMENT_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ForumComment' })

  type CommentItem = Api.Comment.Item

  const searchForm = ref({
    commentId: undefined as number | undefined,
    postId: undefined as number | undefined,
    status: undefined as string | undefined
  })

  // ---------- 远程搜索下拉：输入内容模糊搜索评论，选中后按评论 ID 精确筛选 ----------
  const searching = ref(false)
  const commentOptions = ref<CommentItem[]>([])
  // 评论缓存：保证选中项在下拉数据源被替换后仍能回显 label
  const commentCache = new Map<number, CommentItem>()

  const selectedComment = computed(() => {
    if (searchForm.value.commentId == null) return undefined
    return commentCache.get(searchForm.value.commentId)
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchCommentOptions(keyword.trim())
    }, 300)
  }

  const fetchCommentOptions = async (keyword: string) => {
    searching.value = true
    try {
      const res = await fetchCommentPage({ page: 1, size: 20, keyword: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((c) => commentCache.set(c.id, c))
      commentOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：评论内容 + 作者 + 帖子 ID
  const CommentOptionItem = defineComponent({
    name: 'CommentOptionItem',
    props: {
      comment: { type: Object as PropType<CommentItem>, required: true }
    },
    setup(props) {
      return () => {
        const { comment } = props
        return h('div', { class: 'flex-c', style: 'padding: 4px 0' }, [
          h('div', { class: 'ml-1' }, [
            h('p', { class: 'comment-option-content' }, comment.content || '--'),
            h(
              'p',
              { class: 'comment-sub' },
              `#${comment.id} · 帖子 #${comment.postId} · 作者：${comment.author?.nickname || comment.authorId}`
            )
          ])
        ])
      }
    }
  })

  const formItems = computed(() => [
    {
      label: '评论',
      key: 'commentId',
      type: 'input',
      props: { placeholder: '输入内容搜索评论', clearable: true }
    },
    {
      label: '帖子ID',
      key: 'postId',
      type: 'input',
      props: { placeholder: '请输入帖子ID', clearable: true }
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: [
          { label: '正常', value: 'visible' },
          { label: '隐藏', value: 'hidden' },
          { label: '已删除', value: 'deleted' }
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
      apiFn: fetchCommentPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        { prop: 'id', label: 'ID', width: 80 },
        {
          prop: 'content',
          label: '评论内容',
          minWidth: 240,
          showOverflowTooltip: true,
          formatter: (row: CommentItem) =>
            h('div', [
              h('span', row.content || '--'),
              h(
                'div',
                { class: 'comment-sub' },
                `帖子 #${row.postId} · 作者：${row.author?.nickname || row.authorId}`
              )
            ])
        },
        { prop: 'likeCount', label: '点赞', width: 80, align: 'center' },
        {
          prop: 'status',
          label: '状态',
          width: 100,
          formatter: (row: CommentItem) =>
            h(
              ElTag,
              { type: tagTypeOf(row.status, COMMENT_STATUS_MAP) },
              () => COMMENT_STATUS_TEXT[row.status] || row.status
            )
        },
        {
          prop: 'createdAt',
          label: '评论时间',
          width: 160,
          formatter: (row: CommentItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 100,
          fixed: 'right',
          formatter: (row: CommentItem) =>
            h(
              ElButton,
              { size: 'small', type: 'danger', link: true, onClick: () => deleteComment(row) },
              () => '删除'
            )
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const deleteComment = async (row: CommentItem) => {
    const { value } = await ElMessageBox.prompt('请输入删除原因', '删除评论', {
      inputPlaceholder: '删除原因（可选）',
      type: 'warning'
    })
    await fetchDeleteComment(row.id, { reason: value })
    ElMessage.success('已删除')
    refreshData()
  }
</script>

<style lang="scss" scoped>
  .comment-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
</style>
