<template>
  <div class="forum-user-page art-full-height">
    <!-- 搜索栏 -->
    <ArtSearchBar
      v-model="searchForm"
      :items="formItems"
      @search="handleSearch"
      @reset="resetSearchParams"
    >
      <template #nickname>
        <ElSelect
          v-model="searchForm.userId"
          filterable
          remote
          clearable
          placeholder="输入昵称搜索用户"
          :remote-method="(kw: string) => remoteSearch(kw, 'nickname')"
          :loading="searching"
          :label="selectedUser?.nickname"
          @focus="remoteSearch('', 'nickname')"
        >
          <ElOption
            v-for="u in nicknameOptions"
            :key="u.userId"
            :value="u.userId"
            :label="u.nickname || '--'"
          >
            <UserOptionItem :user="u" highlight="nickname" />
          </ElOption>
        </ElSelect>
      </template>
      <template #phone>
        <ElSelect
          v-model="searchForm.userId"
          filterable
          remote
          clearable
          placeholder="输入手机号搜索用户"
          :remote-method="(kw: string) => remoteSearch(kw, 'phone')"
          :loading="searching"
          :label="selectedUser?.phoneMasked"
          @focus="remoteSearch('', 'phone')"
        >
          <ElOption
            v-for="u in phoneOptions"
            :key="u.userId"
            :value="u.userId"
            :label="u.phoneMasked || '--'"
          >
            <UserOptionItem :user="u" highlight="phone" />
          </ElOption>
        </ElSelect>
      </template>
      <template #studentId>
        <ElSelect
          v-model="searchForm.userId"
          filterable
          remote
          clearable
          placeholder="输入学号搜索用户"
          :remote-method="(kw: string) => remoteSearch(kw, 'studentId')"
          :loading="searching"
          :label="selectedUser?.studentId"
          @focus="remoteSearch('', 'studentId')"
        >
          <ElOption
            v-for="u in studentIdOptions"
            :key="u.userId"
            :value="u.userId"
            :label="u.studentId || '--'"
          >
            <UserOptionItem :user="u" highlight="studentId" />
          </ElOption>
        </ElSelect>
      </template>
    </ArtSearchBar>

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="openCreateDialog" v-ripple>新增用户</ElButton>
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

      <!-- 新增 / 编辑用户对话框 -->
      <ElDialog
        v-model="dialogVisible"
        :title="isEdit ? '编辑用户资料' : '新增用户'"
        width="560px"
        destroy-on-close
      >
        <ElForm ref="formRef" :model="formData" :rules="formRules" label-width="90px">
          <ElFormItem label="昵称" prop="nickname">
            <ElInput v-model="formData.nickname" placeholder="请输入昵称" maxlength="64" />
          </ElFormItem>
          <ElFormItem label="手机号" prop="phone">
            <ElInput v-model="formData.phone" placeholder="请输入手机号（选填）" maxlength="11" />
          </ElFormItem>
          <ElFormItem label="性别" prop="gender">
            <ElSelect
              v-model="formData.gender"
              placeholder="请选择性别"
              clearable
              style="width: 100%"
            >
              <ElOption label="男" value="male" />
              <ElOption label="女" value="female" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="学号" prop="studentId">
            <ElInput v-model="formData.studentId" placeholder="请输入学号（选填）" maxlength="64" />
          </ElFormItem>
          <ElFormItem label="学校" prop="schoolId">
            <ElSelect
              v-model="formData.schoolId"
              placeholder="请选择学校"
              clearable
              style="width: 100%"
              @change="onSchoolChange"
            >
              <ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="校区" prop="campusId">
            <ElSelect
              v-model="formData.campusId"
              placeholder="请选择校区"
              clearable
              style="width: 100%"
            >
              <ElOption v-for="c in campusOptions" :key="c.id" :label="c.name" :value="c.id" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="角色" prop="role">
            <ElSelect v-model="formData.role" placeholder="请选择角色" style="width: 100%">
              <ElOption label="普通用户" value="user" />
              <ElOption label="论坛管理员" value="campus_admin" />
            </ElSelect>
          </ElFormItem>
          <ElFormItem label="状态" prop="status">
            <ElSelect v-model="formData.status" placeholder="请选择状态" style="width: 100%">
              <ElOption
                v-for="s in statusOptions"
                :key="s.value"
                :label="s.label"
                :value="s.value"
              />
            </ElSelect>
          </ElFormItem>
        </ElForm>
        <template #footer>
          <ElButton @click="dialogVisible = false">取消</ElButton>
          <ElButton type="primary" :loading="submitting" @click="submitForm">确定</ElButton>
        </template>
      </ElDialog>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { h, defineComponent, type PropType } from 'vue'
  import { EditPen, Delete, Lock, Unlock } from '@element-plus/icons-vue'
  import {
    ElTag,
    ElImage,
    ElMessageBox,
    ElMessage,
    ElButton,
    ElSelect,
    ElOption,
    ElDialog,
    ElForm,
    ElFormItem,
    ElInput
  } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchForumUserPage,
    fetchCreateForumUser,
    fetchUpdateForumUser,
    fetchDeleteForumUser,
    fetchUpdateForumUserRole,
    fetchUpdateForumUserStatus
  } from '@/api/admin/forum-user'
  import { fetchSchoolTree } from '@/api/admin/school'
  import {
    formatTime,
    USER_STATUS_MAP,
    USER_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'ForumUser' })

  type UserItem = Api.ForumUser.UserItem
  type SearchField = 'nickname' | 'phone' | 'studentId'

  const searchForm = ref({
    userId: undefined as number | undefined,
    status: undefined as string | undefined
  })

  // ---------- 远程搜索下拉（昵称 / 手机号 / 学号 三个入口，选中后按 userId 精确筛选） ----------
  const searching = ref(false)
  const nicknameOptions = ref<UserItem[]>([])
  const phoneOptions = ref<UserItem[]>([])
  const studentIdOptions = ref<UserItem[]>([])
  // 用户缓存：保证选中项在下拉数据源被替换后仍能回显 label
  const userCache = new Map<number, UserItem>()

  const selectedUser = computed(() => {
    if (searchForm.value.userId == null) return undefined
    return userCache.get(searchForm.value.userId)
  })

  let searchTimer: ReturnType<typeof setTimeout> | null = null
  const remoteSearch = (keyword: string, field: SearchField) => {
    if (searchTimer) clearTimeout(searchTimer)
    searchTimer = setTimeout(() => {
      searchTimer = null
      fetchUserOptions(keyword.trim(), field)
    }, 300)
  }

  const fetchUserOptions = async (keyword: string, field: SearchField) => {
    searching.value = true
    try {
      const res = await fetchForumUserPage({ page: 1, size: 20, [field]: keyword || undefined })
      const list = res?.list ?? []
      list.forEach((u) => userCache.set(u.userId, u))
      if (field === 'nickname') nicknameOptions.value = list
      else if (field === 'phone') phoneOptions.value = list
      else studentIdOptions.value = list
    } finally {
      searching.value = false
    }
  }

  // 下拉选项卡片：高亮主字段 + 辅助信息（头像 + 昵称/手机号/学号）
  const UserOptionItem = defineComponent({
    name: 'UserOptionItem',
    props: {
      user: { type: Object as PropType<UserItem>, required: true },
      highlight: { type: String as PropType<SearchField>, default: 'nickname' }
    },
    setup(props) {
      return () => {
        const { user } = props
        const highlightText =
          props.highlight === 'phone'
            ? user.phoneMasked || '未绑定手机号'
            : props.highlight === 'studentId'
              ? user.studentId || '无学号'
              : user.nickname || '--'
        return h('div', { class: 'flex-c', style: 'padding: 4px 0' }, [
          h(ElImage, { class: 'size-6 rounded-md', src: user.avatar, fit: 'cover' }),
          h('div', { class: 'ml-2' }, [
            h('p', { class: 'user-name' }, highlightText),
            h(
              'p',
              { class: 'email' },
              `${user.nickname || '--'} · ${user.phoneMasked || '未绑定'} · ${user.studentId || '无学号'}`
            )
          ])
        ])
      }
    }
  })

  const formItems = computed(() => [
    { label: '昵称', key: 'nickname' },
    { label: '手机号', key: 'phone' },
    { label: '学号', key: 'studentId' },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: [
          { label: '正常', value: 'active' },
          { label: '禁用', value: 'disabled' },
          { label: '封禁', value: 'banned' }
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
      apiFn: fetchForumUserPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'nickname',
          label: '用户',
          minWidth: 200,
          formatter: (row: UserItem) =>
            h('div', { class: 'user flex-c' }, [
              h(ElImage, {
                class: 'size-9.5 rounded-md',
                src: row.avatar,
                previewSrcList: [row.avatar],
                previewTeleported: true,
                fit: 'cover'
              }),
              h('div', { class: 'ml-2' }, [
                h('p', { class: 'user-name' }, row.nickname || '--'),
                h('p', { class: 'email' }, `ID: ${row.userId}`)
              ])
            ])
        },
        { prop: 'phoneMasked', label: '手机号', width: 130 },
        {
          prop: 'role',
          label: '角色',
          width: 110,
          formatter: (row: UserItem) =>
            h(ElTag, { type: row.role === 'campus_admin' ? 'warning' : 'info' }, () =>
              row.role === 'campus_admin' ? '论坛管理员' : '普通用户'
            )
        },
        {
          prop: 'status',
          label: '状态',
          width: 100,
          formatter: (row: UserItem) =>
            h(
              ElTag,
              { type: tagTypeOf(row.status, USER_STATUS_MAP) },
              () => USER_STATUS_TEXT[row.status] || row.status
            )
        },
        {
          prop: 'studentId',
          label: '学号',
          width: 130,
          formatter: (row: UserItem) => row.studentId || '--'
        },
        {
          prop: 'lastLoginAt',
          label: '最近登录',
          width: 160,
          formatter: (row: UserItem) => formatTime(row.lastLoginAt)
        },
        {
          prop: 'createdAt',
          label: '注册时间',
          width: 160,
          formatter: (row: UserItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 240,
          fixed: 'right',
          formatter: (row: UserItem) =>
            h('div', { class: 'flex-c gap-1' }, [
              h(
                ElButton,
                {
                  size: 'small',
                  type: 'primary',
                  plain: true,
                  icon: EditPen,
                  onClick: () => handleEdit(row)
                },
                () => '编辑'
              ),
              h(
                ElButton,
                {
                  size: 'small',
                  type: 'danger',
                  plain: true,
                  icon: Delete,
                  onClick: () => handleDelete(row)
                },
                () => '删除'
              ),
              h(
                ElButton,
                {
                  size: 'small',
                  type: row.status === 'banned' ? 'success' : 'warning',
                  plain: true,
                  icon: row.status === 'banned' ? Unlock : Lock,
                  onClick: () => handleBan(row)
                },
                () => (row.status === 'banned' ? '解封' : '封禁')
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

  // ---------- 新增 / 编辑对话框 ----------
  const dialogVisible = ref(false)
  const isEdit = ref(false)
  const submitting = ref(false)
  const formRef = ref<InstanceType<typeof ElForm>>()
  const editingUser = ref<UserItem | null>(null)

  const statusOptions = [
    { label: '正常', value: 'active' },
    { label: '禁用', value: 'disabled' },
    { label: '封禁', value: 'banned' }
  ]

  const schoolOptions = ref<Api.School.TreeItem[]>([])
  const campusOptions = ref<Api.School.CampusItem[]>([])
  const loadSchoolOptions = async () => {
    try {
      const list = await fetchSchoolTree()
      schoolOptions.value = list ?? []
    } catch {
      schoolOptions.value = []
    }
  }

  const formData = ref<Api.ForumUser.CreateParams & Api.ForumUser.UpdateParams>({
    nickname: '',
    phone: '',
    gender: '',
    studentId: '',
    schoolId: undefined,
    campusId: undefined,
    role: 'user',
    status: 'active'
  })

  const formRules = {
    nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
    phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
  }

  const onSchoolChange = (schoolId: number | undefined) => {
    formData.value.campusId = undefined
    campusOptions.value =
      schoolOptions.value
        .find((s) => s.id === schoolId)
        ?.campuses?.map((c) => ({
          id: c.id,
          schoolId: c.schoolId,
          name: c.name,
          location: c.location,
          latitude: c.latitude,
          longitude: c.longitude,
          runnerServiceQr: c.runnerServiceQr,
          sort: c.sort,
          enabled: c.enabled
        })) ?? []
  }

  const openCreateDialog = async () => {
    isEdit.value = false
    editingUser.value = null
    formData.value = {
      nickname: '',
      phone: '',
      gender: '',
      studentId: '',
      schoolId: undefined,
      campusId: undefined,
      role: 'user',
      status: 'active'
    }
    campusOptions.value = []
    await loadSchoolOptions()
    dialogVisible.value = true
  }

  const openEditDialog = (row: UserItem) => {
    isEdit.value = true
    editingUser.value = row
    formData.value = {
      nickname: row.nickname,
      phone: '',
      gender: '',
      studentId: row.studentId,
      schoolId: row.schoolId,
      campusId: row.campusId,
      role: row.role,
      status: row.status
    }
    const school = schoolOptions.value.find((s) => s.id === row.schoolId)
    campusOptions.value =
      school?.campuses?.map((c) => ({
        id: c.id,
        schoolId: c.schoolId,
        name: c.name,
        location: c.location,
        latitude: c.latitude,
        longitude: c.longitude,
        runnerServiceQr: c.runnerServiceQr,
        sort: c.sort,
        enabled: c.enabled
      })) ?? []
    dialogVisible.value = true
  }

  const submitForm = async () => {
    if (!formRef.value) return
    const valid = await formRef.value.validate().catch(() => false)
    if (!valid) return
    submitting.value = true
    try {
      if (isEdit.value && editingUser.value) {
        const { role, status, ...profilePayload } = formData.value
        // 剔除空值：后端按非 null 字段局部更新，空串会触发 @Pattern 校验失败
        const payload: Record<string, any> = {}
        Object.entries(profilePayload).forEach(([key, value]) => {
          if (value !== undefined && value !== null && value !== '') {
            payload[key] = value
          }
        })
        const changed = editingUser.value
        if (role && role !== changed.role) {
          await fetchUpdateForumUserRole(changed.userId, { role })
        }
        if (status && status !== changed.status) {
          await fetchUpdateForumUserStatus(changed.userId, { status })
        }
        await fetchUpdateForumUser(changed.userId, payload)
        ElMessage.success('用户资料已更新')
      } else {
        // 剔除空值：后端按非 null 字段局部更新，空串会触发 @Pattern 校验失败
        const payload: Record<string, any> = {}
        Object.entries(formData.value).forEach(([key, value]) => {
          if (value !== undefined && value !== null && value !== '') {
            payload[key] = value
          }
        })
        await fetchCreateForumUser(payload as Api.ForumUser.CreateParams)
        ElMessage.success('用户已创建')
      }
      dialogVisible.value = false
      refreshData()
    } finally {
      submitting.value = false
    }
  }

  const handleEdit = async (row: UserItem) => {
    await loadSchoolOptions()
    openEditDialog(row)
  }

  const handleDelete = async (row: UserItem) => {
    await ElMessageBox.confirm(
      `确定删除用户「${row.nickname}」吗？删除后该用户将无法登录，数据保留但不可见。`,
      '删除用户',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
    )
    await fetchDeleteForumUser(row.userId)
    ElMessage.success('用户已删除')
    refreshData()
  }

  const handleBan = async (row: UserItem) => {
    if (row.status === 'banned') {
      try {
        await ElMessageBox.confirm(
          `确定解除「${row.nickname}」的封禁吗？解除后该用户可正常登录。`,
          '解除封禁',
          { type: 'warning', confirmButtonText: '解封', cancelButtonText: '取消' }
        )
      } catch {
        // 用户取消，不解封
        return
      }
      await fetchUpdateForumUserStatus(row.userId, { status: 'active' })
      ElMessage.success('已解除封禁')
      refreshData()
      return
    }
    // 只有用户确认才封禁；取消弹窗不得继续执行
    let reason = ''
    try {
      const res = await ElMessageBox.prompt(
        `确定封禁「${row.nickname}」吗？封禁后该用户将无法登录。`,
        '封禁用户',
        {
          type: 'warning',
          inputPlaceholder: '请输入封禁原因（选填，留痕用）',
          inputType: 'textarea',
          inputValidator: (v: string) => (v && v.length > 256 ? '原因最长 256 字' : true),
          confirmButtonText: '封禁',
          cancelButtonText: '取消'
        }
      )
      reason = res.value ?? ''
    } catch {
      // 用户取消，不执行封禁
      return
    }
    await fetchUpdateForumUserStatus(row.userId, { status: 'banned', reason: reason || undefined })
    ElMessage.success('用户已封禁')
    refreshData()
  }
</script>
