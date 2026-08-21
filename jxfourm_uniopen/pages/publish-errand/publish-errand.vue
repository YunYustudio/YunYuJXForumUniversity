<template>
	<view class="page">
		<!-- 自定义顶栏（白色，落实 §3.2 / §15.5） -->
		<view class="nav nav--white" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="nav__bar" :style="{ height: navH + 'px' }">
				<view class="nav__back" @click="onBack">
					<text class="nav__chevron nav__chevron--primary">‹</text>
				</view>
				<text class="nav__title">发布跑腿需求</text>
			</view>
		</view>

		<scroll-view scroll-y class="body">
			<!-- 警示条 -->
			<view class="alert">
				<view class="alert__icon"><text class="alert__bang">!</text></view>
				<text class="alert__text">接单人如引导您私下交易、引导您主动取消订单，欢迎举报。</text>
			</view>

			<!-- 流程引导 -->
			<view class="flow">
				<view class="flow__step">
					<view class="flow__circle"><text class="flow__num">1</text></view>
					<text class="flow__name">发布订单</text>
				</view>
				<text class="flow__chev">›</text>
				<view class="flow__step">
					<view class="flow__circle"><text class="flow__num">2</text></view>
					<text class="flow__name">跑腿员接单</text>
				</view>
				<text class="flow__chev">›</text>
				<view class="flow__step">
					<view class="flow__circle"><text class="flow__num">3</text></view>
					<text class="flow__name">完成订单</text>
				</view>
			</view>

			<!-- 任务信息 -->
			<view class="card">
				<view class="type-row">
					<text class="block-label">跑腿类型</text>
					<view
						v-for="t in types"
						:key="t"
						class="chip"
						:class="{ 'chip--on': errandType === t }"
						@click="errandType = t"
					>{{ t }}</view>
				</view>

				<text class="block-label block-label--mt">任务标题</text>
				<view class="input-box">
					<input class="input" v-model="taskTitle" placeholder="请输入任务标题" placeholder-class="ph" />
				</view>

				<view class="detail-block">
					<view class="detail-label-row">
						<text class="block-label">任务详情</text>
						<text class="req">*</text>
					</view>
					<view class="input-box input-box--area">
						<textarea
							class="textarea"
							v-model="taskDetail"
							placeholder="请详细描述任务内容、取送要求、时间等"
							placeholder-class="ph"
						/>
					</view>
				</view>
			</view>

			<!-- 取送地点 -->
			<view class="card">
				<text class="block-label">取件地点</text>
				<view class="input-box">
					<input class="input" v-model="pickup" placeholder="请输入取件地点" placeholder-class="ph" />
				</view>
				<text class="block-label block-label--mt">送达地点</text>
				<view class="input-box">
					<input class="input" v-model="delivery" placeholder="请输入送达地点" placeholder-class="ph" />
				</view>
			</view>

			<!-- 联系电话 -->
			<view class="card">
				<view class="line-row">
					<text class="block-label">联系电话</text>
					<view class="input-box input-box--inline">
						<input class="input" v-model="phone" placeholder="请输入联系电话" placeholder-class="ph" />
					</view>
				</view>
			</view>

			<!-- 接单截止时间 -->
			<view class="card">
				<picker
					class="deadline-picker"
					mode="selector"
					:range="deadlineOptions"
					range-key="label"
					:value="deadlineIndex"
					@change="onPickDeadline"
				>
					<view class="line-row line-row--tap">
						<text class="block-label">接单截止时间</text>
						<view class="pill">
							<text class="pill__val" :class="{ 'pill__val--set': deadline }">{{ deadline || '请选择' }}</text>
							<text class="pill__chev">›</text>
						</view>
					</view>
				</picker>
			</view>

			<!-- 悬赏佣金 -->
			<view class="card">
				<view class="line-row">
					<text class="block-label">悬赏佣金</text>
					<view class="pill pill--reward">
						<text class="pill__yen">¥</text>
						<text class="pill__amount" :class="{ 'pill__amount--set': reward > 0 }">{{ reward > 0 ? reward.toFixed(2) : '0.00' }}</text>
					</view>
				</view>
				<view class="quick-row">
					<view
						v-for="q in quickAmounts"
						:key="q"
						class="quick"
						:class="{ 'quick--on': reward === q }"
						@click="reward = q"
					>¥{{ q }}</view>
				</view>
				<view class="coupon-row" @click="onPickCoupon">
					<view class="coupon-left">
						<text class="coupon-label">优惠券</text>
						<text class="coupon-sub">可用 2 张</text>
					</view>
					<view class="coupon-right">
						<text class="coupon-state">不使用</text>
						<text class="pill__chev">›</text>
					</view>
				</view>
			</view>

			<!-- 费用明细 -->
			<view class="card">
				<text class="fee-title">费用明细</text>
				<view class="fee-row">
					<text class="fee-label">订单赏金</text>
					<text class="fee-val">¥{{ reward.toFixed(2) }}</text>
				</view>
				<view class="fee-row">
					<text class="fee-label">平台服务费(10%)</text>
					<text class="fee-val">¥{{ platformFee.toFixed(2) }}</text>
				</view>
				<view class="fee-row">
					<text class="fee-label">优惠券减免</text>
					<text class="fee-val">-¥{{ coupon.toFixed(2) }}</text>
				</view>
				<view class="fee-divider" />
				<view class="fee-row fee-row--total">
					<text class="fee-total-label">实付金额</text>
					<text class="fee-total-val">¥{{ total.toFixed(2) }}</text>
				</view>
			</view>

			<view class="body__pad" />
		</scroll-view>

		<!-- 底部提交栏 -->
		<view class="footer">
		<view class="agree" @click="openAgreement">
			<view class="agree__box" :class="{ 'agree__box--on': agreed }">
				<image v-if="agreed" class="agree__check" :src="iconfontIcons['icon-dagou']" mode="aspectFit" />
			</view>
			<text class="agree__text">我已阅读并同意<text class="agree__link">《在校生跑腿发单系统协议》</text></text>
			<text class="agree__arrow">›</text>
		</view>
			<view class="submit-row">
				<view class="submit-summary">
					<text class="submit-summary__label">实付</text>
					<text class="submit-summary__amount">¥{{ total.toFixed(2) }}</text>
				</view>
				<view
					class="submit-btn"
					:class="{ 'submit-btn--on': agreed }"
					@click="onSubmit"
				>{{ agreed ? '立即发布' : '请先同意协议' }}</view>
			</view>
		</view>

		<!-- 在线跑腿发单协议弹窗（底部弹出 · 5秒强制阅读倒计时；参考旧版 miniCommunityFront/errand-publish + 设计文档 §二.8） -->
		<view v-if="showAgreementModal" class="agree-modal">
			<view class="agree-modal__mask" @click="closeAgreement" />
			<view class="agree-modal__panel">
				<view class="agree-modal__header">
					<text class="agree-modal__title">在校生跑腿发单系统协议</text>
					<view class="agree-modal__close" @click="closeAgreement">
						<text class="agree-modal__close-icon">✕</text>
					</view>
				</view>
				<scroll-view scroll-y class="agree-modal__body">
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">一、平台服务</text>
						<text class="agree-modal__content">平台为在校生提供跑腿任务发布与接单撮合服务。发单人发布任务并支付赏金及平台信息服务费，跑腿员完成配送后获得对应赏金。</text>
					</view>
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">二、费用说明</text>
						<text class="agree-modal__content">平台收取信息服务费（佣金）10%，由发单人承担，已计入实付金额；跑腿员全额获得订单赏金。使用优惠券可减免平台服务费。</text>
					</view>
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">三、取消规则</text>
						<text class="agree-modal__content">接单前发单人可免费取消订单；接单后取消将依据平台规则处理，以保障跑腿员权益。</text>
					</view>
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">四、违约金</text>
						<text class="agree-modal__content">接单后非正当理由取消，可能扣除部分违约金用于补偿已接单跑腿员的付出，具体以订单取消时系统提示为准。</text>
					</view>
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">五、安全须知</text>
						<text class="agree-modal__content">禁止私下交易，禁止诱导对方取消订单或脱离平台沟通。如遇接单人引导私下交易、诱导取消订单，请立即举报。平台保障发单人权益，违规者将被封号处理。</text>
					</view>
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">六、完成时限</text>
						<text class="agree-modal__content">订单设有完成时限，超时未完成系统将自动取消并全额退款，保障双方权益。</text>
					</view>
					<view class="agree-modal__block">
						<text class="agree-modal__subtitle">七、接单截止时间</text>
						<text class="agree-modal__content">发单人可设定接单截止时间，截止时间到达后仍未接单的订单将自动取消并退款。</text>
					</view>
				</scroll-view>
				<view class="agree-modal__footer">
					<view
						class="agree-modal__confirm"
						:class="{ 'agree-modal__confirm--disabled': countdownSecs > 0, 'agree-modal__confirm--done': agreed }"
						@click="confirmAgreement"
					>{{ agreed ? '已同意' : (countdownSecs > 0 ? '请先阅读(' + countdownSecs + 's)' : '我已阅读并同意') }}</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, computed } from 'vue'
	import { onUnload } from '@dcloudio/uni-app'
	import { toastTodo } from '@/utils/toast'
	import { createOrder, payOrder } from '@/api/errand'
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { requireLogin } from '@/utils/login-guard'

	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0
	const navH = 44

	const types = ['代取', '代送', '代办']
	const errandType = ref('代取')
	const taskTitle = ref('')
	const taskDetail = ref('')
	const pickup = ref('')
	const delivery = ref('')
	const phone = ref('')
	const submitting = ref(false)

	// 接单截止时间：选择相对时长（分钟），提交时随 createOrder 传入 deadlineMins；服务端据此设 deadlineAt 并超时自动取消
	const deadlineOptions = [
		{ label: '30分钟', mins: 30 },
		{ label: '1小时', mins: 60 },
		{ label: '2小时', mins: 120 },
		{ label: '6小时', mins: 360 },
		{ label: '12小时', mins: 720 },
		{ label: '24小时', mins: 1440 }
	]
	const deadlineIndex = ref(-1)
	const deadlineMins = ref(null)
	const deadline = ref('')

	const reward = ref(0)
	const coupon = ref(0) // 模拟「不使用」优惠券，减免 ¥0.00
	const quickAmounts = [3, 5, 7, 10, 15, 20]
	const agreed = ref(false)

	const platformFee = computed(() => reward.value * 0.1)
	const total = computed(() => Math.max(0, reward.value + platformFee.value - coupon.value))

	function onBack() {
		uni.navigateBack({ delta: 1, fail: () => uni.switchTab({ url: '/pages/index/index' }) })
	}
	function onPickDeadline(e) {
		const idx = Number(e.detail.value)
		const opt = deadlineOptions[idx]
		if (!opt) return
		deadlineIndex.value = idx
		deadlineMins.value = opt.mins
		const cutoff = new Date(Date.now() + opt.mins * 60_000)
		const hh = String(cutoff.getHours()).padStart(2, '0')
		const mm = String(cutoff.getMinutes()).padStart(2, '0')
		deadline.value = `${opt.label}内接单（截止 ${hh}:${mm}）`
	}
	function onPickCoupon() {
		toastTodo('选择优惠券')
	}
	async function onSubmit() {
		if (!requireLogin('发布跑腿订单')) return
		if (!agreed.value) {
			uni.vibrateShort({ type: 'heavy' })
			uni.showToast({ title: '请先阅读并同意发单协议', icon: 'none' })
			openAgreement()
			return
		}
		if (!taskTitle.value.trim()) {
			uni.showToast({ title: '请填写任务标题', icon: 'none' })
			return
		}
		if (!taskDetail.value.trim()) {
			uni.showToast({ title: '请填写任务详情', icon: 'none' })
			return
		}
		if (!pickup.value.trim() || !delivery.value.trim()) {
			uni.showToast({ title: '请填写取件和送达地点', icon: 'none' })
			return
		}
		if (reward.value <= 0 || !deadlineMins.value) {
			uni.showToast({ title: '请选择悬赏金额和截止时间', icon: 'none' })
			return
		}
		if (submitting.value) return
		submitting.value = true
		try {
			const schoolId = userStore.schoolId || appStore.selectedSchoolId
			if (!schoolId) throw new Error('请先选择学校')
			const order = await createOrder({
				title: taskTitle.value.trim(),
				type: ({ 代取: 'FETCH', 代送: 'SEND', 代办: 'HELP' })[errandType.value],
				priceFen: Math.round(reward.value * 100),
				pickup: pickup.value.trim(),
				delivery: delivery.value.trim(),
				detail: [taskDetail.value.trim(), phone.value.trim() ? `联系电话：${phone.value.trim()}` : ''].filter(Boolean).join('\n'),
				schoolId,
				campusId: userStore.campusId || appStore.selectedCampusId || undefined,
				deadlineMins: deadlineMins.value,
				couponId: undefined
			})
			const orderId = order && order.id
			if (!orderId) throw new Error('订单创建成功但未返回订单编号')
			const payment = await payOrder(orderId)
			const isMock = payment && (payment.packageVal === 'prepay_id=mock' || payment.paySign === 'mocksign')
			if (!isMock && payment && payment.appId && payment.timeStamp && payment.nonceStr && payment.packageVal && payment.paySign) {
				await new Promise((resolve, reject) => uni.requestPayment({
					provider: 'wxpay', timeStamp: payment.timeStamp, nonceStr: payment.nonceStr,
					package: payment.packageVal, signType: payment.signType || 'RSA', paySign: payment.paySign,
					success: resolve, fail: reject
				}))
			}
			uni.showToast({ title: '发布成功', icon: 'success' })
			setTimeout(() => uni.navigateBack({ delta: 1 }), 500)
		} catch (e) {
			if (e && e.message) uni.showToast({ title: e.message, icon: 'none' })
		} finally {
			submitting.value = false
		}
	}

	/* ===== 在线跑腿发单协议弹窗（参考旧版 miniCommunityFront/errand-publish + 设计文档 §二.8） ===== */
	const showAgreementModal = ref(false)
	const countdownSecs = ref(0)
	let countdownTimer = null
	const AGREEMENT_COUNTDOWN_SECS = 5

	/** 打开协议弹窗并启动 5 秒强制阅读倒计时（已同意则不再弹出） */
	function openAgreement() {
		if (agreed.value) return
		showAgreementModal.value = true
		startCountdown()
	}
	function closeAgreement() {
		showAgreementModal.value = false
		clearCountdown()
	}
	function startCountdown() {
		clearCountdown()
		countdownSecs.value = AGREEMENT_COUNTDOWN_SECS
		countdownTimer = setInterval(() => {
			if (countdownSecs.value <= 1) {
				countdownSecs.value = 0
				clearCountdown()
			} else {
				countdownSecs.value -= 1
			}
		}, 1000)
	}
	function clearCountdown() {
		if (countdownTimer) {
			clearInterval(countdownTimer)
			countdownTimer = null
		}
	}
	/** 倒计时内不可确认；倒计时结束方可勾选同意并关闭 */
	function confirmAgreement() {
		if (agreed.value) {
			closeAgreement()
			return
		}
		if (countdownSecs.value > 0) {
			uni.vibrateShort({ type: 'light' })
			uni.showToast({ title: '请先阅读协议 ' + countdownSecs.value + ' 秒', icon: 'none' })
			return
		}
		agreed.value = true
		uni.showToast({ title: '协议已确认', icon: 'success', duration: 1200 })
		closeAgreement()
	}
	onUnload(() => clearCountdown())
</script>

<style lang="scss" scoped>
	.page {
		min-height: 100vh;
		background: $jx-color-page-bg;
		display: flex;
		flex-direction: column;
	}

	/* 自定义顶栏（白色） */
	.nav {
		background: $jx-color-card-bg;
		flex-shrink: 0;
	}
	.nav__bar {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
		padding: 0 $jx-space-base;
	}
	.nav__back {
		width: $jx-size-back;
		height: $jx-size-back;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.nav__chevron {
		font-size: $jx-fs-display;
		line-height: 1;
		color: $jx-color-title;
		font-weight: 400;
	}
	.nav__chevron--primary {
		color: $jx-color-primary;
	}
	.nav__title {
		flex: 1;
		text-align: center;
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
	}

	/* 内容区 */
	.body {
		flex: 1;
		padding: $jx-space-xs $jx-space-xs 0;
		box-sizing: border-box;
	}
	.body__pad {
		height: calc(#{$jx-size-save-bar} + env(safe-area-inset-bottom));
	}

	/* 警示条 */
	.alert {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
		background: $jx-color-warn-bar-bg;
		border-radius: $jx-radius-12;
		height: $jx-size-input-sm;
		padding: 0 $jx-space-card;
		margin-bottom: $jx-space-xs;
	}
	.alert__icon {
		flex: 0 0 auto;
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
		border-radius: $jx-radius-pill;
		background: $jx-color-warn-bar-bg;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.alert__bang {
		font-size: $jx-fs-aux-sm;
		line-height: 1;
		color: $jx-color-warn-bar-text;
		font-weight: 700;
	}
	.alert__text {
		flex: 1;
		font-size: $jx-fs-aux-sm;
		color: $jx-color-warn-bar-text;
		line-height: 1.3;
	}

	/* 流程引导 */
	.flow {
		display: flex;
		align-items: center;
		justify-content: space-between;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-base $jx-space-sm;
		margin-bottom: $jx-space-xs;
	}
	.flow__step {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-2;
	}
	.flow__circle {
		width: $jx-size-step;
		height: $jx-size-step;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.flow__num {
		font-size: $jx-fs-aux-sm;
		font-weight: 700;
		color: $jx-color-white;
		line-height: 1;
	}
	.flow__name {
		font-size: $jx-fs-aux;
		color: $jx-color-title;
	}
	.flow__chev {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		line-height: 1;
	}

	/* 卡片 */
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		margin-bottom: $jx-space-xs;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	/* 跑腿类型 chip */
	.type-row {
		display: flex;
		align-items: center;
		flex-wrap: wrap;
		gap: $jx-space-base;
	}
	.chip {
		padding: $jx-space-xs $jx-space-card;
		border-radius: $jx-radius-pill;
		background: $jx-color-chip-bg;
		color: $jx-color-chip-text;
		font-size: $jx-fs-aux-sm;
	}
	.chip--on {
		background: $jx-color-primary;
		color: $jx-color-white;
	}

	/* 标签 */
	.block-label {
		font-size: $jx-fs-body-lg;
		font-weight: 700;
		color: $jx-color-title;
	}
	.block-label--mt {
		margin-top: $jx-space-2;
	}
	.detail-block {
		display: flex;
		flex-direction: column;
		gap: $jx-space-10;
	}
	.detail-label-row {
		display: flex;
		align-items: center;
		gap: $jx-space-4;
	}
	.req {
		font-size: $jx-fs-required;
		color: $jx-color-errand-amount;
		line-height: 1;
	}

	/* 输入条 */
	.input-box {
		background: $jx-color-chip-bg;
		border-radius: $jx-radius-12;
		height: $jx-size-input-lg;
		padding: 0 $jx-space-card;
		display: flex;
		align-items: center;
	}
	.input-box--inline {
		flex: 1;
	}
	.input-box--area {
		height: $jx-size-detail-input;
		padding: $jx-space-card $jx-space-base;
		align-items: flex-start;
	}
	.input {
		width: 100%;
		font-size: $jx-fs-body;
		color: $jx-color-title;
	}
	.textarea {
		width: 100%;
		height: 100%;
		font-size: $jx-fs-body;
		color: $jx-color-title;
		line-height: 1.4;
	}

	/* 行（标签 + 右侧 pill） */
	.deadline-picker {
		display: block;
		width: 100%;
	}
	.line-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}
	.line-row--tap {
		justify-content: space-between;
	}
	.pill {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: $jx-space-xs;
		flex: 1;
		margin-left: $jx-space-card;
		height: $jx-size-input-lg;
		background: $jx-color-chip-bg;
		border-radius: $jx-radius-12;
		padding: 0 $jx-space-card;
	}
	.pill--reward {
		justify-content: flex-start;
		gap: $jx-space-4;
		height: $jx-size-input-sm;
	}
	.pill__val {
		font-size: $jx-fs-aux;
		color: $jx-color-primary;
	}
	.pill__val--set {
		color: $jx-color-primary;
	}
	.pill__yen {
		font-size: $jx-fs-body-lg;
		font-weight: 700;
		color: $jx-color-title;
	}
	.pill__amount {
		font-size: $jx-fs-body-lg;
		color: $jx-color-aux;
	}
	.pill__amount--set {
		color: $jx-color-title;
	}
	.pill__chev {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		line-height: 1;
	}

	/* 快捷金额 */
	.quick-row {
		display: flex;
		flex-direction: row;
		gap: $jx-space-base;
	}
	.quick {
		flex: 1;
		height: $jx-size-quick;
		border-radius: $jx-radius-12;
		background: $jx-color-chip-bg;
		color: $jx-color-title;
		font-size: $jx-fs-aux;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.quick--on {
		background: $jx-color-primary-bg-10;
		color: $jx-color-primary;
		font-weight: 600;
	}

	/* 优惠券行 */
	.coupon-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		background: $jx-color-chip-bg;
		border-radius: $jx-radius-12;
		height: $jx-size-input-lg;
		padding: 0 $jx-space-card;
	}
	.coupon-left {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
	}
	.coupon-label {
		font-size: $jx-fs-aux;
		color: $jx-color-title;
	}
	.coupon-sub {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}
	.coupon-right {
		display: flex;
		align-items: center;
		gap: $jx-space-xs;
	}
	.coupon-state {
		font-size: $jx-fs-aux;
		color: $jx-color-primary;
	}

	/* 费用明细 */
	.fee-title {
		font-size: $jx-fs-aux;
		font-weight: 700;
		color: $jx-color-title;
	}
	.fee-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}
	.fee-label {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}
	.fee-val {
		font-size: $jx-fs-aux;
		color: $jx-color-title;
	}
	.fee-divider {
		height: $jx-hairline-w;
		background: $jx-color-divider-edit;
	}
	.fee-row--total {
		align-items: center;
	}
	.fee-total-label {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
		color: $jx-color-title;
	}
	.fee-total-val {
		font-size: $jx-fs-cta;
		font-weight: 700;
		color: $jx-color-errand-amount;
	}

	/* 底部提交栏 */
	.footer {
		flex-shrink: 0;
		background: $jx-color-page-bg;
		box-shadow: $jx-shadow-tabbar;
		padding: 0 $jx-space-base $jx-space-xs;
	}
	.agree {
		display: flex;
		align-items: center;
		gap: $jx-space-4;
		height: $jx-size-input-lg;
	}
	.agree__box {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
		border-radius: $jx-radius-sm;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.agree__check {
		width: $jx-size-icon-20;
		height: $jx-size-icon-20;
	}
	.agree__text {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-title;
	}
	.submit-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: $jx-space-xs;
	}
	.submit-summary {
		display: flex;
		flex-direction: column;
		gap: $jx-space-2;
	}
	.submit-summary__label {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}
	.submit-summary__amount {
		font-size: $jx-fs-subtitle;
		color: $jx-color-errand-amount;
	}
	.submit-btn {
		height: $jx-size-submit-h;
		padding: 0 $jx-space-card;
		border-radius: $jx-radius-16;
		background: $jx-color-disabled-bg;
		color: $jx-color-white;
		font-size: $jx-fs-aux;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.submit-btn--on {
		background: $jx-color-primary;
	}

	/* 占位符 */
	.ph {
		color: $jx-color-aux;
		font-size: $jx-fs-body;
	}

	/* 协议弹窗（底部弹出，参考旧版 errand-publish + 设计文档 §二.8） */
	.agree-modal {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: $jx-z-popup;
	}
	.agree-modal__mask {
		position: absolute;
		top: 0;
		left: 0;
		right: 0;
		bottom: 0;
		background: $jx-color-mask;
		animation: agree-fade-in 0.25s ease-out;
	}
	.agree-modal__panel {
		position: absolute;
		left: 0;
		right: 0;
		bottom: 0;
		max-height: 78%;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg $jx-radius-lg 0 0;
		display: flex;
		flex-direction: column;
		animation: agree-slide-up 0.3s cubic-bezier(0.22, 1, 0.36, 1);
	}
	.agree-modal__header {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: $jx-space-card;
		border-bottom: $jx-hairline-w solid $jx-color-divider;
		flex-shrink: 0;
	}
	.agree-modal__title {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
		color: $jx-color-title;
	}
	.agree-modal__close {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.agree-modal__close-icon {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		line-height: 1;
	}
	.agree-modal__body {
		flex: 1;
		padding: $jx-space-card;
		overflow-y: auto;
	}
	.agree-modal__block {
		margin-bottom: $jx-space-card;
	}
	.agree-modal__subtitle {
		display: block;
		font-size: $jx-fs-body-lg;
		font-weight: 600;
		color: $jx-color-title;
		margin-bottom: $jx-space-6;
	}
	.agree-modal__content {
		display: block;
		font-size: $jx-fs-aux;
		color: $jx-color-body;
		line-height: 1.7;
	}
	.agree-modal__footer {
		flex-shrink: 0;
		padding: $jx-space-card;
		padding-bottom: calc(#{$jx-space-card} + env(safe-area-inset-bottom));
		border-top: $jx-hairline-w solid $jx-color-divider;
	}
	.agree-modal__confirm {
		height: $jx-size-pub-cta;
		border-radius: $jx-radius-16;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-aux;
		font-weight: 600;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.agree-modal__confirm--disabled {
		background: $jx-color-disabled-bg;
	}
	.agree-modal__confirm--done {
		background: $jx-color-primary-bg-10;
		color: $jx-color-primary;
	}
	.agree__link {
		color: $jx-color-primary;
	}
	.agree__arrow {
		margin-left: auto;
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		line-height: 1;
	}

	@keyframes agree-fade-in {
		from { opacity: 0; }
		to { opacity: 1; }
	}
	@keyframes agree-slide-up {
		from { transform: translateY(100%); }
		to { transform: translateY(0); }
	}
</style>
