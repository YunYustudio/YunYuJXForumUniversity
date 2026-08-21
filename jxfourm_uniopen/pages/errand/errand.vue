<template>
	<view class="errand-page">
		<!-- 自定义顶栏（navigationStyle: custom，自处理状态栏高度，落实 §15.5 导航一致性） -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<text class="nav-title">跑腿互助</text>
			</view>
		</view>

		<view class="content">
			<!-- L2 双按钮行：发布需求 / 认证跑腿 -->
			<view class="dual">
				<view class="dual-item" @click="onPublish">
					<image class="dual-icon" :src="iconfontIcons['icon-fabuxuqiu']" mode="aspectFit" />
					<text class="dual-title">发布需求</text>
				</view>
				<view class="dual-divider" />
				<view class="dual-item" @click="onCertify">
					<image class="dual-icon" :src="iconfontIcons['icon-yirenzheng']" mode="aspectFit" />
					<text class="dual-title">认证跑腿</text>
				</view>
			</view>

			<!-- 蓝浮点提示 -->
			<view class="tip">
				<image class="tip-icon" :src="iconfontIcons['icon-info']" mode="aspectFit" />
				<text class="tip-text">取消订单会根据行为记录从而冻结账户接单资质</text>
			</view>

			<!-- L3 警示词行 -->
			<view class="warn">
				<image class="warn-icon" :src="iconfontIcons['icon-alert']" mode="aspectFit" />
				<text class="warn-text">互助交易请核实对方身份，注意财产安全</text>
			</view>

			<!-- 跑腿类型筛选（后端 type 枚举：FETCH=代取 / SEND=代送 / HELP=代办） -->
			<view class="types">
				<view
					v-for="t in types"
					:key="t.key"
					class="chip"
					:class="{ active: activeType === t.key }"
					@click="activeType = t.key"
				>{{ t.label }}</view>
			</view>

			<!-- L4 分组 Tab：等待互助(大厅) / 我发布的 / 我帮助的 -->
			<view class="groups">
				<view
					v-for="g in groups"
					:key="g.key"
					class="group"
					:class="{ active: activeGroup === g.key }"
					@click="onGroup(g.key)"
				>
					<text class="group-text">{{ g.label }}</text>
					<view v-if="activeGroup === g.key" class="group-line" />
				</view>
			</view>

			<!-- L5 订单列表（类型筛选在前端做，后端 feed 不支持 type 过滤） -->
			<order-card
				v-for="o in displayedOrders"
				:key="o.id"
				:order="o"
				@click="onCardClick(o)"
				@action="onCardAction(o)"
			/>

			<!-- 状态：加载中 / 空 / 错误 / 加载更多 -->
			<view v-if="loading && orders.length === 0" class="state">
				<text class="state-text">加载中…</text>
			</view>
			<view v-else-if="error" class="state" @click="reload">
				<text class="state-text">加载失败，点击重试</text>
			</view>
			<view v-else-if="!loading && displayedOrders.length === 0" class="state">
				<text class="state-text">{{ activeGroup === 'hall' ? '暂无待接单订单' : '暂无订单' }}</text>
			</view>
			<view v-else-if="loading" class="state">
				<text class="state-text">加载中…</text>
			</view>
			<view v-else-if="!hasMore" class="state">
				<text class="state-text">没有更多了</text>
			</view>
		</view>

		<tab-bar current="errand" />
	</view>
</template>

<script setup>
	import { ref, computed } from 'vue'
	import { onShow, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import iconfontIcons from '@/utils/iconfont-icons.js'
	import OrderCard from '@/components/order-card/order-card.vue'
	import { fetchErrandFeed, fetchMyOrders, acceptOrder, payOrder, cancelOrder } from '@/api/errand'
	import { syncPayment } from '@/api/payment'
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'
	import { fromNow } from '@/utils/format'
	import { requireLogin } from '@/utils/login-guard'

	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 跑腿类型（后端 ErrandOrderCreateRequest: FETCH=代取 / SEND=代送 / HELP=代办）
	const types = [
		{ key: '', label: '全部' },
		{ key: 'FETCH', label: '代取' },
		{ key: 'SEND', label: '代送' },
		{ key: 'HELP', label: '代办' }
	]
	const activeType = ref('')

	const TYPE_LABEL = { FETCH: '代取', SEND: '代送', HELP: '代办' }
	const STATUS_LABEL = {
		pending_payment: '待支付',
		waiting_runner: '待接单',
		accepted: '已接单',
		in_progress: '进行中',
		waiting_confirm: '待确认',
		transfer_processing: '转账中',
		completed: '已完成',
		cancelled: '已取消'
	}

	// 分组 Tab：大厅只返回 waiting_runner；我的订单按 role 区分
	const groups = [
		{ key: 'hall', label: '等待互助' },
		{ key: 'published', label: '我发布的' },
		{ key: 'helped', label: '我帮助的' }
	]
	const activeGroup = ref('hall')

	// 订单列表
	const orders = ref([])
	const loading = ref(false)
	const error = ref(false)
	const page = ref(1)
	const hasMore = ref(true)
	const PAGE_SIZE = 20

	// 类型在前端过滤（后端 feed/my 均不支持 type 查询参数）
	const displayedOrders = computed(() => {
		if (!activeType.value) return orders.value
		return orders.value.filter((o) => o._type === activeType.value)
	})

	function effectiveIds() {
		const schoolId = userStore.schoolId || appStore.selectedSchoolId
		const campusId = userStore.campusId || appStore.selectedCampusId
		return { schoolId, campusId }
	}

	// ErrandOrderVO → order-card 所需形状
	function mapOrder(o) {
		const status = o.status || ''
		const isHall = activeGroup.value === 'hall'
		const isMine = !isHall
		// 大厅待接单且非本人发单 → 立即接单；我发布的待支付 → 去支付
			let actionText = ''
			if (isHall && status === 'waiting_runner' && !o.owner) actionText = '立即接单'
			else if (isMine && activeGroup.value === 'published' && status === 'pending_payment') actionText = '去支付'
			else if (isMine && activeGroup.value === 'published' && ['pending_payment', 'waiting_runner', 'accepted', 'in_progress', 'waiting_confirm'].includes(status)) actionText = '取消订单'
		return {
			id: o.id,
			_type: o.type || '',
			type: TYPE_LABEL[o.type] || o.type || '',
			title: o.title || '',
			time: fromNow(o.createdAt),
			status: STATUS_LABEL[status] || status,
			reward: (o.priceFen || 0) / 100,
			deadline: o.deadlineAt ? fromNow(o.deadlineAt) : '—',
			actionText,
			_raw: o
		}
	}

	async function load(reset) {
		if (reset) {
			page.value = 1
			hasMore.value = true
		}
		if (loading.value) return
		loading.value = true
		error.value = false
		try {
			const { schoolId, campusId } = effectiveIds()
			let res
			if (activeGroup.value === 'hall') {
				res = await fetchErrandFeed({ schoolId, campusId, page: page.value, size: PAGE_SIZE })
			} else {
				const role = activeGroup.value === 'published' ? 'publisher' : 'runner'
				res = await fetchMyOrders(role, page.value, PAGE_SIZE)
			}
			const list = (res && res.list) || []
			const mapped = list.map(mapOrder)
			if (reset) orders.value = mapped
			else orders.value = orders.value.concat(mapped)
			hasMore.value = !!(res && res.hasMore)
			if (hasMore.value) page.value += 1
		} catch (e) {
			error.value = true
		} finally {
			loading.value = false
		}
	}

	function reload() {
		load(true)
	}

	function onGroup(key) {
		if (activeGroup.value === key) return
		if (key !== 'hall' && !requireLogin('查看个人订单')) return
		activeGroup.value = key
		load(true)
	}

	// 卡片点击：有 action 走 action，否则暂无详情页
	function onCardClick(o) {
		if (o.actionText) onCardAction(o)
	}

	async function onCardAction(o) {
		const raw = o._raw
			if (o.actionText === '立即接单') {
				onAccept(raw)
			} else if (o.actionText === '去支付') {
				onPay(raw)
			} else if (o.actionText === '取消订单') {
				onCancel(raw)
		}
	}

	function onAccept(o) {
		if (!requireLogin('接取跑腿订单')) return
		uni.showModal({
			title: '接单确认',
			content: '确认接下该跑腿订单？接单后需在规定时间内完成。',
			confirmText: '立即接单',
			success: async (m) => {
				if (!m.confirm) return
				try {
					await acceptOrder(o.id)
					uni.showToast({ title: '接单成功', icon: 'success' })
					reload()
				} catch (e) {
					// 业务错误已由 request 全局 toast 兜底
				}
			}
		})
	}

	// 支付：real 模式拉起微信收银台；mock 模式后端已异步自动成功，无需拉起。
	// 识别哨兵：后端 mock 预下单固定返回 packageVal='prepay_id=mock' / paySign='mocksign'。
	async function onPay(o) {
		if (!requireLogin('支付跑腿订单')) return
		try {
				const vo = await payOrder(o.id)
			const isMock = vo && (vo.packageVal === 'prepay_id=mock' || vo.paySign === 'mocksign')
				if (!isMock && vo && vo.appId && vo.timeStamp && vo.nonceStr && vo.packageVal && vo.paySign) {
				await new Promise((resolve, reject) => {
					uni.requestPayment({
						provider: 'wxpay',
						timeStamp: vo.timeStamp,
						nonceStr: vo.nonceStr,
						package: vo.packageVal,
						signType: vo.signType || 'RSA',
						paySign: vo.paySign,
						success: resolve,
						fail: reject
					})
				})
				}
				if (vo && vo.outTradeNo) {
					let paid = false
					for (let i = 0; i < 6; i++) {
						const result = await syncPayment(vo.outTradeNo)
						if (result && ['paid', 'success', 'SUCCESS'].includes(String(result.status || '').toLowerCase())) { paid = true; break }
						await new Promise((resolve) => setTimeout(resolve, 800))
					}
					if (!paid && !isMock) throw new Error('支付结果确认中，请稍后在我的订单刷新')
				}
				uni.showToast({ title: isMock ? '支付成功' : '支付已提交', icon: 'success' })
				reload()
		} catch (e) {
			// 业务/网络错误已由 request 全局 toast 兜底；requestPayment 取消不额外提示
		}

	}

	function onCancel(o) {
			if (!requireLogin('取消跑腿订单')) return
			uni.showModal({
				title: '取消订单', content: '取消后未支付订单会关闭，已支付订单将按原路退款。确认继续？',
				confirmText: '确认取消', success: async (m) => {
					if (!m.confirm) return
					try {
						await cancelOrder(o.id, '发布人主动取消')
						uni.showToast({ title: '订单已取消，退款处理中', icon: 'none' })
						reload()
					} catch (e) {}
				}
			})
		}

	function onPublish() {
		if (!requireLogin('发布跑腿需求')) return
		uni.navigateTo({ url: '/pages/publish-errand/publish-errand' })
	}
	function onCertify() {
		if (!requireLogin('进行跑腿认证')) return
		uni.navigateTo({ url: '/pages/runner-certify-center/runner-certify-center' })
	}

	// 进入/回到跑腿 Tab 时刷新（发布、接单后回来自动同步）
	onShow(() => {
		if (!userStore.isLogin && activeGroup.value !== 'hall') activeGroup.value = 'hall'
		if (!loading.value) reload()
	})
	onReachBottom(() => {
		if (!loading.value && hasMore.value) load(false)
	})
	onPullDownRefresh(() => {
		load(true).then(() => uni.stopPullDownRefresh()).catch(() => uni.stopPullDownRefresh())
	})
</script>

<style lang="scss" scoped>
	.errand-page {
		min-height: 100vh;
		padding-bottom: 220rpx;
		box-sizing: border-box;
		background: $jx-color-page-bg;
	}

	.nav {
		width: 100%;
		background: $jx-color-page-bg;
	}

	.top-bar {
		position: relative;
		height: 88rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		padding: 0 200rpx; /* 右侧预留真微信胶囊留白，标题居中 */
		box-sizing: border-box;
	}

	.nav-title {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.content {
		padding: 16rpx 24rpx 0;
	}

	/* L2 双按钮行 */
	.dual {
		display: flex;
		align-items: center;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		height: 120rpx;
		margin-bottom: $jx-space-base;
	}

	.dual-item {
		flex: 1;
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 16rpx;
	}

	.dual-divider {
		width: 1rpx;
		height: 56rpx;
		background: $jx-color-divider;
		flex-shrink: 0;
	}

	.dual-icon {
		width: 56rpx;
		height: 56rpx;
	}

	.dual-title {
		font-size: 30rpx;
		font-weight: 700;
		color: $jx-color-title;
	}

	/* 蓝浮点提示 */
	.tip {
		display: flex;
		align-items: center;
		gap: 12rpx;
		background: $jx-color-tip-bg;
		border-radius: $jx-radius-pill;
		box-shadow: 0 3px 10px 0 $jx-color-tip-shadow;
		padding: 14rpx 20rpx;
		margin-bottom: $jx-space-base;
	}

	.tip-icon {
		width: 28rpx;
		height: 28rpx;
		flex-shrink: 0;
	}

	.tip-text {
		font-size: $jx-fs-aux;
		color: $jx-color-tip-text;
	}

	/* L3 警示词行 */
	.warn {
		display: flex;
		align-items: center;
		gap: 12rpx;
		background: $jx-color-warn-bg;
		border-radius: $jx-radius-md;
		box-shadow: 0 3px 10px 0 $jx-color-warn-shadow;
		padding: 16rpx 20rpx;
		margin-bottom: $jx-space-base;
	}

	.warn-icon {
		width: 30rpx;
		height: 30rpx;
		flex-shrink: 0;
	}

	.warn-text {
		font-size: $jx-fs-aux;
		color: $jx-color-warn-text;
	}

	/* 跑腿类型筛选 */
	.types {
		display: flex;
		gap: 12rpx;
		margin-bottom: $jx-space-base;
	}

	.chip {
		padding: 8rpx 26rpx;
		border-radius: $jx-radius-pill;
		background: $jx-color-chip-bg;
		color: $jx-color-chip-text;
		font-size: $jx-fs-aux;
		font-weight: 600;

		&.active {
			background: $jx-color-primary;
			color: $jx-color-white;
		}
	}

	/* L4 分组 Tab */
	.groups {
		display: flex;
		align-items: center;
		gap: 28rpx;
		height: 80rpx;
		margin-bottom: $jx-space-base;
	}

	.group {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: 6rpx;

		.group-text {
			font-size: 26rpx;
			color: $jx-color-group-off;
		}

		&.active .group-text {
			color: $jx-color-primary;
			font-weight: 600;
		}

		.group-line {
			width: 36rpx;
			height: 4rpx;
			border-radius: 2rpx;
			background: $jx-color-primary;
		}
	}

	.state {
		text-align: center;
		color: $jx-color-aux;
		font-size: $jx-fs-aux;
		padding: $jx-space-lg 0;
	}

	.state-text {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}
</style>
