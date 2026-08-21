<template>
	<view class="page">
		<app-navbar title="实名认证" @back="onBack" />

		<!-- 滚动主体 -->
		<scroll-view class="body" scroll-y>
			<!-- 认证步骤 -->
			<view class="steps">
				<text class="steps-label">认证步骤</text>
				<view class="steps-row">
					<view class="step">
						<view class="step-dot step-dot--active">
							<image class="step-num" :src="iconfontIcons['icon-dagou']" mode="aspectFit" />
						</view>
						<text class="step-text step-text--active">校园认证</text>
					</view>
					<view class="step-line step-line--done" />
					<view class="step">
						<view class="step-dot step-dot--active">
							<text class="step-num">2</text>
						</view>
						<text class="step-text step-text--active">实名认证</text>
					</view>
				</view>
			</view>

			<!-- 状态横幅 -->
			<view class="banner">
				<view class="banner-dot" />
				<text class="banner-text">请完成实名认证 · 信息将对接腾讯实名接口审核</text>
			</view>

			<!-- 实名信息卡 -->
			<view class="card">
				<text class="card-title">实名信息</text>
				<text class="card-desc">姓名与身份证号将用于对接腾讯实名认证接口核验</text>

				<input
					class="field"
					v-model="form.name"
					placeholder="请输入姓名（需与身份证一致）"
					placeholder-class="field-ph"
					maxlength="20"
				/>
				<input
					class="field"
					v-model="form.idCard"
					placeholder="请输入18位身份证号码"
					placeholder-class="field-ph"
					maxlength="18"
					type="idcard"
				/>
			</view>

			<!-- 身份证照片上传卡 -->
			<view class="card">
				<text class="card-title">身份证照片</text>
				<text class="card-desc">请上传身份证人像面与国徽面，需清晰完整、无遮挡</text>

				<view class="upload-row">
					<view class="uploader" @click="chooseSide('front')">
						<image v-if="front" class="uploader-img" :src="front" mode="aspectFill" />
						<block v-else>
							<text class="uploader-plus">＋</text>
							<text class="uploader-label">人像面</text>
						</block>
					</view>
					<view class="uploader" @click="chooseSide('back')">
						<image v-if="back" class="uploader-img" :src="back" mode="aspectFill" />
						<block v-else>
							<text class="uploader-plus">＋</text>
							<text class="uploader-label">国徽面</text>
						</block>
					</view>
				</view>

				<view class="example" @click="onExample">
					<text class="example-text">查看证件示例</text>
					<image class="example-arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
				</view>
			</view>

			<!-- 协议勾选 -->
			<view class="agree" @click="agreed = !agreed">
				<view class="agree-box" :class="{ 'agree-box--on': agreed }">
					<image v-if="agreed" class="agree-check" :src="iconfontIcons['icon-dagou']" mode="aspectFit" />
				</view>
				<text class="agree-text">我已阅读并同意《跑腿员认证协议》《隐私政策》</text>
			</view>

			<!-- 提交按钮 -->
			<view
				class="submit"
				:class="{ 'submit--disabled': !agreed }"
				@click="onSubmit"
			>
				<text class="submit-text">提交实名认证</text>
			</view>

			<view class="safe-bottom" />
		</scroll-view>
	</view>
</template>

<script setup>
	import { reactive, ref } from 'vue'
	import AppNavbar from '@/components/app-navbar.vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { requirePrivacy } from '@/utils/privacy'
	import { toastTodo } from '@/utils/toast'

	// 表单（mock；真实走 POST /runner/certify/realname，对接腾讯实名接口）
	const form = reactive({
		name: '',
		idCard: ''
	})

	// 身份证正反面临时图（mock：仅本地预览，未真实上传）
	const front = ref('')
	const back = ref('')
	const agreed = ref(true)

	// 选择身份证某一面（先通过微信隐私授权再选图）
	async function chooseSide(side) {
		try {
			await requirePrivacy()
		} catch (e) {
			return
		}
		uni.chooseImage({
			count: 1,
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: (res) => {
				const path = res.tempFilePaths[0]
				if (side === 'front') front.value = path
				else back.value = path
			}
		})
	}

	function onExample() {
		toastTodo('查看证件示例')
	}

	// 返回（回到校园认证页）
	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.redirectTo({ url: '/pages/runner-certify-campus/runner-certify-campus' })
		})
	}

	// 提交：校验 → 跳认证中心（结果页）
	function onSubmit() {
		if (!agreed.value) {
			uni.showToast({ title: '请先同意认证协议', icon: 'none' })
			return
		}
		if (!form.name || !form.idCard) {
			uni.showToast({ title: '请填写姓名与身份证号', icon: 'none' })
			return
		}
		if (!front.value || !back.value) {
			uni.showToast({ title: '请上传身份证人像面与国徽面', icon: 'none' })
			return
		}
		// TODO: 接入真实接口 await postRealnameCert(form, front, back)
		uni.navigateTo({ url: '/pages/runner-certify-center/runner-certify-center' })
	}
</script>

<style lang="scss" scoped>
	.page {
		display: flex;
		flex-direction: column;
		height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		font-family: $jx-font-family;
	}

	/* 滚动主体 */
	.body {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
		padding: $jx-space-base $jx-space-lg 0;
		box-sizing: border-box;
	}

	/* 认证步骤 */
	.steps {
		display: flex;
		flex-direction: column;
		gap: $jx-space-sm;
	}

	.steps-label {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.steps-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0 $jx-space-xs;
	}

	.step {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-6;
	}

	.step-dot {
		width: $jx-size-cert-step;
		height: $jx-size-cert-step;
		border-radius: $jx-radius-pill;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.step-dot--active {
		background: $jx-color-primary;
	}

	.step-num {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
		width: $jx-size-icon-24;
		height: $jx-size-icon-24;
	}

	.step-dot--active .step-num {
		color: $jx-color-white;
	}

	.step-text {
		font-size: $jx-fs-body;
	}

	.step-text--active {
		font-weight: 700;
		color: $jx-color-title;
	}

	.step-line {
		width: $jx-size-cert-line;
		height: $jx-border-2;
	}

	.step-line--done {
		background: $jx-color-primary;
	}

	/* 状态横幅 */
	.banner {
		display: flex;
		align-items: center;
		gap: $jx-space-sm;
		background: $jx-color-primary-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-base $jx-space-card;
		box-sizing: border-box;
	}

	.banner-dot {
		width: $jx-size-dot;
		height: $jx-size-dot;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		flex-shrink: 0;
	}

	.banner-text {
		flex: 1;
		font-size: $jx-fs-body;
		color: $jx-color-primary;
		line-height: 1.4;
	}

	/* 卡片 */
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-lg;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: $jx-space-card;
	}

	.card-title {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.card-desc {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		line-height: 1.4;
	}

	/* 输入（满宽输入框，对应设计稿输入框 bg #F5F6F8 / radius 12） */
	.field {
		width: 100%;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-card;
		font-size: $jx-fs-body-lg;
		color: $jx-color-title;
	}

	.field-ph {
		font-size: $jx-fs-body-lg;
		color: $jx-color-aux;
	}

	/* 双列上传 */
	.upload-row {
		display: flex;
		gap: $jx-space-base;
	}

	.uploader {
		flex: 1;
		height: $jx-size-upload;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		border-radius: $jx-radius-12;
		border: $jx-border-2 solid $jx-color-search-bg;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: $jx-space-sm;
	}

	.uploader-img {
		width: 100%;
		height: 100%;
		border-radius: $jx-radius-12;
	}

	.uploader-plus {
		font-size: $jx-fs-upload-plus;
		color: $jx-color-aux;
		line-height: 1;
	}

	.uploader-label {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	/* 示例行 */
	.example {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.example-text {
		font-size: $jx-fs-body;
		color: $jx-color-primary;
	}

	.example-arrow {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}

	/* 协议勾选 */
	.agree {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
	}

	.agree-box {
		width: $jx-size-cert-check;
		height: $jx-size-cert-check;
		border-radius: $jx-radius-sm;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.agree-box--on .agree-check {
		color: $jx-color-white;
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}

	.agree-text {
		flex: 1;
		font-size: $jx-fs-subtitle;
		color: $jx-color-title;
		line-height: 1.4;
	}

	/* 提交按钮 */
	.submit {
		width: 100%;
		box-sizing: border-box;
		padding: $jx-space-lg 0;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.submit:active {
		opacity: 0.9;
	}

	.submit--disabled {
		background: $jx-color-disabled-bg;
	}

	.submit-text {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-white;
	}

	/* 底部安全区留白 */
	.safe-bottom {
		height: calc(env(safe-area-inset-bottom) + #{$jx-space-lg});
	}
</style>
