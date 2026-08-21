<template>
	<view class="login-page">
		<!-- 顶栏（返回 = navigateBack，兜底跳首页） -->
		<app-navbar title="登录" @back="onBack" />

		<view class="login-body">
			<!-- 品牌区 -->
			<view class="brand">
				<view class="brand-logo">
					<image class="brand-logo-image" src="/static/logo.png" mode="aspectFit" />
				</view>
				<text class="brand-title">JX蕴宇论坛</text>
				<text class="brand-subtitle">校园互助社区 · 论坛 · 跑腿</text>
				<text class="brand-tip">登录后畅享完整校园服务</text>
			</view>

			<!-- 登录卡 -->
			<view class="login-card">
				<!-- 新用户可提前填写，老用户直接登录即可，所选学校仅在首次注册时生效 -->
				<view class="school-pick" v-if="schools.length">
					<view class="school-pick-tip">
						<text>首次注册请选择学校，已注册用户可直接登录</text>
					</view>
					<picker
						mode="selector"
						:range="schoolNames"
						:value="schoolIndex"
						@change="onSchoolChange"
					>
						<view class="pick-row">
							<text class="pick-label">学校</text>
							<text class="pick-value" :class="{ 'pick-value--empty': !schoolId }">
								{{ schoolName || '请选择学校' }}
							</text>
							<text class="pick-chev">›</text>
						</view>
					</picker>
					<picker
						v-if="needCampus"
						mode="selector"
						:range="campusNames"
						:value="campusIndex"
						@change="onCampusChange"
					>
						<view class="pick-row">
							<text class="pick-label">校区</text>
							<text class="pick-value" :class="{ 'pick-value--empty': !campusId }">
								{{ campusName || '请选择校区' }}
							</text>
							<text class="pick-chev">›</text>
						</view>
					</picker>
				</view>

				<view class="agree" @click="agreed = !agreed">
					<view class="agree-box" :class="{ 'agree-box--on': agreed }">
						<image v-if="agreed" class="agree-check" :src="iconfontIcons['icon-dagou']" mode="aspectFit" />
					</view>
					<text class="agree-text">
						我已阅读并同意
						<text class="agree-link" @click.stop="onOpenAgreement('user')">《用户协议》</text>
						和
						<text class="agree-link" @click.stop="onOpenAgreement('privacy')">《隐私政策》</text>
					</text>
				</view>

				<view
					class="submit"
					:class="{ 'submit--disabled': loading }"
					@click="onLogin"
				>
					<text class="submit-text">{{ loading ? '登录中…' : '微信一键登录' }}</text>
				</view>

				<view class="skip" @click="onSkip">
					<text class="skip-text">暂不登录，先逛逛</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, computed } from 'vue'
	import { onShow } from '@dcloudio/uni-app'
	import AppNavbar from '@/components/app-navbar.vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'
	import { toastTodo } from '@/utils/toast'

	const agreed = ref(false)
	const loading = ref(false)
	const needsRegistration = ref(false)

	// 学校/校区选择：单校区只选学校；多校区必须下拉选校区
	const schools = ref([])
	const schoolId = ref('')
	const schoolName = ref('')
	const campusId = ref('')
	const campusName = ref('')

	const schoolNames = computed(() => schools.value.map((s) => s.name))
	const schoolIndex = computed(() => {
		const i = schools.value.findIndex((s) => String(s.id) === String(schoolId.value))
		return i > -1 ? i : 0
	})

	// 当前学校对象
	const curSchool = computed(() => schools.value.find((s) => String(s.id) === String(schoolId.value)))

	// 只有多校区学校才需要展示校区选择
	const needCampus = computed(() => {
		const s = curSchool.value
		return !!(s && s.campuses && s.campuses.length > 1)
	})

	const campusNames = computed(() => {
		const s = curSchool.value
		return (s && s.campuses ? s.campuses : []).map((c) => c.name)
	})
	const campusIndex = computed(() => {
		const s = curSchool.value
		const campuses = (s && s.campuses) || []
		const i = campuses.findIndex((c) => String(c.id) === String(campusId.value))
		return i > -1 ? i : 0
	})

	async function loadSchools() {
		try {
			schools.value = (await appStore.fetchSchoolTree()) || []
		} catch (e) {
			schools.value = []
		}
	}

	function onSchoolChange(e) {
		const s = schools.value[Number(e.detail.value)]
		if (!s) return
		schoolId.value = s.id
		schoolName.value = s.name
		campusId.value = ''
		campusName.value = ''
		// 学校只有一个校区：直接带出该校区，无需用户选择
		if (s.campuses && s.campuses.length === 1) {
			campusId.value = s.campuses[0].id
			campusName.value = s.campuses[0].name
		}
	}

	function onCampusChange(e) {
		const s = curSchool.value
		const campuses = (s && s.campuses) || []
		const c = campuses[Number(e.detail.value)]
		if (!c) return
		campusId.value = c.id
		campusName.value = c.name
	}

	// 登录前校验：学校必选；多校区时校区必选
	function ensureSchoolSelected() {
		if (!schoolId.value) {
			uni.showToast({ title: '请先选择学校', icon: 'none' })
			return false
		}
		if (needCampus.value && !campusId.value) {
			uni.showToast({ title: '请选择校区', icon: 'none' })
			return false
		}
		return true
	}

	function onBack() {
		uni.navigateBack({
			fail: () => uni.switchTab({ url: '/pages/index/index' })
		})
	}

	// 协议详情（占位：协议页未建，与「我的-用户协议/隐私政策」入口一致）
	function onOpenAgreement(kind) {
		toastTodo(kind === 'user' ? '用户协议' : '隐私政策')
	}

	// 微信一键登录：wx.login code → /user/login（注册即登录，后端自动建号）
	async function onLogin() {
		if (!agreed.value) {
			uni.showToast({ title: '请先同意用户协议与隐私政策', icon: 'none' })
			return
		}
		if (loading.value) return
		if (!needsRegistration.value) {
			loading.value = true
			try {
				const vo = await userStore.loginWithWxCode()
				if (!vo) {
					uni.showToast({ title: '登录失败，请重试', icon: 'none' })
					return
				}
				if (vo.newUser) {
					if (!ensureSchoolSelected()) {
						needsRegistration.value = true
						return
					}
					await userStore.switchCampus(campusId.value, schoolId.value)
					uni.showToast({ title: '注册成功', icon: 'success' })
					setTimeout(() => uni.navigateBack(), 600)
					return
				}
				uni.showToast({ title: '登录成功', icon: 'success' })
				setTimeout(() => uni.navigateBack(), 600)
			} finally {
				loading.value = false
			}
			return
		}
		if (!ensureSchoolSelected()) return
		loading.value = true
		try {
			await userStore.switchCampus(campusId.value, schoolId.value)
			uni.showToast({ title: '注册成功', icon: 'success' })
			setTimeout(() => uni.navigateBack(), 600)
		} finally {
			loading.value = false
		}
	}

	// 跳过登录：游客浏览（微信审核要求：不得强制登录）
	function onSkip() {
		uni.switchTab({ url: '/pages/index/index' })
	}

	// 已登录进来（如登录后重复打开）→ 直接返回
	onShow(() => {
		if (userStore.isLogin) {
			uni.navigateBack({
				fail: () => uni.switchTab({ url: '/pages/index/index' })
			})
			return
		}
		loadSchools()
	})
</script>

<style lang="scss" scoped>
	.login-page {
		min-height: 100vh;
		display: flex;
		flex-direction: column;
		background: $jx-color-page-bg;
	}

	.login-body {
		flex: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding: $jx-space-grid $jx-space-lg calc(#{$jx-space-grid} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* ===== 品牌区 ===== */
	.brand {
		display: flex;
		flex-direction: column;
		align-items: center;
		width: 100%;
		margin-bottom: $jx-size-nav;
	}

	.brand-logo {
		width: $jx-size-avatar-lg;
		height: $jx-size-avatar-lg;
		border-radius: $jx-radius-lg;
		background: $jx-color-white;
		display: flex;
		align-items: center;
		justify-content: center;
		margin-bottom: $jx-space-grid;
		box-shadow: $jx-shadow-card;
	}

	.brand-logo-image {
		width: 100%;
		height: 100%;
		border-radius: inherit;
	}

	.brand-title {
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
		margin-bottom: $jx-space-base;
	}

	.brand-subtitle {
		font-size: $jx-fs-body;
		color: $jx-color-body;
		margin-bottom: $jx-space-sm;
	}

	.brand-tip {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
		line-height: 1.5;
	}

	/* ===== 登录卡 ===== */
	.login-card {
		width: 100%;
		padding: 0 $jx-space-base;
		box-sizing: border-box;
	}

	/* 学校/校区选择行 */
	.school-pick {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-md;
		padding: 0 $jx-space-md;
		margin-bottom: $jx-space-grid;
		box-shadow: $jx-shadow-card;
		box-sizing: border-box;
	}

	.school-pick-tip {
		min-height: 64rpx;
		display: flex;
		align-items: center;
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
		border-bottom: 1rpx solid $jx-color-divider-edit;
	}

	.pick-row {
		display: flex;
		align-items: center;
		height: 92rpx;
		gap: $jx-space-md;
		border-bottom: 1rpx solid $jx-color-divider-edit;
		box-sizing: border-box;
	}

	.pick-row:last-child {
		border-bottom: none;
	}

	.pick-label {
		font-size: $jx-fs-body;
		color: $jx-color-title;
		flex-shrink: 0;
	}

	.pick-value {
		flex: 1;
		text-align: right;
		font-size: $jx-fs-body;
		color: $jx-color-title;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.pick-value--empty {
		color: $jx-color-aux;
	}

	.pick-chev {
		color: $jx-color-aux;
		font-size: $jx-fs-body;
		flex-shrink: 0;
	}

	.agree {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: $jx-space-sm;
		margin-bottom: $jx-space-grid;
	}

	.agree-box {
		width: $jx-size-cert-check;
		height: $jx-size-cert-check;
		border-radius: $jx-radius-sm;
		background: $jx-color-disabled-bg;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
		margin-top: 2rpx;
		box-sizing: border-box;
	}

	.agree-box--on {
		background: $jx-color-primary;
	}

	.agree-box--on .agree-check {
			color: $jx-color-white;
			width: $jx-size-icon-28;
			height: $jx-size-icon-28;
		}

	.agree-text {
		font-size: $jx-fs-aux;
		color: $jx-color-body;
		line-height: 1.4;
	}

	.agree-link {
		color: $jx-color-primary;
	}

	.submit {
		width: 100%;
		box-sizing: border-box;
		height: $jx-size-nav;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.submit:active {
		opacity: 0.84;
	}

	.submit--disabled {
		opacity: 0.65;
	}

	.submit-text {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-white;
	}

	.skip {
		display: flex;
		align-items: center;
		justify-content: center;
		height: 72rpx;
		margin-top: $jx-space-base;
	}

	.skip-text {
		font-size: $jx-fs-body;
		color: $jx-color-body;
	}
</style>
