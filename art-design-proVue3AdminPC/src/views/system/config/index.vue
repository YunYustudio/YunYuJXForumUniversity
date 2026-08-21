<template>
  <div class="system-config-page">
    <ElCard class="art-table-card">
      <template #header>
        <div class="config-header">
          <span class="config-title">系统配置</span>
          <ElButton type="primary" :loading="submitting" @click="handleSubmit" v-ripple>保存配置</ElButton>
        </div>
      </template>

      <ElForm
        ref="formRef"
        :model="formData"
        :rules="rules"
        label-width="160px"
        class="config-form"
        v-loading="loading"
      >
        <ElDivider content-position="left">小程序品牌</ElDivider>
        <ElFormItem label="品牌名称" prop="brandName">
          <ElInput v-model="formData.brandName" placeholder="如 蕴宇校园" maxlength="128" style="width: 480px" />
          <span class="tip">展示在小程序端的品牌名称</span>
        </ElFormItem>
        <ElFormItem label="Logo 图标" prop="logoUrl">
          <div class="logo-upload">
            <ElUpload
              :action="uploadImageUrl"
              :show-file-list="false"
              :auto-upload="false"
              :on-change="onLogoChange"
              class="logo-uploader"
            >
              <img v-if="formData.logoUrl" :src="formData.logoUrl" class="logo-img" alt="Logo" />
              <div v-else class="logo-placeholder">
                <ElIcon class="logo-uploader-icon"><Plus /></ElIcon>
                <div class="logo-tip">点击上传 Logo</div>
              </div>
            </ElUpload>
            <ElButton
              v-if="formData.logoUrl"
              text
              type="danger"
              :icon="Delete"
              class="logo-remove"
              @click="removeLogo"
            >
              移除
            </ElButton>
          </div>
          <span class="tip">点击上传小程序 Logo 图片，可拖动裁剪为正方形，保存后用于小程序端品牌展示</span>
        </ElFormItem>
        <LogoCropperModal v-model:show="logoCropShow" :src="logoCropSrc" @confirm="onLogoCropped" @cancel="onLogoCancel" />

        <ElDivider content-position="left">存储配置</ElDivider>
        <ElFormItem label="存储类型" prop="storageType">
          <ElSelect v-model="formData.storageType" style="width: 320px">
            <ElOption label="本地存储" value="local" />
            <ElOption label="腾讯云 COS" value="cos" />
          </ElSelect>
          <span class="tip">本地存储与 COS 二选一，切换后图片上传即生效</span>
        </ElFormItem>
        <template v-if="formData.storageType === 'local'">
          <ElFormItem label="本地存储路径" prop="localPath">
            <ElInput v-model="formData.localPath" placeholder="如 /data/uploads" maxlength="255" style="width: 480px" />
          </ElFormItem>
        </template>
        <template v-else>
          <ElFormItem label="COS Bucket" prop="cosBucket">
            <ElInput v-model="formData.cosBucket" placeholder="请输入 COS Bucket" maxlength="128" style="width: 480px" />
          </ElFormItem>
          <ElFormItem label="COS Region" prop="cosRegion">
            <ElInput v-model="formData.cosRegion" placeholder="如 ap-guangzhou" maxlength="64" style="width: 480px" />
          </ElFormItem>
          <ElFormItem label="COS 访问域名" prop="cosDomain">
            <ElInput
              v-model="formData.cosDomain"
              placeholder="如 https://xxx.cos.ap-guangzhou.myqcloud.com"
              maxlength="255"
              style="width: 480px"
            />
          </ElFormItem>
          <ElFormItem label="COS SecretId" prop="cosSecretId">
            <ElInput
              v-model="formData.cosSecretId"
              type="password"
              show-password
              :placeholder="cosSecretConfigured ? '已配置（留空则保持不变）' : '请输入 COS 访问密钥 SecretId'"
              maxlength="128"
              autocomplete="new-password"
              style="width: 480px"
            />
          </ElFormItem>
          <ElFormItem label="COS SecretKey" prop="cosSecretKey">
            <ElInput
              v-model="formData.cosSecretKey"
              type="password"
              show-password
              :placeholder="cosSecretConfigured ? '已配置（留空则保持不变）' : '请输入 COS 访问密钥 SecretKey'"
              maxlength="256"
              autocomplete="new-password"
              style="width: 480px"
            />
          </ElFormItem>
          <ElFormItem>
            <span class="tip-warn">COS 凭据为密钥类信息，保存后不回显明文；留空保存不覆盖已配置的密钥。</span>
          </ElFormItem>
        </template>

        <ElDivider content-position="left">微信支付</ElDivider>
        <div class="section-note">
          支付凭据保存后使用 AES-256-GCM 加密入库，页面仅显示配置状态。留空保存不会覆盖已有密钥。
        </div>
        <ElFormItem label="小程序 AppID" prop="appId">
          <ElInput v-model="formData.appId" placeholder="wx 开头的小程序 AppID" maxlength="64" />
        </ElFormItem>
        <ElFormItem label="小程序 AppSecret" prop="appSecret">
          <ElInput
            v-model="formData.appSecret"
            type="password"
            show-password
            autocomplete="new-password"
            :placeholder="secretPlaceholder(appSecretConfigured, '请输入小程序 AppSecret')"
          />
        </ElFormItem>
        <ElFormItem label="微信支付商户号" prop="payMchId">
          <ElInput v-model="formData.payMchId" placeholder="请输入 mchid" maxlength="32" />
        </ElFormItem>
        <ElFormItem label="商户证书序列号" prop="payCertId">
          <ElInput v-model="formData.payCertId" placeholder="请输入商户 API 证书序列号" maxlength="128" />
        </ElFormItem>
        <ElFormItem label="APIv3 密钥" prop="payApiV3Key">
          <ElInput
            v-model="formData.payApiV3Key"
            type="password"
            show-password
            autocomplete="new-password"
            maxlength="32"
            :placeholder="secretPlaceholder(payApiV3KeyConfigured, '请输入 32 位 APIv3 密钥')"
          />
        </ElFormItem>
        <ElFormItem label="商户 API 私钥" prop="payPrivateKey">
          <ElInput
            v-model="formData.payPrivateKey"
            type="textarea"
            :rows="6"
            autocomplete="new-password"
            resize="vertical"
            :placeholder="secretPlaceholder(payPrivateKeyConfigured, '粘贴 apiclient_key.pem 完整内容')"
          />
        </ElFormItem>
        <ElFormItem label="商户 API 公钥" prop="payPublicKey">
          <ElInput
            v-model="formData.payPublicKey"
            type="textarea"
            :rows="5"
            autocomplete="new-password"
            resize="vertical"
            :placeholder="secretPlaceholder(payPublicKeyConfigured, '可选：粘贴商户 API 公钥 PEM 内容')"
          />
        </ElFormItem>
        <ElFormItem label="支付回调基址" prop="payNotifyUrl">
          <ElInput v-model="formData.payNotifyUrl" placeholder="https://pay.example.com" maxlength="255" />
          <span class="tip">只填 HTTPS 域名基址，支付、退款和转账路径由后端自动拼接</span>
        </ElFormItem>
        <ElFormItem label="退款回调地址" prop="payRefundNotifyUrl">
          <ElInput
            v-model="formData.payRefundNotifyUrl"
            placeholder="https://pay.example.com/wechatapi/payment/notify/refund"
            maxlength="255"
          />
          <span class="tip">填写完整 HTTPS 地址；留空时使用支付回调基址自动拼接默认退款路径</span>
        </ElFormItem>

        <ElDivider content-position="left">图片处理</ElDivider>
        <ElFormItem label="上传压缩" prop="imageCompressEnabled">
          <ElSwitch v-model="formData.imageCompressEnabled" />
          <span class="tip">上传图片时自动压缩，降低存储与流量开销</span>
        </ElFormItem>
        <ElFormItem v-if="formData.imageCompressEnabled" label="压缩质量" prop="imageCompressQuality">
          <ElInputNumber
            v-model="formData.imageCompressQuality"
            :min="1"
            :max="100"
            :precision="0"
            style="width: 200px"
          />
          <span class="tip">1-100，数值越小压缩越狠</span>
        </ElFormItem>

        <ElDivider content-position="left">跑腿业务</ElDivider>
        <ElFormItem label="平台手续费" prop="errandCommissionEnabled">
          <ElSwitch v-model="formData.errandCommissionEnabled" />
          <span class="tip">开启后发布跑腿按「佣金比例」收取平台服务费</span>
        </ElFormItem>
        <ElFormItem
          v-if="formData.errandCommissionEnabled"
          label="佣金比例 (%)"
          prop="errandCommissionRate"
        >
          <ElInputNumber
            v-model="formData.errandCommissionRate"
            :min="0"
            :max="100"
            :precision="0"
            :step="1"
            style="width: 200px"
          />
          <span class="tip">按订单价格比例收取，默认 5，设为 0 即不收费</span>
        </ElFormItem>
        <ElFormItem label="券免手续费" prop="errandCouponWaiverEnabled">
          <ElSwitch v-model="formData.errandCouponWaiverEnabled" />
          <span class="tip">开启后持券发布跑腿可免平台手续费（安全敏感，谨慎开启）</span>
        </ElFormItem>

        <ElDivider content-position="left">内容安全</ElDivider>
        <ElFormItem label="文本检测" prop="ugcTextCheckEnabled">
          <ElSwitch v-model="formData.ugcTextCheckEnabled" />
          <span class="tip">开启后帖子/评论等文本提交时经微信 msgSecCheck 检测，违规内容将被拦截；关闭时仅本地关键词过滤兜底</span>
        </ElFormItem>
        <ElFormItem label="图片检测" prop="ugcImageCheckEnabled">
          <ElSwitch v-model="formData.ugcImageCheckEnabled" />
          <span class="tip">开启后图片上传经微信 imgSecCheck 检测，违规图片将被拦截；关闭时跳过微信图片检测</span>
        </ElFormItem>

        <ElDivider content-position="left">维护模式</ElDivider>
        <ElFormItem label="维护模式" prop="maintenanceStatus">
          <ElSwitch v-model="formData.maintenanceStatus" />
          <span class="tip">开启后小程序端进入维护提示页</span>
        </ElFormItem>
        <ElFormItem v-if="formData.maintenanceStatus" label="维护公告" prop="maintenanceNotice">
          <ElInput
            v-model="formData.maintenanceNotice"
            type="textarea"
            :rows="3"
            placeholder="请输入维护公告内容"
            maxlength="500"
            style="width: 480px"
          />
        </ElFormItem>
      </ElForm>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { onMounted, reactive, ref } from 'vue'
  import { ElMessage, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
  import { Plus, Delete } from '@element-plus/icons-vue'
  import request from '@/utils/http'
  import { fetchConfig, fetchUpdateConfig } from '@/api/admin/config'
  import LogoCropperModal from '@/components/common/logo-cropper-modal.vue'

  defineOptions({ name: 'SystemConfig' })

  const submitting = ref(false)
  const loading = ref(false)
  const formRef = ref<FormInstance>()
  const cosSecretConfigured = ref(false)
  const appSecretConfigured = ref(false)
  const payPrivateKeyConfigured = ref(false)
  const payPublicKeyConfigured = ref(false)
  const payApiV3KeyConfigured = ref(false)

  const uploadImageUrl = `${import.meta.env.VITE_API_URL}/upload/image`
  const MAX_LOGO_SIZE = 2 // MB

  const logoCropShow = ref(false)
  const logoCropSrc = ref('')

  interface UploadResult {
    url: string
    path: string
    name: string
    size: number
  }

  // 选中文件后不直接上传：读取为 data URL 打开裁剪弹窗，裁剪确认后再走统一上传
  const onLogoChange = (file: UploadFile) => {
    const raw = file.raw
    if (!raw) return
    const isImage = raw.type.startsWith('image/')
    const isLt2M = raw.size / 1024 / 1024 < MAX_LOGO_SIZE
    if (!isImage) {
      ElMessage.error('只能上传图片文件')
      return
    }
    if (!isLt2M) {
      ElMessage.error(`图片大小不能超过 ${MAX_LOGO_SIZE}MB`)
      return
    }
    const reader = new FileReader()
    reader.onload = () => {
      logoCropSrc.value = reader.result as string
      logoCropShow.value = true
    }
    reader.readAsDataURL(raw)
  }

  // 裁剪确认：把标准正方形 Blob 上传到统一文件接口，回填 logoUrl
  const onLogoCropped = async (blob: Blob) => {
    try {
      const fd = new FormData()
      fd.append('file', blob, 'logo.png')
      const result = await request.post<UploadResult>({
        url: '/upload/image',
        data: fd,
        showErrorMessage: false
      })
      if (!result?.url) throw new Error('上传失败')
      formData.logoUrl = result.url
      logoCropShow.value = false
      ElMessage.success('Logo 上传成功')
    } catch (error) {
      console.error('Logo 上传失败:', error)
      ElMessage.error('Logo 上传失败')
    }
  }

  const onLogoCancel = () => {
    logoCropShow.value = false
  }

  const removeLogo = () => {
    formData.logoUrl = ''
  }

  const formData = reactive<Api.Config.UpdateParams>({
    storageType: 'local',
    localPath: '',
    cosBucket: '',
    cosRegion: '',
    cosDomain: '',
    appId: '',
    appSecret: '',
    payMchId: '',
    payPrivateKey: '',
    payPublicKey: '',
    payCertId: '',
    payApiV3Key: '',
    payNotifyUrl: '',
    payRefundNotifyUrl: '',
    imageCompressEnabled: true,
    imageCompressQuality: 80,
    errandCommissionEnabled: true,
    errandCommissionRate: 5,
    errandCouponWaiverEnabled: false,
    ugcTextCheckEnabled: true,
    ugcImageCheckEnabled: true,
    maintenanceStatus: false,
    maintenanceNotice: '',
    brandName: '',
    logoUrl: ''
  })

  const rules: FormRules = {
    storageType: [{ required: true, message: '请选择存储类型', trigger: 'change' }],
    imageCompressQuality: [{ required: true, message: '请输入压缩质量', trigger: 'blur' }],
    errandCommissionRate: [{ required: true, message: '请输入佣金比例', trigger: 'blur' }],
    payApiV3Key: [
      {
        validator: (_rule, value, callback) =>
          !value || value.length === 32 ? callback() : callback(new Error('APIv3 密钥必须为 32 个字符')),
        trigger: 'blur'
      }
    ],
    payNotifyUrl: [
      {
        validator: (_rule, value, callback) =>
          !value || /^https:\/\/[^\s/$.?#].[^\s]*$/i.test(value)
            ? callback()
            : callback(new Error('请输入有效的 HTTPS 地址')),
        trigger: 'blur'
      }
    ],
    payRefundNotifyUrl: [
      {
        validator: (_rule, value, callback) =>
          !value || /^https:\/\/[^\s/$.?#].[^\s]*$/i.test(value)
            ? callback()
            : callback(new Error('请输入有效的 HTTPS 退款回调地址')),
        trigger: 'blur'
      }
    ]
  }

  const secretPlaceholder = (configured: boolean, emptyText: string) =>
    configured ? '已配置（留空则保持不变）' : emptyText

  const loadConfig = async () => {
    if (loading.value) return
    loading.value = true
    try {
      const data = await fetchConfig()
      if (!data) return
      Object.assign(formData, {
        storageType: data.storageType ?? formData.storageType,
        localPath: data.localPath ?? '',
        cosBucket: data.cosBucket ?? '',
        cosRegion: data.cosRegion ?? '',
        cosDomain: data.cosDomain ?? '',
        appId: data.appId ?? '',
        appSecret: '',
        payMchId: data.payMchId ?? '',
        payPrivateKey: '',
        payPublicKey: '',
        payCertId: data.payCertId ?? '',
        payApiV3Key: '',
        payNotifyUrl: data.payNotifyUrl ?? '',
        payRefundNotifyUrl: data.payRefundNotifyUrl ?? '',
        imageCompressEnabled: data.imageCompressEnabled ?? true,
        imageCompressQuality: data.imageCompressQuality ?? 80,
        errandCommissionEnabled: data.errandCommissionEnabled ?? true,
        errandCommissionRate: data.errandCommissionRate ?? 5,
        errandCouponWaiverEnabled: data.errandCouponWaiverEnabled ?? false,
        ugcTextCheckEnabled: data.ugcTextCheckEnabled ?? true,
        ugcImageCheckEnabled: data.ugcImageCheckEnabled ?? true,
        maintenanceStatus: data.maintenanceStatus ?? false,
        maintenanceNotice: data.maintenanceNotice ?? '',
        brandName: data.brandName ?? '',
        logoUrl: data.logoUrl ?? ''
      })
      cosSecretConfigured.value = data.cosSecretConfigured ?? false
      appSecretConfigured.value = data.appSecretConfigured ?? false
      payPrivateKeyConfigured.value = data.payPrivateKeyConfigured ?? false
      payPublicKeyConfigured.value = data.payPublicKeyConfigured ?? false
      payApiV3KeyConfigured.value = data.payApiV3KeyConfigured ?? false
    } finally {
      loading.value = false
    }
  }

  const handleSubmit = async () => {
    if (!formRef.value) return
    await formRef.value.validate(async (valid) => {
      if (!valid) return
      submitting.value = true
      try {
        const payload = { ...formData }
        // 密钥留空 = 不修改，避免把已配置的 COS 密钥冲成空
        if (!payload.cosSecretId) payload.cosSecretId = undefined
        if (!payload.cosSecretKey) payload.cosSecretKey = undefined
        if (!payload.appSecret) payload.appSecret = undefined
        if (!payload.payPrivateKey) payload.payPrivateKey = undefined
        if (!payload.payPublicKey) payload.payPublicKey = undefined
        if (!payload.payApiV3Key) payload.payApiV3Key = undefined
        await fetchUpdateConfig(payload)
        ElMessage.success('配置已保存')
        // 保存成功后重新回显密钥状态
        await loadConfig()
      } finally {
        submitting.value = false
      }
    })
  }

  onMounted(loadConfig)
</script>

<style lang="scss" scoped>
  .config-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }
  .config-title {
    font-size: 16px;
    font-weight: 600;
    color: var(--el-text-color-primary);
  }
  .config-form {
    max-width: 920px;
  }
  .config-form :deep(.el-input),
  .config-form :deep(.el-textarea) {
    width: min(100%, 560px);
  }
  .section-note {
    max-width: 720px;
    margin: -2px 0 18px 160px;
    color: var(--el-text-color-secondary);
    font-size: 13px;
    line-height: 1.6;
  }
  .tip {
    margin-left: 12px;
    color: var(--el-text-color-secondary);
    font-size: 12px;
  }
  .tip-warn {
    color: var(--el-color-warning);
    font-size: 12px;
  }
  .logo-upload {
    display: flex;
    align-items: center;
    gap: 12px;
  }
  .logo-uploader {
    border: 1px dashed var(--el-border-color);
    border-radius: 8px;
    cursor: pointer;
    overflow: hidden;
    transition: var(--el-transition-border);
    &:hover {
      border-color: var(--el-color-primary);
    }
  }
  .logo-img {
    display: block;
    width: 96px;
    height: 96px;
    object-fit: contain;
  }
  .logo-placeholder {
    width: 96px;
    height: 96px;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: var(--el-text-color-secondary);
  }
  .logo-uploader-icon {
    font-size: 22px;
  }
  .logo-tip {
    margin-top: 4px;
    font-size: 12px;
  }
  .logo-remove {
    margin-left: 4px;
  }
  @media (max-width: 768px) {
    .config-form :deep(.el-form-item) {
      display: block;
    }
    .section-note {
      margin-left: 0;
    }
  }
</style>
