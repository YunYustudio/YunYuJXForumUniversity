<template>
	<view class="report-detail-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">举报详情</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动主体 -->
		<view class="body">
			<view class="loading-tip" v-if="loadError">加载失败，请返回后重试</view>
			<template v-if="report">
				<!-- header-card -->
				<view class="card header-card">
					<view class="header-row">
						<view class="type-chip">{{ report.typeText }}</view>
						<view class="status-tag" :class="report.isPending ? 'is-pending' : 'is-done'">
							{{ report.statusText }}
						</view>
					</view>
					<text class="submit-time">{{ report.submitTime }} 提交</text>
					<view class="reason-row">
						<text class="reason-label">举报原因：</text>
						<text class="reason-value">{{ report.reason }}</text>
					</view>
				</view>

				<!-- timeline-card -->
				<view class="card timeline-card">
					<text class="card-title">处理进度</text>
					<view
						class="step"
						v-for="(s, i) in steps"
						:key="s.name"
					>
						<view class="step-left">
							<view class="dot" :class="'dot--' + s.state" />
							<view class="line" v-if="i < steps.length - 1" />
						</view>
						<view class="step-right">
							<text class="step-name" :class="'name--' + s.state">{{ s.name }}</text>
							<text class="step-time">{{ s.time }}</text>
							<text class="step-desc">{{ s.desc }}</text>
						</view>
					</view>
				</view>

				<!-- result-card -->
				<view class="card result-card">
					<text class="card-title">处理结论</text>
					<text class="result-desc">{{ report.conclusion }}</text>
				</view>

				<!-- 引用块：被举报内容 -->
				<view class="quote-block">
					<text class="quote-label">被举报内容</text>
					<text class="quote-title">{{ report.quoteTitle }}</text>
					<text class="quote-content" v-if="report.quoteContent">{{ report.quoteContent }}</text>
					<view class="quote-meta">
						<text class="quote-author" v-if="report.quoteAuthor">{{ report.quoteAuthor }}</text>
						<text class="quote-dot" v-if="report.quoteAuthor && report.quoteTime">·</text>
						<text class="quote-time" v-if="report.quoteTime">{{ report.quoteTime }}</text>
						<view class="quote-removed" v-if="report.quoteRemoved">已下架</view>
					</view>
				</view>
			</template>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onLoad } from '@dcloudio/uni-app'
	import { fetchReportDetail } from '@/api/report'
	import { formatDateTime } from '@/utils/format'
	import iconfontIcons from '@/utils/iconfont-icons.js'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 举报类型 / 原因 / 状态 文案映射（与后端 reason / status 编码对应）
	const TARGET_TYPE_TEXT = { post: '帖子举报', comment: '评论举报' }
	const REASON_TEXT = { spam: '垃圾广告', porn: '色情低俗', illegal: '违法违规', abuse: '人身攻击·引战', other: '其他' }
	const STATUS_TEXT = { pending: '待处理', processing: '处理中', resolved: '已处理', rejected: '已驳回' }
	// 各状态对应处理进度的节点点亮状态（done/active/idle）
	const STEP_STATES = {
		pending: ['done', 'idle', 'idle', 'idle'],
		processing: ['done', 'active', 'idle', 'idle'],
		resolved: ['done', 'done', 'done', 'done'],
		rejected: ['done', 'done', 'done', 'done']
	}

	const report = ref(null)
	const steps = ref([])
	const loadError = ref(false)

	function buildConclusion(item) {
		if (item.status === 'resolved') return item.handleNote || '你的举报已核实处理，感谢维护社区环境'
		if (item.status === 'rejected') return item.handleNote || '经核查未发现违规，已关闭该举报'
		return '审核处理中，我们将在 24 小时内给出结论。如有疑问可联系客服。'
	}

	function applyDetail(item) {
		const status = item.status || 'pending'
		const base = [
			{ name: '已提交', time: formatDateTime(item.createdAt), desc: '举报已收到，等待审核处理' },
			{ name: '审核中', time: '', desc: '审核员正在核查被举报内容' },
			{ name: '处置中', time: '', desc: '如确认违规将执行处置并通知' },
			{ name: '结论', time: '', desc: buildConclusion(item) }
		]
		const states = STEP_STATES[status] || STEP_STATES.pending
		steps.value = base.map((s, i) => ({ ...s, state: states[i] }))
		report.value = {
			typeText: TARGET_TYPE_TEXT[item.targetType] || item.targetType || '举报',
			status,
			isPending: status === 'pending' || status === 'processing',
			statusText: STATUS_TEXT[status] || status,
			submitTime: formatDateTime(item.createdAt) || '--',
			reason: REASON_TEXT[item.reason] || item.reason || '其他',
			conclusion: buildConclusion(item),
			quoteTitle: item.targetSummary || item.description || '--',
			quoteContent: item.description || '',
			quoteAuthor: item.targetAuthorName ? '@' + item.targetAuthorName : (item.targetAuthorId ? '#' + item.targetAuthorId : ''),
			quoteTime: formatDateTime(item.createdAt) || '',
			quoteRemoved: !!item.targetRemoved
		}
	}

	onLoad((options) => {
		const id = Number(options && options.id)
		if (!id) {
			loadError.value = true
			return
		}
		fetchReportDetail(id)
			.then((res) => applyDetail(res))
			.catch(() => (loadError.value = true))
	})

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
	}
</script>

<style lang="scss" scoped>
	.report-detail-page {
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

	/* 滚动主体 */
	.body {
		flex: 1;
		overflow-y: auto;
		display: flex;
		flex-direction: column;
		gap: $jx-space-card;
		padding: $jx-space-lg;
		padding-bottom: calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* 通用卡片 */
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-md;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-md;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
	}

	.card-title {
		font-size: $jx-fs-body-lg;
		font-weight: 600;
		color: $jx-color-title;
	}

	/* header-card */
	.header-card {
		gap: $jx-space-sm;
	}

	.header-row {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.type-chip {
		padding: $jx-space-6 $jx-space-14;
		border-radius: $jx-radius-pill;
		background: $jx-color-report-post-bg;
		color: $jx-color-report-post-text;
		font-size: $jx-fs-aux;
		font-weight: 600;
		line-height: 1.3;
	}

	.status-tag {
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

	.submit-time {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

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

	/* timeline-card */
	.timeline-card {
		gap: $jx-space-6;
	}

	.step {
		display: flex;
		flex-direction: row;
		gap: $jx-space-6;
		padding-bottom: $jx-space-4;
	}

	.step-left {
		display: flex;
		flex-direction: column;
		align-items: center;
		width: $jx-size-timeline-w;
		flex-shrink: 0;
	}

	.dot {
		width: $jx-size-icon-24;
		height: $jx-size-icon-24;
		border-radius: $jx-radius-pill;
		flex-shrink: 0;
	}

	.dot--done {
		background: $jx-color-report-done-text;
	}

	.dot--active {
		background: $jx-color-report-pending-text;
	}

	.dot--idle {
		background: $jx-color-report-dot-idle;
	}

	.line {
		width: $jx-space-2;
		height: $jx-size-timeline-w;
		background: $jx-color-report-line;
		flex-shrink: 0;
	}

	.step-right {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
		min-width: 0;
	}

	.step-name {
		font-size: $jx-fs-body-lg;
		font-weight: 500;
		color: $jx-color-title;
	}

	.name--active {
		color: $jx-color-report-pending-text;
	}

	.name--idle {
		color: $jx-color-aux;
	}

	.step-time {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.step-desc {
		font-size: $jx-fs-subtitle;
		color: $jx-color-body;
		line-height: 1.5;
	}

	/* result-card */
	.result-card {
		gap: $jx-space-xs;
	}

	.result-desc {
		font-size: $jx-fs-subtitle;
		color: $jx-color-body;
		line-height: 1.5;
	}

	/* 引用块：被举报帖 */
	.quote-block {
		display: flex;
		flex-direction: column;
		gap: $jx-space-xs;
		background: $jx-color-report-post-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-14;
		box-sizing: border-box;
	}

	.quote-label {
		font-size: $jx-fs-aux;
		color: $jx-color-report-post-text;
	}

	.quote-title {
		font-size: $jx-fs-body-lg;
		font-weight: 600;
		color: $jx-color-title;
		line-height: 1.4;
	}

	.quote-content {
		font-size: $jx-fs-body;
		color: $jx-color-body;
		line-height: 1.5;
	}

	.quote-meta {
		display: flex;
		align-items: center;
		gap: $jx-space-10;
	}

	.quote-author {
		font-size: $jx-fs-aux;
		color: $jx-color-body;
	}

	.quote-dot {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}

	.quote-time {
	font-size: $jx-fs-aux;
	color: $jx-color-aux;
}

.quote-removed {
	flex-shrink: 0;
	padding: $jx-space-2 $jx-space-10;
	border-radius: $jx-radius-pill;
	font-size: $jx-fs-aux-sm;
	font-weight: 600;
	background: $jx-color-report-done-bg;
	color: $jx-color-report-done-text;
}

.loading-tip {
	margin-top: $jx-space-grid-row;
	text-align: center;
	font-size: $jx-fs-subtitle;
	color: $jx-color-aux;
}
</style>
