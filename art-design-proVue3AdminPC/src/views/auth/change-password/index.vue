<!-- 强制修改初始密码页面 -->
<template>
  <div class="flex w-full h-screen">
    <LoginLeftView />

    <div class="relative flex-1">
      <AuthTopBar />

      <div class="auth-right-wrap">
        <div class="form">
          <h3 class="title">{{ $t('changePassword.title') }}</h3>
          <p class="sub-title">{{ $t('changePassword.subTitle') }}</p>
          <ElForm
            ref="formRef"
            :model="formData"
            :rules="rules"
            :key="formKey"
            @keyup.enter="handleSubmit"
            style="margin-top: 25px"
          >
            <ElFormItem prop="oldPassword">
              <ElInput
                class="custom-height"
                :placeholder="$t('changePassword.placeholder.oldPassword')"
                v-model.trim="formData.oldPassword"
                type="password"
                autocomplete="off"
                show-password
              />
            </ElFormItem>

            <ElFormItem prop="newPassword">
              <ElInput
                class="custom-height"
                :placeholder="$t('changePassword.placeholder.newPassword')"
                v-model.trim="formData.newPassword"
                type="password"
                autocomplete="off"
                show-password
              />
            </ElFormItem>

            <ElFormItem prop="confirmPassword">
              <ElInput
                class="custom-height"
                :placeholder="$t('changePassword.placeholder.confirmPassword')"
                v-model.trim="formData.confirmPassword"
                type="password"
                autocomplete="off"
                show-password
              />
            </ElFormItem>

            <div style="margin-top: 30px">
              <ElButton
                class="w-full custom-height"
                type="primary"
                @click="handleSubmit"
                :loading="loading"
                v-ripple
              >
                {{ $t('changePassword.btnText') }}
              </ElButton>
            </div>
          </ElForm>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
  import { useI18n } from 'vue-i18n'
  import type { FormInstance, FormRules } from 'element-plus'
  import { useUserStore } from '@/store/modules/user'
  import { fetchChangePassword, fetchLogin } from '@/api/auth'

  defineOptions({ name: 'ChangePassword' })

  interface ChangePasswordForm {
    oldPassword: string
    newPassword: string
    confirmPassword: string
  }

  const PASSWORD_MIN_LENGTH = 6
  const PASSWORD_MAX_LENGTH = 64

  const { t, locale } = useI18n()
  const router = useRouter()
  const userStore = useUserStore()
  const formRef = ref<FormInstance>()

  const loading = ref(false)
  const formKey = ref(0)

  // 监听语言切换，重置表单
  watch(locale, () => {
    formKey.value++
  })

  const formData = reactive<ChangePasswordForm>({
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  })

  /**
   * 验证新密码
   * 新密码输入后，如果确认密码已填写，则触发确认密码的重新验证
   */
  const validateNewPassword = (_rule: any, value: string, callback: (error?: Error) => void) => {
    if (!value) {
      callback(new Error(t('changePassword.rule.newPasswordRequired')))
      return
    }
    if (formData.confirmPassword) {
      formRef.value?.validateField('confirmPassword')
    }
    callback()
  }

  /**
   * 验证确认密码
   * 检查确认密码是否与新密码一致
   */
  const validateConfirmPassword = (
    _rule: any,
    value: string,
    callback: (error?: Error) => void
  ) => {
    if (!value) {
      callback(new Error(t('changePassword.rule.confirmPasswordRequired')))
      return
    }
    if (value !== formData.newPassword) {
      callback(new Error(t('changePassword.rule.passwordMismatch')))
      return
    }
    callback()
  }

  const rules = computed<FormRules<ChangePasswordForm>>(() => ({
    oldPassword: [
      { required: true, message: t('changePassword.rule.oldPasswordRequired'), trigger: 'blur' }
    ],
    newPassword: [
      { required: true, validator: validateNewPassword, trigger: 'blur' },
      {
        min: PASSWORD_MIN_LENGTH,
        max: PASSWORD_MAX_LENGTH,
        message: t('changePassword.rule.passwordLength'),
        trigger: 'blur'
      }
    ],
    confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }]
  }))

  // 未登录直接访问改密页时，回到登录页
  onMounted(() => {
    if (!userStore.isLogin || !userStore.accessToken) {
      router.replace({ name: 'Login' })
    }
  })

  /**
   * 提交修改密码
   * 改密成功后用新密码重新登录，换取不含强制改密标记的新 token
   */
  const handleSubmit = async () => {
    if (!formRef.value) return

    try {
      const valid = await formRef.value.validate()
      if (!valid) return

      loading.value = true
      const { oldPassword, newPassword } = formData
      await fetchChangePassword({ oldPassword, newPassword })

      const username = userStore.getUserInfo.userName
      if (!username) {
        router.replace({ name: 'Login' })
        return
      }

      const data = await fetchLogin({ username, password: newPassword })
      if (!data.token) {
        throw new Error('Login failed - no token received')
      }

      userStore.setToken(data.token)
      userStore.setLoginStatus(true)
      userStore.setUserInfo(data)
      ElMessage.success(t('changePassword.success'))
      router.push('/')
    } finally {
      loading.value = false
    }
  }
</script>

<style scoped>
  @import '../login/style.css';
</style>
