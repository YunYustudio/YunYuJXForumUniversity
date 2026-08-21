<template>
	<view class="report-list-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">举报反馈</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动列表 -->
		<view class="body">
			<view class="empty" v-if="loaded && !reports.length">暂无举报记录</view>
			<view
				class="report-card"
				v-for="r in reports"
				:key="r.id"
			>
				<view class="report-card__inner" :class="r.type === 'post' ? 'is-post' : 'is-comment'">
					<!-- 行1：类型 chip + 时间 -->
					<view class="row row--head">
						<view class="type-chip">{{ r.typeText }}</view>
						<text class="time">{{ r.time }}</text>
					</view>

					<!-- 状态 tag -->
					<view class="status-tag" :class="r.undone ? 'is-pending' : 'is-done'">
						{{ r.statusText }}
					</view>

					<!-- 举报原因 -->
					<view class="reason-row">
						<text class="reason-label">举报原因：</text>
						<text class="reason-value">{{ r.reason }}</text>
					</view>

					<!-- 引用块 -->
					<view class="quote" v-if="r.quote">{{ r.quote }}</view>

					<!-- 结果行 -->
					<view class="result-row" v-if="r.undone" @click="onOpenDetail(r)">
						<text class="result-link">查看完整处理流程 ›</text>
					</view>
					<view class="result-row" v-else>
						<text class="result-text">{{ r.result || '暂无处理说明' }}</text>
					</view>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onLoad, onReachBottom } from '@dcloudio/uni-app'
	import { fetchMyReports } from '@/api/report'
	import { fromNow } from '@/utils/format'
	import iconfontIcons from '@/utils/iconfont-icons.js'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 举报类型 / 原因 / 状态 文案映射（与后端 reason / status 编码对应）
	const TARGET_TYPE_TEXT = { post: '帖子举报', comment: '评论举报' }
	const REASON_TEXT = { spam: '垃圾广告', porn: '色情低俗', illegal: '违法违规', abuse: '人身攻击·引战', other: '其他' }
	const STATUS_TEXT = { pending: '待处理', processing: '处理中', resolved: '已处理', rejected: '已驳回' }
	// 未最终处理（待处理/处理中）→ 展示"查看完整处理流程"
	const UNDONE = ['pending', 'processing']

	const reports = ref([])
	const page = ref(1)
	const total = ref(0)
	const loading = ref(false)
	const finished = ref(false)
	const loaded = ref(false)

	function formatRow(item) {
		const status = item.status || 'pending'
		return {
			id: item.id,
			type: item.targetType,
			typeText: TARGET_TYPE_TEXT[item.targetType] || item.targetType || '举报',
			time: fromNow(item.createdAt),
			status,
			statusText: STATUS_TEXT[status] || status,
			reason: REASON_TEXT[item.reason] || item.reason || '其他',
			quote: item.description || REASON_TEXT[item.reason] || '',
			result: item.handleNote || '',
			undone: UNDONE.includes(status)
		}
	}

	async function loadReports() {
		if (loading.value) return
		loading.value = true
		try {
			const res = await fetchMyReports(page.value, 20)
			const list = (res && res.list ? res.list : []).map(formatRow)
			if (page.value === 1) reports.value = list
			else reports.value = reports.value.concat(list)
			total.value = (res && res.total) || 0
			finished.value = reports.value.length >= total.value
		} catch (e) {
			if (page.value === 1) reports.value = []
		} finally {
			loading.value = false
			loaded.value = true
		}
	}

	onReachBottom(() => {
		if (finished.value || loading.value) return
		page.value += 1
		loadReports()
	})

	onLoad(loadReports)

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
	}

	function onOpenDetail(r) {
		// 待处理 → 跳转详情（携带真实举报ID）
		uni.navigateTo({ url: '/pages/report-detail/report-detail?id=' + r.id })
	}
</script>

<style lang="scss" scoped>
	.report-list-page {
		display: flex;
		flex-direction: column;
		min-height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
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
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
	}

	.capsule-holder {
		width: $jx-size-capsule-w;
		height: $jx-size-capsule-h;
		flex-shrink: 0;
	}

	/* 滚动主体（页面级滚动，onReachBottom 分页） */
	.body {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-card;
		padding: $jx-space-lg $jx-space-lg calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* 空态 */
	.empty {
		margin-top: $jx-space-grid-row;
		text-align: center;
		font-size: $jx-fs-subtitle;
		color: $jx-color-aux;
	}

	/* 举报卡片（外框圆角 + 投影 + 裁切，左侧色条由内层承载） */
	.report-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-md;
		box-shadow: $jx-shadow-card;
		overflow: hidden;
		box-sizing: border-box;
	}

	.report-card__inner {
		display: flex;
		flex-direction: column;
		gap: $jx-space-14;
		padding: $jx-space-md;
		padding-left: $jx-space-grid; /* 左色条 + 内容距 */
		border-left: $jx-space-xs solid transparent;
		box-sizing: border-box;
	}

	.report-card__inner.is-post {
		border-left-color: $jx-color-report-post;
	}

	.report-card__inner.is-comment {
		border-left-color: $jx-color-report-comment;
	}

	/* 行1 */
	.row--head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	/* 类型 chip（胶囊） */
	.type-chip {
		padding: $jx-space-6 $jx-space-14;
		border-radius: $jx-radius-pill;
		font-size: $jx-fs-aux;
		font-weight: 600;
		line-height: 1.3;
	}

	.is-post .type-chip {
		background: $jx-color-report-post-bg;
		color: $jx-color-report-post-text;
	}

	.is-comment .type-chip {
		background: $jx-color-report-comment-bg;
		color: $jx-color-report-comment-text;
	}

	.time {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	/* 状态 tag（胶囊） */
	.status-tag {
		align-self: flex-start;
		padding: $jx-space-4 $jx-space-14;
		border-radius: $jx-radius-pill;
		font-size: $jx-fs-aux;
		font-weight: 600;
	}

	.status-tag.is-pending {
		background: $jx-color-report-pending-bg;
		color: $jx-color-report-pending-text;
	}

	.status-tag.is-done {
		background: $jx-color-report-done-bg;
		color: $jx-color-report-done-text;
	}

	/* 举报原因 */
	.reason-row {
		display: flex;
		align-items: flex-start;
	}

	.reason-label {
		font-size: $jx-fs-subtitle;
		color: $jx-color-body;
	}

	.reason-value {
		font-size: $jx-fs-subtitle;
		color: $jx-color-title;
	}

	/* 引用块 */
	.quote {
		background: $jx-color-report-post-bg;
		border-radius: $jx-radius-sm;
		padding: $jx-space-base;
		font-size: $jx-fs-body;
		color: $jx-color-body;
		line-height: 1.5;
	}

	.is-comment .quote {
		background: $jx-color-report-comment-bg;
	}

	/* 结果行 */
	.result-row {
		display: flex;
		align-items: center;
	}

	.result-link {
		flex: 1;
		font-size: $jx-fs-body;
		color: $jx-color-report-accent;
	}

	.result-text {
		flex: 1;
		font-size: $jx-fs-body;
		color: $jx-color-body;
		line-height: 1.5;
	}
</style>
