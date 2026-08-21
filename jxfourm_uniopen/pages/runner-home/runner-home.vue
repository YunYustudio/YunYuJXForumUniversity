<template>
	<view class="rh-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度；右侧为系统胶囊留白 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">跑腿员中心</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动主体 -->
		<view class="body">
			<!-- 封禁提示条（mock：接单受限场景） -->
			<view class="ban" v-if="showBan">
				<image class="ban-icon" :src="iconfontIcons['icon-alert']" mode="aspectFit" />
				<text class="ban-text">{{ banText }}</text>
				<text class="ban-link" @click="onBanRule">查看规则</text>
			</view>

			<!-- 数据看板 -->
			<view class="board">
				<view class="metric" @click="onMetric('today')">
					<text class="metric-num">{{ metrics.todayDone }}</text>
					<text class="metric-label">今日完成</text>
				</view>
				<view class="metric" @click="onMetric('income')">
					<text class="metric-num">{{ metrics.todayIncome }}</text>
					<text class="metric-label">今日收入<text class="metric-note"> 线下结算</text></text>
				</view>
				<view class="metric metric--link" @click="onMetric('doing')">
					<text class="metric-num">{{ doingCount }} 单</text>
					<text class="metric-label">进行中</text>
				</view>
			</view>

			<!-- 一级 Tab -->
			<view class="tabs">
				<view
					class="tab"
					v-for="t in tabs"
					:key="t.key"
					:class="{ 'tab-on': t.key === activeTab }"
					@click="activeTab = t.key"
				>
					<text class="tab-text">{{ t.label }}</text>
					<view v-if="t.key === activeTab" class="tab-line" />
				</view>
			</view>

			<!-- 我的订单：状态子 Tab + 订单列表 -->
			<block v-if="activeTab === 'order'">
				<view class="subtabs">
					<view
						class="subtab"
						v-for="s in subTabs"
						:key="s.key"
						:class="{ 'subtab-on': s.key === activeSub }"
						@click="activeSub = s.key"
					>
						<text class="subtab-text">{{ s.label }}</text>
						<view v-if="s.key === activeSub" class="subtab-line" />
					</view>
				</view>

				<view class="orders">
					<view class="order" v-for="o in filteredOrders" :key="o.id">
						<view class="o-top">
							<view class="o-type">
								<text class="o-type-text">{{ o.type }}</text>
							</view>
							<view class="o-flex" />
							<text class="o-time">{{ o.time }}</text>
							<view class="o-status">
								<text class="o-status-text">{{ statusText[o.status] }}</text>
							</view>
						</view>

						<text class="o-title">{{ o.title }}</text>

						<view class="o-bottom">
							<text class="o-reward-label">悬赏</text>
							<text class="o-reward">¥{{ o.reward }}</text>
							<text class="o-dot">·</text>
							<text class="o-deadline">截止 {{ o.deadline }}</text>
							<view class="o-flex" />
							<view class="o-btn o-btn--ghost" @click="onContact(o)">
								<text class="o-btn-text">联系用户</text>
							</view>
							<view v-if="primaryBtn(o)" class="o-btn o-btn--primary" @click="onConfirm(o)">
								<text class="o-btn-text">{{ primaryBtn(o).text }}</text>
							</view>
						</view>
					</view>
				</view>

				<view class="empty" v-if="!filteredOrders.length">
					<text class="empty-text">暂无相关订单</text>
				</view>
			</block>

			<!-- 收入统计 / 服务数据 占位 -->
			<view class="placeholder" v-else>
				<text class="placeholder-text">{{ activeTab === 'income' ? '收入统计功能开发中' : '服务数据功能开发中' }}</text>
			</view>

			<!-- 底部工具（认证 / 客服 / 申诉 / 协议） -->
			<view class="menu">
				<view
					class="menu-item"
					v-for="(m, i) in menus"
					:key="m.label"
					:class="{ 'no-border': i === menus.length - 1 }"
					@click="onMenu(m)"
				>
					<text class="menu-text">{{ m.label }}</text>
					<text class="menu-value" v-if="m.value">{{ m.value }}</text>
					<image class="menu-arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, computed } from 'vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { toastTodo } from '@/utils/toast'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 封禁提示（mock：接单受限场景）
	const showBan = true
	const banText = '您因订单取消率过高，接单功能已临时限制至 08-18 12:00'

	// 数据看板（今日完成 / 今日收入 为只读收益；进行中数量为实时统计）
	const metrics = {
		todayDone: '6 单',
		todayIncome: '¥56.50'
	}

	// 一级 Tab
	const tabs = [
		{ key: 'order', label: '我的订单' },
		{ key: 'income', label: '收入统计' },
		{ key: 'service', label: '服务数据' }
	]
	const activeTab = ref('order')

	// 状态子 Tab
	const subTabs = [
		{ key: 'pickup', label: '待取件' },
		{ key: 'delivering', label: '配送中' },
		{ key: 'done', label: '已完成' },
		{ key: 'cancel', label: '已取消' }
	]
	const activeSub = ref('delivering')

	// 订单列表（mock；状态在本地流转：待取件 → 配送中 → 已完成）
	const statusText = {
		pickup: '待取件',
		delivering: '配送中',
		done: '已完成',
		cancel: '已取消'
	}
	const orders = ref([
		{
			id: 1,
			type: '代取快递',
			time: '10:24 发布',
			status: 'pickup',
			title: '帮取快递',
			reward: '5.00',
			deadline: '11:00'
		},
		{
			id: 2,
			type: '代买代办',
			time: '11:05 发布',
			status: 'delivering',
			title: '带份午餐到 5 栋教学楼',
			reward: '8.00',
			deadline: '12:00'
		},
		{
			id: 3,
			type: '选修代课',
			time: '13:20 发布',
			status: 'delivering',
			title: '替同学代一节下午的选修课',
			reward: '10.00',
			deadline: '15:00'
		},
		{
			id: 4,
			type: '代取快递',
			time: '13:45 发布',
			status: 'delivering',
			title: '帮取四件快递（北门驿站）',
			reward: '6.00',
			deadline: '14:30'
		}
	])

	const filteredOrders = computed(() =>
		orders.value.filter((o) => o.status === activeSub.value)
	)

	// 进行中：实时统计配送中订单数
	const doingCount = computed(() =>
		orders.value.filter((o) => o.status === 'delivering').length
	)

	// 底部工具
	const menus = [
		{ label: '实名认证', value: '已认证' },
		{ label: '客服中心' },
		{ label: '申诉记录' },
		{ label: '用户协议' }
	]

	// 主操作按钮：按状态决定文案与下一状态（待取件→确认取件；配送中→确认送达）
	function primaryBtn(o) {
		if (o.status === 'pickup') return { text: '确认取件', next: 'delivering' }
		if (o.status === 'delivering') return { text: '确认送达', next: 'done' }
		return null
	}

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
	}
	function onBanRule() { toastTodo('查看规则') }
	function onMetric(type) {
		if (type === 'doing') {
			activeTab.value = 'order'
			activeSub.value = 'delivering'
		} else {
			toastTodo(type === 'income' ? '收益明细' : '完成明细')
		}
	}
	function onContact(o) { toastTodo('联系用户') }
	function onConfirm(o) {
		const btn = primaryBtn(o)
		if (!btn) return
		o.status = btn.next
		toastTodo(btn.text)
	}
	function onMenu(m) { toastTodo(m.label) }
</script>

<style lang="scss" scoped>
	.rh-page {
		display: flex;
		flex-direction: column;
		height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		font-family: $jx-font-family;
	}

	/* 顶栏 */
	.nav {
		width: 100%;
		background: $jx-color-page-bg;
		flex-shrink: 0;
	}

	.top-bar {
		width: 100%;
		height: $jx-size-nav;
		display: flex;
		align-items: center;
		padding: 0 $jx-space-base;
		box-sizing: border-box;
	}

	.back {
		width: $jx-size-back;
		height: $jx-size-back;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.back-icon {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}

	.nav-title {
		flex: 1;
		text-align: center;
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	/* 系统胶囊占位（约 88×32），避免标题与之重叠 */
	.capsule-holder {
		width: $jx-size-capsule-w;
		height: $jx-size-capsule-h;
		flex-shrink: 0;
	}

	/* 滚动主体 */
	.body {
		flex: 1;
		overflow-y: auto;
		display: flex;
		flex-direction: column;
		gap: $jx-space-lg;
		padding: 0 $jx-space-lg;
		padding-bottom: calc(env(safe-area-inset-bottom) + #{$jx-space-lg});
		box-sizing: border-box;
	}

	/* 封禁提示条 */
	.ban {
		display: flex;
		align-items: center;
		gap: $jx-space-10;
		background: $jx-color-warn-bg;
		border-radius: $jx-radius-md;
		padding: $jx-space-14 $jx-space-card;
		box-sizing: border-box;
	}

	.ban-icon {
		width: $jx-size-icon-22;
		height: $jx-size-icon-22;
		flex-shrink: 0;
	}

	.ban-text {
		flex: 1;
		font-size: $jx-fs-aux;
		color: $jx-color-warn-text;
		line-height: 1.4;
	}

	.ban-link {
		font-size: $jx-fs-aux-sm;
		font-weight: 600;
		color: $jx-color-accept;
		flex-shrink: 0;
	}

	/* 数据看板 */
	.board {
		display: flex;
		align-items: center;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		box-sizing: border-box;
	}

	.metric {
		flex: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-4;
	}

	.metric-num {
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
	}

	.metric-label {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-body;
	}

	.metric-note {
		font-size: $jx-fs-xs;
		color: $jx-color-aux;
	}

	.metric--link {
		/* 进行中：点击跳「我的订单」，可点区域 */
	}

	/* 一级 Tab */
	.tabs {
		display: flex;
		align-items: center;
		gap: $jx-space-md;
		height: $jx-size-tab-h;
		flex-shrink: 0;
	}

	.tab {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-4;
		height: fit-content;
		justify-content: flex-start;
	}

	.tab-text {
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-body;
	}

	.tab-on .tab-text {
		color: $jx-color-primary;
	}

	.tab-line {
		width: $jx-size-tab-line-w;
		height: $jx-size-tab-line-h;
		background: $jx-color-primary;
		border-radius: $jx-radius-2;
	}

	/* 状态子 Tab */
	.subtabs {
		display: flex;
		align-items: center;
		gap: $jx-space-lg;
		height: $jx-size-tab-h;
		flex-shrink: 0;
	}

	.subtab {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-4;
		height: fit-content;
		justify-content: flex-start;
	}

	.subtab-text {
		font-size: $jx-fs-body;
		color: $jx-color-body;
	}

	.subtab-on .subtab-text {
		color: $jx-color-primary;
		font-weight: 600;
	}

	.subtab-line {
		width: $jx-size-tab-line-w;
		height: $jx-size-tab-line-h;
		background: $jx-color-primary;
		border-radius: $jx-radius-2;
	}

	/* 订单列表 */
	.orders {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.order {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: $jx-space-sm;
	}

	.o-top {
		display: flex;
		align-items: center;
		gap: $jx-space-10;
	}

	.o-type {
		background: $jx-color-type-tag-bg;
		border-radius: $jx-radius-pill;
		padding: $jx-space-2 $jx-space-10;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.o-type-text {
		font-size: $jx-fs-aux-sm;
		font-weight: 600;
		color: $jx-color-type-tag-text;
	}

	.o-flex {
		flex: 1;
	}

	.o-time {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
		flex-shrink: 0;
	}

	.o-status {
		background: $jx-color-type-tag-bg;
		border-radius: $jx-radius-pill;
		padding: $jx-space-2 $jx-space-10;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.o-status-text {
		font-size: $jx-fs-aux-sm;
		font-weight: 600;
		color: $jx-color-type-tag-text;
	}

	.o-title {
		font-size: $jx-fs-body-lg;
		font-weight: 600;
		color: $jx-color-title;
	}

	.o-bottom {
		display: flex;
		align-items: center;
		gap: $jx-space-10;
	}

	.o-reward-label {
		font-size: $jx-fs-aux;
		color: $jx-color-body;
		flex-shrink: 0;
	}

	.o-reward {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
		color: $jx-color-reward;
		flex-shrink: 0;
	}

	.o-dot {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
		flex-shrink: 0;
	}

	.o-deadline {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
		flex-shrink: 0;
	}

	.o-btn {
		height: $jx-size-order-btn;
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: $jx-radius-pill;
		padding: 0 $jx-space-card;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.o-btn-text {
		font-size: $jx-fs-aux;
		font-weight: 600;
	}

	.o-btn--ghost {
		background: $jx-color-chip-bg;
	}

	.o-btn--ghost .o-btn-text {
		color: $jx-color-body;
	}

	.o-btn--primary {
		background: $jx-color-primary;
	}

	.o-btn--primary .o-btn-text {
		color: $jx-color-white;
	}

	/* 空态 / 占位 */
	.empty,
	.placeholder {
		display: flex;
		align-items: center;
		justify-content: center;
		padding: $jx-space-grid 0;
	}

	.empty-text,
	.placeholder-text {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	/* 底部工具菜单 */
	.menu {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: 0 $jx-space-card;
		box-sizing: border-box;
	}

	.menu-item {
		display: flex;
		align-items: center;
		justify-content: space-between;
		height: $jx-size-menu-row;
		border-bottom: $jx-hairline-w solid $jx-color-hairline;
		box-sizing: border-box;
	}

	.menu-item.no-border {
		border-bottom: none;
	}

	.menu-text {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-title;
	}

	.menu-value {
		font-size: $jx-fs-aux;
		color: $jx-color-primary;
		margin-right: $jx-space-6;
	}

	.menu-arrow {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}
</style>
