<template>
  <div class="security-test-page">
    <div class="page-heading">
      <div>
        <h2>UGC 内容安全测试</h2>
        <p>使用当前后台配置，真实调用微信文本和图片检测链路。</p>
      </div>
      <ElTag :type="securityReady ? 'success' : 'warning'" effect="light">
        {{ securityReady ? '检测开关已开启' : '检测开关未全部开启' }}
      </ElTag>
    </div>

    <ElAlert v-if="!securityReady" type="warning" :closable="false" show-icon class="state-alert">
      当前文本或图片检测开关处于关闭状态，测试会直接返回 PASS；请先到“系统配置”开启对应开关。
    </ElAlert>

    <ElCard shadow="never" class="test-card">
      <template #header>
        <div class="card-header"><span>测试参数</span><ElButton text @click="loadConfig">刷新配置</ElButton></div>
      </template>
      <ElForm label-position="top" class="test-form">
        <ElFormItem label="用户 OpenID">
          <ElInput v-model="form.openId" placeholder="填写真实小程序用户 OpenID" />
        </ElFormItem>
        <ElFormItem label="待检测文本">
          <ElInput v-model="form.content" type="textarea" :rows="4" maxlength="2500" show-word-limit />
        </ElFormItem>
        <ElFormItem>
          <ElButton type="primary" :loading="textLoading" :disabled="!form.openId || !form.content" @click="runTextTest">
            <ElIcon><DocumentChecked /></ElIcon>测试文本检测
          </ElButton>
        </ElFormItem>
      </ElForm>
    </ElCard>

    <ElCard shadow="never" class="test-card">
      <template #header><div class="card-header"><span>图片检测</span><span class="muted">支持 JPG、PNG、GIF、WEBP</span></div></template>
      <ElUpload v-model:file-list="fileList" :auto-upload="false" :limit="1" accept="image/*" :on-exceed="replaceFile">
        <ElButton><ElIcon><Upload /></ElIcon>选择测试图片</ElButton>
        <template #tip><div class="el-upload__tip">图片不会保存到业务存储，只会送入当前图片检测链路。</div></template>
      </ElUpload>
      <div class="image-actions"><ElButton type="primary" :loading="imageLoading" :disabled="!form.openId || !fileList.length" @click="runImageTest">
        <ElIcon><Upload /></ElIcon>测试图片检测
      </ElButton></div>
    </ElCard>

    <ElCard v-if="lastResult" shadow="never" class="result-card">
      <template #header><div class="card-header"><span>最近一次结果</span><ElTag :type="resultTag(lastResult.result)">{{ resultLabel(lastResult.result) }}</ElTag></div></template>
      <ElDescriptions :column="2" border>
        <ElDescriptionsItem label="检测类型">{{ lastResult.type === 'text' ? '文本检测' : '图片检测' }}</ElDescriptionsItem>
        <ElDescriptionsItem label="耗时">{{ lastResult.elapsedMs }} ms</ElDescriptionsItem>
        <ElDescriptionsItem label="完成时间" :span="2">{{ formatTime(lastResult.checkedAt) }}</ElDescriptionsItem>
      </ElDescriptions>
    </ElCard>
  </div>
</template>

<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, type UploadFile, type UploadUserFile } from 'element-plus'
  import { DocumentChecked, Upload } from '@element-plus/icons-vue'
  import { fetchConfig } from '@/api/admin/config'
  import { testContentSecurityImage, testContentSecurityText, type ContentSecurityTestResult } from '@/api/admin/content-security'

  const form = reactive({ openId: '', content: '内容安全测试文本，请勿填写真实敏感信息。' })
  const textLoading = ref(false)
  const imageLoading = ref(false)
  const fileList = ref<UploadFile[]>([])
  const lastResult = ref<ContentSecurityTestResult>()
  const switches = reactive({ text: true, image: true })
  const securityReady = computed(() => switches.text && switches.image)

  const loadConfig = async () => {
    const data = await fetchConfig()
    switches.text = data?.ugcTextCheckEnabled ?? true
    switches.image = data?.ugcImageCheckEnabled ?? true
  }

  const runTextTest = async () => {
    textLoading.value = true
    try {
      lastResult.value = await testContentSecurityText({ content: form.content, openId: form.openId })
      ElMessage.success('文本检测请求完成')
    } finally {
      textLoading.value = false
    }
  }

  const runImageTest = async () => {
    const file = fileList.value[0]?.raw
    if (!file) return
    imageLoading.value = true
    try {
      lastResult.value = await testContentSecurityImage(file, form.openId)
      ElMessage.success('图片检测请求完成')
    } finally {
      imageLoading.value = false
    }
  }

  const replaceFile = (_files: File[], files: UploadUserFile[]) => {
    fileList.value = files.slice(-1) as UploadFile[]
  }
  const resultTag = (result: string) => (result === 'pass' ? 'success' : result === 'risky' ? 'danger' : 'warning')
  const resultLabel = (result: string) => ({ pass: '通过', review: '建议复审', risky: '明确违规' })[result] ?? result
  const formatTime = (value: string) => new Date(value).toLocaleString()
  onMounted(loadConfig)
</script>

<style scoped>
  .security-test-page { max-width: 920px; margin: 0 auto; padding: 24px; }
  .page-heading, .card-header { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
  .page-heading { margin-bottom: 20px; }
  h2 { margin: 0; color: var(--el-text-color-primary); font-size: 20px; }
  p, .muted, .el-upload__tip { color: var(--el-text-color-secondary); font-size: 13px; }
  p { margin: 8px 0 0; }
  .state-alert, .test-card, .result-card { margin-bottom: 16px; }
  .test-form { max-width: 680px; }
  .image-actions { margin-top: 18px; }
  @media (max-width: 640px) { .security-test-page { padding: 16px; } .page-heading { align-items: flex-start; flex-direction: column; } }
</style>
