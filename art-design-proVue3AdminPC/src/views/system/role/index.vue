<template>
  <div class="system-role-page art-full-height">
    <ArtSearchBar
      v-model="searchForm"
      :items="formItems"
      @search="handleSearch"
      @reset="resetSearchParams"
    />

    <ElCard class="art-table-card">
      <ArtTableHeader v-model:columns="columnChecks" :loading="loading" @refresh="refreshData">
        <template #left>
          <ElSpace wrap>
            <ElButton type="primary" @click="showDialog('add')" v-ripple>新增角色</ElButton>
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

    <!-- 角色编辑弹窗 -->
    <ElDialog
      v-model="dialogVisible"
      :title="dialogType === 'add' ? '新增角色' : '编辑角色'"
      width="680px"
      align-center
    >
      <ElForm ref="formRef" :model="formData" :rules="rules" label-width="100px">
        <ElFormItem label="角色编码" prop="roleKey">
          <ElInput
            v-model="formData.roleKey"
            placeholder="如 operator / auditor"
            maxlength="32"
            :disabled="isEdit && isSystemRole"
          />
        </ElFormItem>
        <ElFormItem label="角色名称" prop="roleName">
          <ElInput v-model="formData.roleName" placeholder="请输入角色名称" maxlength="64" />
        </ElFormItem>
        <ElFormItem label="角色描述" prop="description">
          <ElInput
            v-model="formData.description"
            type="textarea"
            :rows="2"
            placeholder="请输入角色描述"
            maxlength="255"
          />
        </ElFormItem>
        <ElFormItem label="权限标识" prop="permissions">
          <ElSelect
            v-model="formData.permissions"
            multiple
            filterable
            collapse-tags
            collapse-tags-tooltip
            :max-collapse-tags="3"
            :loading="permissionLoading"
            placeholder="请选择角色可使用的功能"
            style="width: 100%"
          >
            <ElOptionGroup v-for="group in permissionGroups" :key="group.name" :label="group.name">
              <ElOption
                v-for="permission in group.options"
                :key="permission.key"
                :label="permission.name"
                :value="permission.key"
                :disabled="!permission.assignable && !formData.permissions.includes(permission.key)"
              >
                <div class="permission-option">
                  <span class="permission-name">{{ permission.name }}</span>
                  <span class="permission-key">{{ permission.key }}</span>
                  <span class="permission-description">{{ permission.description }}</span>
                </div>
              </ElOption>
            </ElOptionGroup>
          </ElSelect>
          <div class="permission-help">按中文功能选择权限，系统将自动保存对应权限标识。</div>
        </ElFormItem>
        <ElAlert
          v-if="unknownPermissions.length"
          class="unknown-permission-alert"
          type="warning"
          :closable="false"
          show-icon
          title="该角色含有未登记的历史权限"
        >
          <template #default>
            <div>请移除以下权限后再提交：{{ unknownPermissions.join('、') }}</div>
          </template>
        </ElAlert>
        <ElFormItem label="状态" prop="status">
          <ElSelect v-model="formData.status" style="width: 100%">
            <ElOption label="启用" value="active" />
            <ElOption label="停用" value="disabled" />
          </ElSelect>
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
  import {
    ElTag,
    ElMessageBox,
    ElMessage,
    ElButton,
    type FormInstance,
    type FormRules
  } from 'element-plus'
  import { useTable } from '@/hooks/core/useTable'
  import {
    fetchRolePage,
    fetchRoleDetail,
    fetchRolePermissionOptions,
    fetchCreateRole,
    fetchUpdateRole,
    fetchDeleteRole
  } from '@/api/admin/role'
  import {
    formatTime,
    ADMIN_STATUS_MAP,
    ADMIN_STATUS_TEXT,
    tagTypeOf
  } from '@/utils/admin/formatters'

  defineOptions({ name: 'SystemRole' })

  type RoleItem = Api.Role.Item

  const permissionOptions = ref<Api.Role.PermissionOption[]>([])
  const permissionLoading = ref(false)

  const unknownPermissions = computed<string[]>(() => {
    const knownKeys = new Set(permissionOptions.value.map((item) => item.key))
    return formData.permissions.filter((key: string) => !knownKeys.has(key))
  })

  const permissionGroups = computed(() => {
    const options = [...permissionOptions.value]
    unknownPermissions.value.forEach((key: string) => {
      options.push({
        key,
        name: `未知权限（${key}）`,
        groupName: '待清理的历史权限',
        description: '该标识未在系统权限目录中登记，请取消选择',
        scope: 'api',
        assignable: false,
        unknown: true
      })
    })
    const groups = new Map<string, Api.Role.PermissionOption[]>()
    options.forEach((option) => {
      const items = groups.get(option.groupName) || []
      items.push(option)
      groups.set(option.groupName, items)
    })
    return Array.from(groups, ([name, groupOptions]) => ({ name, options: groupOptions }))
  })

  const loadPermissionOptions = async () => {
    permissionLoading.value = true
    try {
      permissionOptions.value = await fetchRolePermissionOptions()
    } catch {
      permissionOptions.value = []
      ElMessage.error('权限目录加载失败，请稍后重试')
    } finally {
      permissionLoading.value = false
    }
  }

  const searchForm = ref({
    status: undefined as string | undefined
  })

  const formItems = computed(() => [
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
  const isSystemRole = ref(false)

  const formData = reactive<Record<string, any>>({
    roleKey: '',
    roleName: '',
    description: '',
    permissions: [] as string[],
    status: 'active'
  })

  const rules: FormRules = {
    roleKey: [
      { required: true, message: '请输入角色编码', trigger: 'blur' },
      {
        pattern: /^[A-Za-z0-9_-]{1,32}$/,
        message: '仅字母/数字/下划线/中划线，最长32位',
        trigger: 'blur'
      }
    ],
    roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }]
  }

  const isEdit = computed(() => dialogType.value === 'edit')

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
      apiFn: fetchRolePage,
      apiParams: { page: 1, size: 20 },
      columnsFactory: () => [
        { type: 'index', width: 60, label: '序号' },
        {
          prop: 'roleName',
          label: '角色名称',
          minWidth: 140,
          formatter: (row: RoleItem) =>
            h('div', [
              h('span', { class: 'role-name' }, row.roleName || '--'),
              h('div', { class: 'role-sub' }, row.roleKey || `#${row.id}`)
            ])
        },
        { prop: 'description', label: '角色描述', minWidth: 180, showOverflowTooltip: true },
        {
          prop: 'permissions',
          label: '权限数',
          width: 90,
          align: 'center',
          formatter: (row: RoleItem) => row.permissions?.length ?? 0
        },
        {
          prop: 'isSystem',
          label: '系统角色',
          width: 100,
          formatter: (row: RoleItem) =>
            h(ElTag, { type: row.isSystem ? 'primary' : 'info' }, () =>
              row.isSystem ? '系统' : '自定义'
            )
        },
        {
          prop: 'status',
          label: '状态',
          width: 90,
          formatter: (row: RoleItem) =>
            h(
              ElTag,
              { type: tagTypeOf(row.status, ADMIN_STATUS_MAP) },
              () => ADMIN_STATUS_TEXT[row.status] || row.status
            )
        },
        {
          prop: 'createdAt',
          label: '创建时间',
          width: 160,
          formatter: (row: RoleItem) => formatTime(row.createdAt)
        },
        {
          prop: 'operation',
          label: '操作',
          width: 140,
          fixed: 'right',
          formatter: (row: RoleItem) =>
            h('div', [
              h(
                ElButton,
                {
                  size: 'small',
                  link: true,
                  type: 'primary',
                  onClick: () => showDialog('edit', row)
                },
                () => '编辑'
              ),
              h(
                ElButton,
                { size: 'small', link: true, type: 'danger', onClick: () => deleteRole(row) },
                () => '删除'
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

  const showDialog = async (type: 'add' | 'edit', row?: RoleItem) => {
    if (!permissionOptions.value.length) await loadPermissionOptions()
    dialogType.value = type
    currentId.value = row?.id ?? null
    isSystemRole.value = Boolean(row?.isSystem)
    Object.assign(formData, {
      roleKey: row?.roleKey || '',
      roleName: row?.roleName || '',
      description: row?.description || '',
      permissions: row?.permissions ? [...row.permissions] : [],
      status: row?.status || 'active'
    })
    if (type === 'edit' && row?.id) {
      try {
        const detail = await fetchRoleDetail(row.id)
        Object.assign(formData, {
          roleKey: detail.roleKey,
          roleName: detail.roleName,
          description: detail.description,
          permissions: detail.permissions ? [...detail.permissions] : [],
          status: detail.status
        })
      } catch {
        /* 详情加载失败时使用列表数据 */
      }
    }
    dialogVisible.value = true
    nextTick(() => formRef.value?.clearValidate())
  }

  const deleteRole = async (row: RoleItem) => {
    if (row.isSystem) {
      ElMessage.warning('系统内置角色不可删除')
      return
    }
    await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？`, '删除角色', {
      type: 'warning'
    })
    await fetchDeleteRole(row.id)
    ElMessage.success('已删除')
    refreshData()
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    if (unknownPermissions.value.length) {
      ElMessage.warning('请先移除未登记的历史权限')
      return
    }
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        if (dialogType.value === 'add') {
          const params: Api.Role.CreateParams = {
            roleKey: formData.roleKey,
            roleName: formData.roleName,
            description: formData.description,
            permissions: formData.permissions,
            status: formData.status
          }
          await fetchCreateRole(params)
        } else if (currentId.value) {
          const params: Api.Role.UpdateParams = {
            roleName: formData.roleName,
            description: formData.description,
            permissions: formData.permissions,
            status: formData.status
          }
          await fetchUpdateRole(currentId.value, params)
        }
        ElMessage.success(dialogType.value === 'add' ? '新增成功' : '更新成功')
        dialogVisible.value = false
        refreshData()
      } finally {
        submitting.value = false
      }
    })
  }

  onMounted(loadPermissionOptions)
</script>

<style lang="scss" scoped>
  .role-name {
    font-weight: 500;
  }
  .role-sub {
    font-size: 12px;
    color: var(--el-text-color-secondary);
    margin-top: 2px;
  }

  .permission-option {
    display: grid;
    grid-template-columns: minmax(120px, auto) minmax(130px, 1fr);
    column-gap: 12px;
    align-items: center;
    min-height: 48px;
    padding: 4px 0;
    line-height: 1.35;
  }
  .permission-name {
    color: var(--el-text-color-primary);
    font-weight: 500;
  }
  .permission-key {
    overflow: hidden;
    color: var(--el-text-color-secondary);
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
    font-size: 12px;
    text-overflow: ellipsis;
  }
  .permission-description {
    grid-column: 1 / -1;
    color: var(--el-text-color-regular);
    font-size: 12px;
  }
  .permission-help {
    margin-top: 6px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
    line-height: 1.5;
  }
  .unknown-permission-alert {
    margin: 0 0 18px 100px;
    width: calc(100% - 100px);
  }
</style>
