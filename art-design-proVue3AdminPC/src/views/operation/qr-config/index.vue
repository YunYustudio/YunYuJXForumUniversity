<template>
  <div class="art-full-height">
    <ElCard>
      <ElAlert class="mb-4" type="info" show-icon title="启用配置后，小程序“我的”页面将在资料卡片下显示加群按钮；停用或无匹配配置时自动隐藏。" />
      <ElButton type="primary" @click="openDialog()">新增二维码配置</ElButton>
      <ElTable class="mt-4" :data="rows" v-loading="loading">
        <ElTableColumn label="适用类型"><template #default="{ row }">{{ typeLabel(row.qrType) }}</template></ElTableColumn>
        <ElTableColumn prop="name" label="群/客服名称" min-width="180" />
        <ElTableColumn label="二维码" width="100"><template #default="{ row }"><ElImage class="qr-thumb" :src="row.qrImageUrl" :preview-src-list="[row.qrImageUrl]" preview-teleported /></template></ElTableColumn>
        <ElTableColumn label="学校"><template #default="{ row }">{{ schoolNameOf(row.schoolId) }}</template></ElTableColumn><ElTableColumn label="校区"><template #default="{ row }">{{ campusNameOf(row.campusId) }}</template></ElTableColumn>
        <ElTableColumn label="状态"><template #default="{ row }"><ElTag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '启用' : '停用' }}</ElTag></template></ElTableColumn>
        <ElTableColumn label="操作" width="140"><template #default="{ row }"><ElButton link type="primary" @click="openDialog(row)">编辑</ElButton><ElButton link type="danger" @click="remove(row)">删除</ElButton></template></ElTableColumn>
      </ElTable>
    </ElCard>

    <ElDialog v-model="visible" :title="editing ? '编辑二维码配置' : '新增二维码配置'" width="620px" align-center>
      <ElForm ref="formRef" :model="form" :rules="rules" label-width="110px">
        <ElFormItem label="适用类型" prop="qrType"><ElSelect v-model="form.qrType" class="w-full"><ElOption label="论坛通知群" value="forum_group" /><ElOption label="平台客服" value="customer_service" /></ElSelect></ElFormItem>
        <ElFormItem label="名称" prop="name"><ElInput v-model="form.name" maxlength="64" show-word-limit placeholder="例如：南昌大学论坛通知群" /></ElFormItem>
        <ElFormItem label="二维码图片" prop="qrImageUrl">
          <ElUpload :auto-upload="false" :show-file-list="false" accept="image/*" :on-change="onImageChange">
            <div v-if="form.qrImageUrl" class="qr-uploader"><ElImage :src="form.qrImageUrl" class="qr-uploader__img" fit="contain" /><div class="qr-uploader__overlay">点击替换</div></div>
            <div v-else class="qr-uploader qr-uploader--empty" v-loading="uploading"><ElIcon><Plus /></ElIcon><span>上传二维码</span></div>
          </ElUpload>
          <ElButton v-if="form.qrImageUrl" link type="danger" @click="form.qrImageUrl = ''">移除图片</ElButton>
        </ElFormItem>
        <ElFormItem label="学校"><ElSelect v-model="form.schoolId" clearable filterable placeholder="选择学校（客服类型可留空）" class="w-full" @change="form.campusId = null"><ElOption v-for="s in schoolOptions" :key="s.id" :label="s.name" :value="s.id" /></ElSelect></ElFormItem>
        <ElFormItem label="校区"><ElSelect v-model="form.campusId" clearable filterable placeholder="选择校区（留空表示全校）" class="w-full"><ElOption v-for="c in campusOptions" :key="c.id" :label="c.name" :value="c.id" /></ElSelect></ElFormItem>
        <ElFormItem label="引导文案"><ElInput v-model="form.description" type="textarea" maxlength="256" show-word-limit placeholder="扫码加入，第一时间获取通知" /></ElFormItem>
        <ElFormItem label="排序"><ElInputNumber v-model="form.sort" :min="0" :max="9999" /></ElFormItem>
        <ElFormItem label="是否启用"><ElSwitch v-model="form.enabled" inline-prompt active-text="启用" inactive-text="停用" /></ElFormItem>
      </ElForm>
      <template #footer><ElButton @click="visible = false">取消</ElButton><ElButton type="primary" :loading="submitting" @click="submit">保存并展示</ElButton></template>
    </ElDialog>
  </div>
</template>

<script setup lang="ts">
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import request from '@/utils/http'
import { fetchQrConfigPage, fetchCreateQrConfig, fetchUpdateQrConfig, fetchDeleteQrConfig } from '@/api/admin/qr-config'
import { fetchSchoolTree } from '@/api/admin/school'
const rows = ref<Api.QrConfig.Item[]>([]), loading = ref(false), visible = ref(false), uploading = ref(false), submitting = ref(false)
const editing = ref<number>(); const formRef = ref<FormInstance>()
const defaults = { qrType: 'forum_group', name: '', qrImageUrl: '', description: '', schoolId: null, campusId: null, sort: 0, enabled: true }
const form = reactive<Api.QrConfig.SaveParams>({ ...defaults })
const rules: FormRules = { qrType: [{ required: true, message: '请选择适用类型' }], name: [{ required: true, message: '请输入名称' }], qrImageUrl: [{ required: true, message: '请上传二维码图片' }] }
const typeLabel = (type: string) => ({ forum_group: '论坛通知群', customer_service: '平台客服' }[type] || '其他二维码')
const schoolOptions = ref<{ id: number; name: string; campuses: { id: number; name: string }[] }[]>([])
const loadSchools = async () => { try { const list = await fetchSchoolTree(); schoolOptions.value = (list || []).map((s) => ({ id: s.id, name: s.name, campuses: (s.campuses || []).map((c) => ({ id: c.id, name: c.name })) })) } catch { schoolOptions.value = [] } }
const campusOptions = computed(() => { const school = schoolOptions.value.find((s) => s.id === form.schoolId); return school?.campuses || [] })
const schoolNameOf = (id?: number | null) => schoolOptions.value.find((s) => s.id === id)?.name || (id ? `#${id}` : '—')
const campusNameOf = (id?: number | null) => { for (const s of schoolOptions.value) { const c = s.campuses.find((c) => c.id === id); if (c) return c.name } return id ? `#${id}` : '—' }
async function load() { loading.value = true; try { const result = await fetchQrConfigPage({ page: 1, size: 20 }); rows.value = result.list || [] } finally { loading.value = false } }
function openDialog(row?: Api.QrConfig.Item) { editing.value = row?.id; Object.assign(form, defaults, row || {}); visible.value = true; nextTick(() => formRef.value?.clearValidate()) }
async function onImageChange(file: UploadFile) { const raw = file.raw; if (!raw) return; if (!raw.type.startsWith('image/')) return ElMessage.error('只能上传图片文件'); if (raw.size > 5 * 1024 * 1024) return ElMessage.error('图片大小不能超过 5MB'); const data = new FormData(); data.append('file', raw); uploading.value = true; try { const result = await request.post<{ url: string }>({ url: '/upload/image', data, showErrorMessage: false }); form.qrImageUrl = result.url; ElMessage.success('二维码上传成功'); formRef.value?.validateField('qrImageUrl') } catch { ElMessage.error('二维码上传失败') } finally { uploading.value = false } }
async function submit() { if (!formRef.value) return; await formRef.value.validate(); submitting.value = true; try { editing.value ? await fetchUpdateQrConfig(editing.value, form) : await fetchCreateQrConfig(form); visible.value = false; await load() } finally { submitting.value = false } }
async function remove(row: Api.QrConfig.Item) { await fetchDeleteQrConfig(row.id); await load() }
load()
loadSchools()
</script>

<style scoped lang="scss">
.qr-thumb { width: 48px; height: 48px; }
.qr-uploader { position: relative; width: 180px; height: 180px; display: flex; align-items: center; justify-content: center; overflow: hidden; border: 1px dashed var(--el-border-color); border-radius: 6px; cursor: pointer; }
.qr-uploader--empty { flex-direction: column; gap: 8px; color: var(--el-text-color-secondary); }
.qr-uploader__img { width: 100%; height: 100%; }
.qr-uploader__overlay { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; color: #fff; background: rgba(0,0,0,.45); opacity: 0; transition: opacity .2s; }
.qr-uploader:hover .qr-uploader__overlay { opacity: 1; }
</style>
