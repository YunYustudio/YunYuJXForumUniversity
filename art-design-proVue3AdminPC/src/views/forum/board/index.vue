<template>
  <div class="forum-board-page art-full-height">
    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增板块</ElButton>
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

    <!-- 板块编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增板块' : '编辑板块'" width="520px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="90px">
        <ElFormItem label="板块标题" prop="title">
          <ElInput v-model="formData.title" placeholder="请输入板块标题" maxlength="64" />
        </ElFormItem>
        <ElFormItem label="板块标识" prop="boardKey">
          <ElInput v-model="formData.boardKey" placeholder="字母/数字/下划线，如 campus_life" maxlength="32" />
        </ElFormItem>
        <ElFormItem label="板块描述" prop="description">
          <ElInput v-model="formData.description" type="textarea" :rows="2" placeholder="请输入板块描述" maxlength="255" />
        </ElFormItem>
        <ElFormItem label="板块图标" prop="icon">
          <ElUpload :auto-upload="false" :show-file-list="false" accept="image/*" :on-change="onIconChange">
            <div v-if="formData.icon" class="icon-uploader"><ElImage :src="resolveBoardIcon(formData.icon)" class="icon-uploader__img" fit="contain" /><span class="icon-uploader__overlay">点击替换</span></div>
            <div v-else class="icon-uploader icon-uploader--empty"><ElIcon><Plus /></ElIcon><span>上传板块图标</span></div>
          </ElUpload>
          <ElButton v-if="formData.icon" link type="danger" @click="formData.icon = ''">移除图标</ElButton>
        </ElFormItem>
        <ElFormItem label="主题色" prop="color">
          <ElColorPicker v-model="formData.color" />
        </ElFormItem>
        <ElFormItem label="封面URL" prop="cover">
          <ElInput v-model="formData.cover" placeholder="请输入封面URL" />
        </ElFormItem>
        <ElFormItem label="排序" prop="sort">
          <ElInputNumber v-model="formData.sort" :min="0" :max="9999" />
        </ElFormItem>
        <ElFormItem label="是否启用" prop="enabled">
          <ElSwitch v-model="formData.enabled" :active-value="1" :inactive-value="0" />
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
  import { ElSwitch, ElMessageBox, ElMessage, ElButton, ElImage, ElIcon, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
  import { Plus } from '@element-plus/icons-vue'
  import request from '@/utils/http'
  import { useTable } from '@/hooks/core/useTable'
  import { fetchBoardList, fetchCreateBoard, fetchUpdateBoard, fetchDeleteBoard } from '@/api/admin/board'

  defineOptions({ name: 'ForumBoard' })

  type BoardItem = Api.Board.Item

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const statusUpdating = ref<number | null>(null)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)

  const formData = reactive<Api.Board.SaveParams>({
    title: '',
    boardKey: '',
    description: '',
    icon: '',
    color: '',
    cover: '',
    sort: 0,
    enabled: 1
  })

  const rules: FormRules = {
    title: [{ required: true, message: '请输入板块标题', trigger: 'blur' }],
    boardKey: [
      { required: true, message: '请输入板块标识', trigger: 'blur' },
      { pattern: /^[A-Za-z0-9_-]{1,32}$/, message: '仅字母/数字/下划线/中划线，最长32位', trigger: 'blur' }
    ]
  }

  const onIconChange = async (file: UploadFile) => {
    const raw = file.raw
    if (!raw) return
    if (!raw.type.startsWith('image/')) return ElMessage.error('只能上传图片文件')
    if (raw.size > 5 * 1024 * 1024) return ElMessage.error('图标大小不能超过 5MB')
    const data = new FormData()
    data.append('file', raw)
    try {
      const result = await request.post<{ url: string }>({ url: '/upload/image', data, showErrorMessage: false })
      if (!result?.url) throw new Error('empty url')
      formData.icon = result.url
      ElMessage.success('板块图标上传成功')
    } catch { ElMessage.error('板块图标上传失败') }
  }

  const {
    columns,
    columnChecks,
    data,
    loading,
    pagination,
    handleSizeChange,
    handleCurrentChange,
    refreshData
  } = useTable({
    core: {
      apiFn: async () => {
        const list = await fetchBoardList()
        return { list, total: list.length }
      },
      apiParams: { page: 1, size: 100 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'title',
          label: '板块',
          minWidth: 180,
          formatter: (row: BoardItem) =>
            h('div', { class: 'flex-c' }, [
              row.icon
                ? h(ElImage, { class: 'size-9 rounded-md', src: resolveBoardIcon(row.icon), previewTeleported: true, fit: 'cover' })
                : null,
              h('div', { class: 'ml-2' }, [
                h('p', { class: 'board-title' }, row.title),
                h('p', { class: 'board-key' }, row.boardKey)
              ])
            ])
        },
        { prop: 'description', label: '描述', minWidth: 180, showOverflowTooltip: true },
        {
          prop: 'color',
          label: '主题色',
          width: 90,
          formatter: (row: BoardItem) =>
            h('span', {
              class: 'board-color-dot',
              style: { background: row.color || '#ccc' }
            })
        },
        { prop: 'sort', label: '排序', width: 80, align: 'center' },
        {
          prop: 'enabled',
          label: '状态',
          width: 110,
          formatter: (row: BoardItem) =>
            h(ElSwitch, {
              modelValue: row.enabled,
              activeValue: 1,
              inactiveValue: 0,
              inlinePrompt: true,
              activeText: '启用',
              inactiveText: '停用',
              loading: statusUpdating.value === row.id,
              'onUpdate:modelValue': (value: string | number | boolean) => toggleBoard(row, value)
            })
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: BoardItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteBoard(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const showDialog = (type: 'add' | 'edit', row?: BoardItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      title: row?.title || '',
      boardKey: row?.boardKey || '',
      description: row?.description || '',
      icon: row?.icon || '',
      color: row?.color || '',
      cover: row?.cover || '',
      sort: row?.sort ?? 0,
      enabled: row?.enabled ?? 1
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const resolveBoardIcon = (icon: string) => {
    if (!icon) return ''
    if (/^(https?:|data:|\/)/.test(icon)) return icon
    return `/board/${icon}`
  }

  const toggleBoard = async (row: BoardItem, enabled: string | number | boolean) => {
    const next = Number(enabled)
    if (statusUpdating.value !== null) return
    const previous = row.enabled
    row.enabled = next
    statusUpdating.value = row.id
    try {
      await fetchUpdateBoard(row.id, {
        title: row.title,
        boardKey: row.boardKey,
        description: row.description || '',
        icon: row.icon || '',
        color: row.color || '',
        cover: row.cover || '',
        sort: row.sort ?? 0,
        enabled: next
      })
      ElMessage.success(next === 1 ? '板块已启用' : '板块已停用')
      await refreshData()
    } catch (error) {
      row.enabled = previous
    } finally {
      statusUpdating.value = null
    }
  }

  const deleteBoard = async (row: BoardItem) => {
    await ElMessageBox.confirm(`确定删除板块「${row.title}」吗？历史帖子将保留。`, '删除板块', { type: 'warning' })
    await fetchDeleteBoard(row.id)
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
          await fetchCreateBoard(formData)
        } else if (currentId.value) {
          await fetchUpdateBoard(currentId.value, formData)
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
  .board-title {
    font-weight: 500;
  }
  .board-key {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }
  .board-color-dot {
    display: inline-block;
    width: 20px;
    height: 20px;
    border-radius: 4px;
    border: 1px solid var(--el-border-color);
  }
  .icon-uploader { position: relative; width: 96px; height: 96px; display: flex; align-items: center; justify-content: center; overflow: hidden; border: 1px dashed var(--el-border-color); border-radius: 6px; cursor: pointer; }
  .icon-uploader--empty { flex-direction: column; gap: 6px; color: var(--el-text-color-secondary); font-size: 12px; }
  .icon-uploader__img { width: 100%; height: 100%; }
  .icon-uploader__overlay { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; color: #fff; background: rgba(0,0,0,.45); opacity: 0; transition: opacity .2s; font-size: 12px; }
  .icon-uploader:hover .icon-uploader__overlay { opacity: 1; }
</style>
