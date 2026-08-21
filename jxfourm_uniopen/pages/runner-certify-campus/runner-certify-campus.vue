<template>
	<view class="page">
		<app-navbar :title="stage === 'agreement' ? '跑腿员认证协议' : '校园认证'" @back="onBack" />

		<!-- 协议展示区 -->
		<block v-if="stage === 'agreement'">
			<scroll-view class="body body-agree" scroll-y>
				<!-- 文档头卡 -->
				<view class="doc-card">
					<text class="doc-name">{{ agreement.docName }}</text>
					<view class="meta-row">
						<view class="ver-tag">
							<text class="ver-text">{{ agreement.version }}</text>
						</view>
						<text class="meta-date">{{ agreement.date }}</text>
					</view>
					<text class="intro">{{ agreement.intro }}</text>
				</view>

				<!-- 章节卡 -->
				<view v-for="(ch, ci) in agreement.chapters" :key="ci" class="chapter-card">
					<text class="chapter-title">{{ ch.title }}</text>
					<view
						v-for="(item, ii) in ch.items"
						:key="ii"
						class="rule-item"
						:class="{ 'no-gap': ii === ch.items.length - 1 }"
					>
						<text class="item-title">{{ item.title }}</text>
						<view class="item-body">
							<text
								v-for="(p, pi) in item.content"
								:key="pi"
								class="item-paragraph"
							>{{ p }}</text>
						</view>
					</view>
				</view>

				<view class="bottom-gap" />
			</scroll-view>

			<!-- 同意栏 -->
			<view class="agree-bar">
				<view
					class="agree-btn"
					:class="{ 'agree-btn--disabled': countdown > 0 }"
					@click="onAgree"
				>
					<text class="agree-btn-text">
						{{ countdown > 0 ? `请认真阅读 · ${countdown}s 后可同意` : '同意并继续认证' }}
					</text>
				</view>
			</view>
		</block>

		<!-- 认证表单区 -->
		<block v-else>
			<!-- 滚动主体 -->
			<scroll-view class="body" scroll-y>
				<!-- 认证步骤 -->
				<view class="steps-panel">
				<view class="steps-head">
					<text class="steps-label">认证流程</text>
					<text class="steps-progress">第 1 步，共 2 步</text>
				</view>
				<view class="steps-row">
					<view class="step">
						<view class="step-dot step-dot--active">
							<text class="step-num">1</text>
						</view>
						<text class="step-text step-text--active">校园认证</text>
					</view>
					<view class="step-line step-line--future" />
					<view class="step">
						<view class="step-dot step-dot--future">
							<text class="step-num">2</text>
						</view>
						<text class="step-text step-text--future">实名认证</text>
					</view>
				</view>
			</view>

			<!-- 状态横幅 -->
			<view class="banner">
				<view class="banner-dot" />
				<text class="banner-text">请先完成校园认证，再进行实名认证</text>
			</view>

			<!-- 校园信息卡 -->
			<view class="card info-card">
				<view class="card-heading">
					<text class="card-title">校园信息</text>
					<text class="card-kicker">用于核验在校身份</text>
				</view>
				<text class="card-desc">姓名 / 学号用于核验你的在校生身份</text>

				<input
					class="field"
					v-model="form.name"
					placeholder="请输入姓名"
					placeholder-class="field-ph"
					maxlength="20"
				/>
				<input
					class="field"
					v-model="form.studentNo"
					placeholder="请输入学号"
					placeholder-class="field-ph"
					maxlength="30"
				/>
			</view>

			<!-- 证件上传卡 -->
			<view class="card proof-card">
				<view class="card-heading">
					<text class="card-title">学生证明</text>
					<text class="card-kicker">支持学生证或录取通知书</text>
				</view>
				<text class="card-desc">请上传学生证或录取通知书，需清晰完整、无遮挡</text>

				<view class="uploader" @click="chooseProof">
					<image v-if="proof" class="uploader-img" :src="proof" mode="aspectFill" />
					<block v-else>
						<text class="uploader-plus">＋</text>
						<text class="uploader-label">上传学生证明 / 录取通知书</text>
					</block>
				</view>

				<view class="example" @click="onExample">
					<text class="example-text">查看证件示例</text>
					<image class="example-arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
				</view>
			</view>

			<!-- 协议勾选 -->
			<view class="agree">
					<view class="agree-box" :class="{ 'agree-box--on': agreed }" @click="agreed = !agreed">
						<image v-if="agreed" class="agree-check" :src="iconfontIcons['icon-dagou']" mode="aspectFit" />
					</view>
					<view class="agree-text">
						<text>我已阅读并同意</text>
						<text class="agree-link" @click.stop="onViewAgreement">《跑腿员认证协议》</text>
						<text class="agree-link agree-privacy" @click.stop="onOpenPrivacy">《隐私政策》</text>
					</view>
				</view>

			<!-- 提交按钮 -->
			<view
				class="submit"
				:class="{ 'submit--disabled': !agreed }"
				@click="onSubmit"
			>
				<text class="submit-text">提交校园认证</text>
			</view>

			<view class="safe-bottom" />
		</scroll-view>

		<!-- 证件示例弹窗 -->
		<view v-if="showExample" class="example-mask" @click="showExample = false">
			<view class="example-pop" @click.stop>
				<view class="example-pop-head">
					<text class="example-pop-title">证件示例</text>
					<image
						class="example-pop-close"
						:src="iconfontIcons['icon-guanbi']"
						mode="aspectFit"
						@click="showExample = false"
					/>
				</view>
				<image class="example-pop-img" src="/static/beautifulPhoto/campusCertExample.jpg" mode="widthFix" />
				</view>
			</view>
		</block>
	</view>
</template>

<script setup>
	import { computed, onBeforeUnmount, reactive, ref } from 'vue'
	import AppNavbar from '@/components/app-navbar.vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { requirePrivacy, openPrivacyContract } from '@/utils/privacy'
	import { runnerAgreementData } from '@/pages/runner-certify-campus/runner-agreement-data.js'

	// 页面阶段：agreement = 协议阅读；form = 校园认证表单
	const stage = ref('agreement')

	// 协议数据
	const agreement = ref(runnerAgreementData)

	// 同意按钮倒计时（秒），确保用户阅读完协议
	const COUNTDOWN_SECONDS = 15
	const countdown = ref(COUNTDOWN_SECONDS)
	const canAgree = computed(() => countdown.value <= 0)
	let countdownTimer = null

	// 启动倒计时
	function startCountdown() {
		countdownTimer = setInterval(() => {
			if (countdown.value <= 1) {
				countdown.value = 0
				clearInterval(countdownTimer)
				countdownTimer = null
			} else {
				countdown.value -= 1
			}
		}, 1000)
	}
	startCountdown()

	onBeforeUnmount(() => {
		if (countdownTimer) clearInterval(countdownTimer)
	})

	// 同意并继续认证：进入校园认证表单
	function onAgree() {
		if (!canAgree.value) {
			uni.showToast({ title: '请认真阅读协议内容', icon: 'none' })
			return
		}
		stage.value = 'form'
	}

	// 查看《跑腿员认证协议》：回到协议阅读区
	function onViewAgreement() {
		stage.value = 'agreement'
	}

	// 查看《隐私政策》：打开微信官方《用户隐私保护指引》详情页（非自建页面）
	function onOpenPrivacy() {
		openPrivacyContract().catch(() => {
			uni.showToast({ title: '当前环境不支持打开隐私政策', icon: 'none' })
		})
	}

	// 表单（mock；真实走 POST /runner/certify/campus）
	const form = reactive({
		name: '',
		studentNo: ''
	})

	// 学生证明临时图（mock：仅本地预览，未真实上传）
	const proof = ref('')
	const agreed = ref(true)

	// 证件示例弹窗
	const showExample = ref(false)

	// 选择学生证明（先通过微信隐私授权再选图）
	async function chooseProof() {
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
				proof.value = res.tempFilePaths[0]
			}
		})
	}

	// 查看证件示例（弹窗展示示例图）
	function onExample() {
		showExample.value = true
	}

	// 返回（回到认证中心入口）
	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.redirectTo({ url: '/pages/runner-certify-center/runner-certify-center' })
		})
	}

	// 提交：校验 → 跳实名认证页
	function onSubmit() {
		if (!agreed.value) {
			uni.showToast({ title: '请先同意认证协议', icon: 'none' })
			return
		}
		if (!form.name || !form.studentNo) {
			uni.showToast({ title: '请填写完整校园信息', icon: 'none' })
			return
		}
		if (!proof.value) {
			uni.showToast({ title: '请上传学生证明', icon: 'none' })
			return
		}
		// TODO: 接入真实接口 await postCampusCert(form, proof)
		uni.navigateTo({ url: '/pages/runner-certify-realname/runner-certify-realname' })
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

	// ===== 协议阅读区 =====
	.body-agree {
		padding: $jx-space-base $jx-space-lg;
		gap: $jx-space-base;
	}

	/* 文档头卡 */
	.doc-card {
		display: flex;
		flex-direction: column;
		flex-shrink: 0;
		gap: $jx-space-base;
		padding: $jx-space-lg;
		background-color: $jx-color-card-bg;
		border-radius: $jx-radius-rule-card;
		box-shadow: $jx-shadow-card;
		box-sizing: border-box;
	}

	.doc-name {
		font-size: $jx-fs-rule-doc;
		font-weight: 700;
		line-height: $jx-lh-rule-intro;
		color: $jx-color-title;
	}

	.meta-row {
		display: flex;
		flex-direction: row;
		align-items: center;
		gap: $jx-space-sm;
	}

	.ver-tag {
		display: flex;
		align-items: center;
		justify-content: center;
		padding: $jx-space-2 $jx-space-sm;
		background-color: $jx-color-type-tag-bg;
		border-radius: $jx-radius-pill;
		flex-shrink: 0;
	}

	.ver-text {
		font-size: $jx-fs-rule-version;
		font-weight: 600;
		line-height: 1;
		color: $jx-color-type-tag-text;
	}

	.meta-date {
		font-size: $jx-fs-aux;
		color: $jx-color-body;
	}

	.intro {
		font-size: $jx-fs-body;
		line-height: $jx-lh-rule-intro;
		color: $jx-color-body;
	}

	/* 章节卡 */
	.chapter-card {
		display: flex;
		flex-direction: column;
		flex-shrink: 0;
		gap: $jx-space-14;
		padding: $jx-space-lg;
		background-color: $jx-color-card-bg;
		border-radius: $jx-radius-rule-card;
		box-shadow: $jx-shadow-card;
		box-sizing: border-box;
	}

	.chapter-title {
		font-size: $jx-fs-rule-chapter;
		font-weight: 700;
		line-height: 1.4;
		color: $jx-color-primary;
	}

	.rule-item {
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}
	.rule-item.no-gap {
		gap: $jx-space-6;
	}

	.item-title {
		font-size: $jx-fs-rule-item;
		font-weight: 600;
		line-height: 1.4;
		color: $jx-color-title;
	}

	.item-body {
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}

	.item-paragraph {
		font-size: $jx-fs-body;
		line-height: $jx-lh-rule-body;
		color: $jx-color-body;
		text-align: justify;
	}

	.bottom-gap {
		height: $jx-space-sm;
		flex-shrink: 0;
	}

	/* 同意栏（固定底部） */
	.agree-bar {
		flex-shrink: 0;
		padding: $jx-space-base $jx-space-lg;
		padding-bottom: calc(env(safe-area-inset-bottom) + #{$jx-space-base});
		box-sizing: border-box;
		background: $jx-color-card-bg;
		box-shadow: 0 -#{$jx-border-2} $jx-space-2 rgba(0, 0, 0, 0.03);
	}

	.agree-btn {
		width: 100%;
		box-sizing: border-box;
		padding: $jx-space-lg 0;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.agree-btn:active {
		opacity: 0.9;
	}
	.agree-btn--disabled {
		background: $jx-color-disabled-bg;
	}
	.agree-btn--disabled:active {
		opacity: 1;
	}

	.agree-btn-text {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-white;
	}

	/* 认证步骤 */
	.steps-panel {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
		padding: $jx-space-xs 0;
	}

	.steps-head { display: flex; align-items: center; justify-content: space-between; }

	.steps-label {
		font-size: $jx-fs-body;
		font-weight: 700;
		color: $jx-color-title;
	}
	.steps-progress { font-size: $jx-fs-aux-sm; color: $jx-color-aux; }

	.steps-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0 $jx-space-lg;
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

	.step-dot--future {
		background: $jx-color-search-bg;
	}

	.step-num {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
	}

	.step-dot--active .step-num {
		color: $jx-color-white;
	}

	.step-dot--future .step-num {
		color: $jx-color-aux;
	}

	.step-text {
		font-size: $jx-fs-body;
	}

	.step-text--active {
		font-weight: 700;
		color: $jx-color-title;
	}

	.step-text--future {
		color: $jx-color-aux;
	}

	.step-line {
		flex: 1;
		height: $jx-hairline-w;
		margin: 0 $jx-space-sm;
	}

	.step-line--future {
		background: $jx-color-primary;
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
		gap: $jx-space-base;
	}

	.card-heading { display: flex; flex-direction: column; gap: $jx-space-2; }
	.card-kicker { font-size: $jx-fs-aux-sm; color: $jx-color-aux; }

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
		height: 84rpx;
		padding: 0 $jx-space-card;
		font-size: $jx-fs-body;
		color: $jx-color-title;
	}

	.field-ph {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	/* 上传区 */
	.uploader {
		width: 100%;
		height: 180rpx;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		border-radius: $jx-radius-12;
		border: $jx-hairline-w dashed $jx-color-search-bg;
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
		font-size: 54rpx;
		color: $jx-color-primary;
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
		display: flex;
		flex-wrap: wrap;
		align-items: center;
	}

	.agree-link {
		color: $jx-color-primary;
		font-weight: 600;
	}

	.agree-privacy {
		display: inline-block;
		padding: $jx-space-4 $jx-space-2;
		margin: -$jx-space-4 0;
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

	/* 证件示例弹窗 */
	.example-mask {
		position: fixed;
		inset: 0;
		z-index: $jx-z-popup;
		background: $jx-color-mask;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.example-pop {
		width: 92%;
		box-sizing: border-box;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		padding: $jx-space-base;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.example-pop-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.example-pop-title {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.example-pop-close {
		width: $jx-size-icon-36;
		height: $jx-size-icon-36;
	}

	.example-pop-img {
		width: 100%;
		border-radius: $jx-radius-12;
	}
</style>
