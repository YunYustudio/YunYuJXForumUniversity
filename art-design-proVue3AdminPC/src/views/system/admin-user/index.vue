<template>
  <div class="system-admin-user-page art-full-height">
    <ArtSearchBar v-model="searchForm" :items="formItems" @search="handleSearch" @reset="resetSearchParams" />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增管理员</ElButton>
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

    <!-- 管理员编辑弹窗 -->
    <ElDialog v-model="dialogVisible" :title="dialogType === 'add' ? '新增管理员' : '编辑管理员'" width="520px" align-center>
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <template v-if="dialogType === 'add'">
          <ElFormItem label="用户名" prop="username">
            <ElInput v-model="formData.username" placeholder="请输入用户名" maxlength="32" />
          </ElFormItem>
          <ElFormItem label="初始密码" prop="password">
            <ElInput v-model="formData.password" type="password" show-password placeholder="请输入初始密码" maxlength="64" />
          </ElFormItem>
        </template>
        <ElFormItem label="显示名称" prop="displayName">
          <ElInput v-model="formData.displayName" placeholder="请输入显示名称" maxlength="64" />
        </ElFormItem>
        <ElFormItem label="角色" prop="roleId">
          <ElSelect v-model="formData.roleId" style="width: 100%">
            <ElOption v-for="r in roleOptions" :key="r.id" :label="r.roleName" :value="r.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="状态" prop="status">
          <ElSelect v-model="formData.status" style="width: 100%">
            <ElOption label="启用" value="active" />
            <ElOption label="停用" value="disabled" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem v-if="dialogType === 'edit'" label="重置密码">
          <ElInput v-model="formData.password" type="password" show-password placeholder="留空则不修改密码" maxlength="64" />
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
    fetchAdminUserPage,
    fetchCreateAdminUser,
    fetchUpdateAdminUser,
    fetchDeleteAdminUser
  } from '@/api/admin/admin-user'
  import { fetchRoleOptions } from '@/api/admin/role'
  import { formatTime, ADMIN_STATUS_MAP, ADMIN_STATUS_TEXT, tagTypeOf } from '@/utils/admin/formatters'

  defineOptions({ name: 'SystemAdminUser' })

  type AdminUserItem = Api.AdminUser.Item

  const roleOptions = ref<Api.Role.Item[]>([])
  const loadRoles = async () => {
    try {
      roleOptions.value = await fetchRoleOptions()
    } catch {
      roleOptions.value = []
    }
  }

  const searchForm = ref({
    keyword: undefined as string | undefined,
    status: undefined as string | undefined
  })

  const formItems = computed(() => [
    {
      label: '关键字',
      key: 'keyword',
      type: 'input',
      props: { placeholder: '用户名/显示名称', clearable: true }
    },
    {
      label: '状态',
      key: 'status',
      type: 'select',
      props: {
        placeholder: '请选择状态',
        clearable: true,
        options: Object.entries(ADMIN_STATUS_TEXT).map(([value, label]) => ({ label, value }))
      }
    }
  ])

  const dialogType = ref<'add' | 'edit'>('add')
  const dialogVisible = ref(false)
  const submitting = ref(false)
  const formRef = ref<FormInstance>()
  const currentId = ref<number | null>(null)

  const formData = reactive<Record<string, any>>({
    username: '',
    password: '',
    displayName: '',
    roleId: undefined,
    status: 'active'
  })

  const rules: FormRules = {
    username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
    password: [{ required: true, message: '请输入初始密码', trigger: 'blur' }],
    roleId: [{ required: true, message: '请选择角色', trigger: 'change' }]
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
      apiFn: fetchAdminUserPage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'username',
          label: '用户名',
          minWidth: 140,
          formatter: (row: AdminUserItem) =>
            h('div', [
              h('span', { class: 'admin-name' }, row.username || '--'),
              h('div', { class: 'admin-sub' }, row.displayName || `#${row.id}`)
            ])
        },
        {
          prop: 'roleName',
          label: '角色',
          width: 140,
          formatter: (row: AdminUserItem) => {
            const isSystem = row.roleKey === 'super_admin' || row.roleKey === 'admin'
            return h(ElTag, { type: isSystem ? 'primary' : 'info' }, () => row.roleName || row.roleKey || '--')
          }
        },
        {
          prop: 'status',
          label: '状态',
          width: 90,
          formatter: (row: AdminUserItem) =>
            h(ElTag, { type: tagTypeOf(row.status, ADMIN_STATUS_MAP) }, () => ADMIN_STATUS_TEXT[row.status] || row.status)
        },
        {
          prop: 'lastLoginAt',
          label: '最后登录',
          width: 160,
          formatter: (row: AdminUserItem) => formatTime(row.lastLoginAt)
        },
        {
          prop: 'createdAt',
          label: '创建时间',
          width: 160,
          formatter: (row: AdminUserItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: AdminUserItem) =>
            h('div', [
              h(ElButton, { size: 'small', link: true, type: 'primary', onClick: () => showDialog('edit', row) }, () => '编辑'),
              h(ElButton, { size: 'small', link: true, type: 'danger', onClick: () => deleteAdmin(row) }, () => '删除')
            ])
        }
      ]
    }
  })

  const handleSearch = (params: Record<string, any>) => {
    replaceSearchParams(params)
    getData()
  }

  const showDialog = (type: 'add' | 'edit', row?: AdminUserItem) => {
    dialogType.value = type
    currentId.value = row?.id ?? null
    Object.assign(formData, {
      username: row?.username || '',
      password: '',
      displayName: row?.displayName || '',
      roleId: row?.roleId ?? undefined,
      status: row?.status || 'active'
    })
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const deleteAdmin = async (row: AdminUserItem) => {
    await ElMessageBox.confirm(`确定删除管理员「${row.username}」吗？`, '删除管理员', { type: 'warning' })
    await fetchDeleteAdminUser(row.id)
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
          const params: Api.AdminUser.CreateParams = {
            username: formData.username,
            password: formData.password,
            displayName: formData.displayName,
            roleId: formData.roleId,
            status: formData.status
          }
          await fetchCreateAdminUser(params)
        } else if (currentId.value) {
          const params: Api.AdminUser.UpdateParams = {
            displayName: formData.displayName,
            roleId: formData.roleId,
            status: formData.status
          }
          if (formData.password) params.password = formData.password
          await fetchUpdateAdminUser(currentId.value, params)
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
    loadRoles()
  })
</script>

<style lang="scss" scoped>
  .admin-name {
    font-weight: 500;
  }
  .admin-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }
</style>
