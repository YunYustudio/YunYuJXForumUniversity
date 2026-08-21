<template>
  <div class="operation-banner-page art-full-height">
    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElButton type="primary" @click="showDialog('add')" v-ripple>新增轮播图</ElButton>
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

    <!-- 轮播图编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增轮播图' : '编辑轮播图'" width="620px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="110px">
        <ElFormItem label="轮播标题" prop="title">
          <ElInput v-model="formData.title" placeholder="请输入轮播标题" maxlength="64" show-word-limit />
        </ElFormItem>
        <ElFormItem label="轮播图" prop="imageUrl">
          <ElUpload
            :action="uploadImageUrl"
            :auto-upload="false"
            :show-file-list="false"
            accept="image/*"
            :on-change="onImageChange"
          >
            <div v-if="formData.imageUrl" class="banner-uploader">
              <ElImage
                :src="formData.imageUrl"
                class="banner-uploader__img"
                :preview-src-list="[formData.imageUrl]"
                fit="cover"
                preview-teleported
              />
              <div class="banner-uploader__overlay">点击替换</div>
            </div>
            <div v-else class="banner-uploader banner-uploader--empty">
              <ElIcon class="banner-uploader__icon"><Plus /></ElIcon>
              <span>上传轮播图</span>
            </div>
          </ElUpload>
          <div v-if="formData.imageUrl" class="banner-actions">
            <ElButton link type="danger" @click="removeImage">移除图片</ElButton>
          </div>
        </ElFormItem>
        <ElFormItem label="跳转类型">
          <ElRadioGroup v-model="formData.linkType" @change="onLinkTypeChange">
            <ElRadio value="none">不跳转</ElRadio>
            <ElRadio value="page">小程序页面</ElRadio>
            <ElRadio value="post">帖子详情</ElRadio>
            <ElRadio value="external">外链</ElRadio>
          </ElRadioGroup>
        </ElFormItem>
        <ElFormItem v-if="formData.linkType === 'page'" label="跳转页面" prop="linkUrl">
          <ElSelect v-model="formData.linkUrl" placeholder="选择要跳转的页面" clearable>
            <ElOption v-for="opt in pageOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem v-else-if="formData.linkType === 'post'" label="跳转帖子" prop="linkUrl">
          <ElSelect
            v-model="formData.linkUrl"
            filterable
            remote
            clearable
            :remote-method="searchPosts"
            :loading="loadingPosts"
            placeholder="输入标题搜索并选择帖子"
          >
            <ElOption v-for="opt in postOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem v-else-if="formData.linkType === 'external'" label="外链地址" prop="linkUrl">
          <ElInput v-model="formData.linkUrl" placeholder="https://example.com" maxlength="512" />
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="formData.sort" :min="0" :max="9999" />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="formData.enabled" inline-prompt active-text="启用" inactive-text="停用" />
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
  import { h } from 'vue'
  import { ElSwitch, ElMessageBox, ElMessage, ElButton, ElImage, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
  import { Plus } from '@element-plus/icons-vue'
  import { useTable } from '@/hooks/core/useTable'
  import request from '@/utils/http'
  import { fetchBannerPage, fetchCreateBanner, fetchUpdateBanner, fetchDeleteBanner } from '@/api/admin/banner'
  import { fetchPostPage, fetchPostDetail } from '@/api/admin/post'

  defineOptions({ name: 'OperationBanner' })

  type BannerItem = Api.Banner.Item

  // ElUpload `:action` 走浏览器直传需完整前缀；实际经 axios(baseURL=/adminapi) 上传则用相对路径，避免拼成 /adminapi/adminapi/upload/image
  const uploadImageUrl = `${import.meta.env.VITE_API_URL}/upload/image`
  const MAX_BANNER_IMAGE_SIZE = 5 // MB

  interface UploadResult {
    url: string
    path: string
    name: string
    size: number
  }

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)
  const statusUpdating = ref<number | null>(null)

  const formData = reactive<Api.Banner.SaveParams>({
    title: '',
    imageUrl: '',
    linkUrl: '',
    linkType: 'none',
    sort: 0,
    enabled: true
  })

  const linkTypeMap: Record<string, string> = {
    none: '不跳转',
    page: '小程序页面',
    post: '帖子详情',
    external: '外链'
  }

  const linkLabel = computed(() =>
    formData.linkType === 'page' ? '页面路径' : formData.linkType === 'post' ? '帖子ID' : formData.linkType === 'external' ? '外链地址' : '跳转目标'
  )
  const linkPlaceholder = computed(() =>
    formData.linkType === 'page'
      ? '/pages/board/board?id=3'
      : formData.linkType === 'post'
        ? '请输入帖子ID，如 1024'
        : formData.linkType === 'external'
          ? 'https://example.com'
          : ''
  )

  // 可跳转的小程序页面（对齐 jxfourm_uniopen/pages.json 的落地页，按需增删）
  const pageOptions = [
    { value: '/pages/index/index', label: '首页' },
    { value: '/pages/errand/errand', label: '跑腿大厅' },
    { value: '/pages/activity-list/activity-list', label: '活动' },
    { value: '/pages/hot-list/hot-list', label: '热榜' },
    { value: '/pages/recent-view/recent-view', label: '最近浏览' },
    { value: '/pages/favorite/favorite', label: '我的收藏' },
    { value: '/pages/message/message', label: '消息' },
    { value: '/pages/mine/mine', label: '我的' }
  ]

  // 帖子下拉：远程搜索真实帖子，value 存帖子 ID 字符串（与小程序端解析一致）
  const postOptions = ref<{ value: string; label: string }[]>([])
  const loadingPosts = ref(false)
  async function searchPosts(keyword?: string) {
    loadingPosts.value = true
    try {
      const res = await fetchPostPage({ page: 1, size: 20, keyword: keyword || '' })
      postOptions.value = (res?.list || []).map((p) => ({
        value: String(p.id),
        label: `#${p.id} · ${p.title || '（无标题）'}`
      }))
    } catch (error) {
      postOptions.value = []
    } finally {
      loadingPosts.value = false
    }
  }

  // 编辑回填：若已保存帖子跳转，把对应帖子标题加载进下拉，避免回显成空值
  async function syncPostOption() {
    if (formData.linkType !== 'post' || !formData.linkUrl) {
      postOptions.value = []
      return
    }
    const id = Number(formData.linkUrl)
    if (!Number.isInteger(id) || id <= 0) return
    try {
      const detail = await fetchPostDetail(id)
      if (detail) {
        postOptions.value = [{ value: String(detail.id), label: `#${detail.id} · ${detail.title || '（无标题）'}` }]
      }
    } catch (error) {
      // 帖子可能已删除，交由用户重新搜索选择
    }
  }

  // 仅在用户切换跳转类型时清空目标（@change 不触发于弹窗回填，避免清掉已保存值）
  const onLinkTypeChange = () => {
    formData.linkUrl = ''
    postOptions.value = []
    if (formData.linkType === 'post') searchPosts()
  }

  const rules: FormRules = {
    title: [{ required: true, message: '请输入轮播标题', trigger: 'blur' }],
    imageUrl: [{ required: true, message: '请上传轮播图', trigger: 'change' }],
    linkUrl: [
      {
        validator: (_rule, value, callback) => {
          if (formData.linkType !== 'none' && !value?.trim()) {
            callback(new Error('请填写跳转目标'))
          } else {
            callback()
          }
        },
        trigger: 'blur'
      }
    ]
  }

  // 选中文件即校验并上传统一文件接口，成功后回填 imageUrl
  const onImageChange = (file: UploadFile) => {
    const raw = file.raw
    if (!raw) return
    if (!raw.type.startsWith('image/')) {
      ElMessage.error('只能上传图片文件')
      return
    }
    if (raw.size / 1024 / 1024 >= MAX_BANNER_IMAGE_SIZE) {
      ElMessage.error(`图片大小不能超过 ${MAX_BANNER_IMAGE_SIZE}MB`)
      return
    }
    handleUploadImage(raw)
  }

  const handleUploadImage = async (raw: File) => {
    const fd = new FormData()
    fd.append('file', raw)
    try {
      const result = await request.post<UploadResult>({
        url: '/upload/image',
        data: fd,
        showErrorMessage: false
      })
      if (!result?.url) throw new Error('上传失败')
      formData.imageUrl = result.url
      ElMessage.success('轮播图上传成功')
    } catch (error) {
      console.error('轮播图上传失败:', error)
      ElMessage.error('轮播图上传失败')
    }
  }

  const removeImage = () => {
    formData.imageUrl = ''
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
      apiFn: fetchBannerPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'title',
          label: '标题 / 图片',
          minWidth: 220,
          formatter: (row: BannerItem) =>
            h('div', { class: 'flex-c' }, [
              row.imageUrl
                ? h(ElImage, { class: 'size-14 rounded-md', src: row.imageUrl, previewTeleported: true, fit: 'cover' })
                : null,
              h('p', { class: 'ml-2 banner-title' }, row.title || `#${row.id}`)
            ])
        },
        {
          prop: 'linkUrl',
          label: '跳转目标',
          minWidth: 200,
          formatter: (row: BannerItem) => {
            const typeLabel = linkTypeMap[row.linkType] || '不跳转'
            if (!row.linkUrl) return typeLabel === '不跳转' ? '不跳转' : `${typeLabel} · --`
            return `${typeLabel} · ${row.linkUrl}`
          }
        },
        { prop: 'sort', label: '排序', width: 80, align: 'center' },
        {
          prop: 'enabled',
          label: '状态',
          width: 110,
          formatter: (row: BannerItem) =>
            h(ElSwitch, {
              modelValue: row.enabled,
              activeValue: true,
              inactiveValue: false,
              inlinePrompt: true,
              activeText: '启用',
              inactiveText: '停用',
              loading: statusUpdating.value === row.id,
              'onUpdate:modelValue': (value: string | number | boolean) => toggleBanner(row, value)
            })
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: BannerItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteBanner(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const showDialog = (type: 'add' | 'edit', row?: BannerItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      title: row?.title || '',
      imageUrl: row?.imageUrl || '',
      linkUrl: row?.linkUrl || '',
      linkType: row?.linkType || (row?.linkUrl?.trim() ? 'external' : 'none'),
      sort: row?.sort ?? 0,
      enabled: row?.enabled ?? true
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
    syncPostOption()
  }

  const toggleBanner = async (row: BannerItem, enabled: string | number | boolean) => {
    const next = Boolean(enabled)
    if (statusUpdating.value !== null) return
    const previous = row.enabled
    row.enabled = next
    statusUpdating.value = row.id
    try {
      await fetchUpdateBanner(row.id, {
        title: row.title,
        imageUrl: row.imageUrl,
        linkUrl: row.linkUrl || '',
        sort: row.sort ?? 0,
        enabled: next
      })
      ElMessage.success(next ? '轮播图已启用' : '轮播图已停用')
      await refreshData()
    } catch (error) {
      row.enabled = previous
    } finally {
      statusUpdating.value = null
    }
  }

  const deleteBanner = async (row: BannerItem) => {
    await ElMessageBox.confirm(`确定删除轮播图「${row.title}」吗？`, '删除轮播图', { type: 'warning' })
    await fetchDeleteBanner(row.id)
    ElMessage.success('已删除')
    refreshData()
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (dialogType.value === 'add') {
          await fetchCreateBanner(formData)
        } else if (currentId.value) {
          await fetchUpdateBanner(currentId.value, formData)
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
  .banner-title {
    font-weight: 500;
  }
  .banner-uploader {
    position: relative;
    width: 160px;
    height: 60px;
    border-radius: 6px;
    overflow: hidden;
    cursor: pointer;
    border: 1px dashed var(--el-border-color);
    display: flex;
    align-items: center;
    justify-content: center;
    background-color: var(--el-fill-color-blank);
  }
  .banner-uploader--empty {
    flex-direction: column;
    gap: 4px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
  .banner-uploader--empty:hover {
    border-color: var(--el-color-primary);
    color: var(--el-color-primary);
  }
  .banner-uploader__img {
    width: 100%;
    height: 100%;
    display: block;
  }
  .banner-uploader__overlay {
    position: absolute;
    inset: 0;
    display: flex;
    align-items: center;
    justify-content: center;
    color: #fff;
    font-size: 12px;
    background: rgba(0, 0, 0, 0.45);
    opacity: 0;
    transition: opacity 0.2s;
  }
  .banner-uploader:hover .banner-uploader__overlay {
    opacity: 1;
  }
  .banner-uploader__icon {
    font-size: 18px;
  }
</style>