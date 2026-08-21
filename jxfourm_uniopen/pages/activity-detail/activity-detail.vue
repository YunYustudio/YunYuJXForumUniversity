<template>
	<view class="activity-detail-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">活动详情</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动主体 -->
		<view class="body">
			<!-- 封面 banner -->
			<view class="banner">
				<image v-if="act.cover" class="banner-img" :src="act.cover" mode="aspectFill" />
				<text v-else class="banner-ph">活动封面</text>
			</view>

			<!-- 标题卡 -->
			<view class="card title-card">
				<text class="act-title">{{ act.title }}</text>
				<view class="status-tag" :class="act.status === 'ongoing' ? 'is-ongoing' : 'is-ended'">
					{{ act.status === 'ongoing' ? '进行中' : '已结束' }}
				</view>
			</view>

			<!-- 信息卡 -->
			<view class="card info-card">
				<view class="info-row">
					<text class="info-label">时间</text>
					<text class="info-value">{{ act.time }}</text>
				</view>
				<view class="info-row">
					<text class="info-label">地点</text>
					<text class="info-value">{{ act.location }}</text>
				</view>
				<view class="info-row">
					<text class="info-label">名额</text>
					<text class="info-value">{{ act.quota }}</text>
				</view>
			</view>

			<!-- 正文卡 -->
			<view class="card body-card">
				<text class="body-title">活动详情</text>
				<text class="body-text">{{ act.desc1 }}</text>
				<text class="body-text">{{ act.desc2 }}</text>
			</view>
		</view>

		<!-- 底部报名栏 -->
		<view class="bottom-bar">
			<view class="apply-btn" @click="onApply">
				<text class="apply-text">{{ act.status === 'ongoing' ? '立即报名' : '活动已结束' }}</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { toastTodo } from '@/utils/toast'
	import { requireLogin } from '@/utils/login-guard'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 活动详情（mock，后续按 id 拉取）
	const act = {
		id: 1,
		title: '校园摄影大赛 · 定格最美校园',
		status: 'ongoing',
		time: '8/20 - 9/10 投稿截止',
		location: 'JX蕴宇论坛 App · 线上投稿',
		quota: '剩余 20 / 50',
		cover: '',
		desc1: '用镜头记录你眼中的最美校园——无论是晨光里的图书馆、夕阳下的操场，还是夜色中的食堂烟火，都欢迎投稿。作品须为本人原创，禁止搬运。',
		desc2: '投稿方式：在活动页上传作品并填写简介，由评审团评选后在论坛公示获奖名单，优秀作品将获得积分奖励与专属勋章。'
	}

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
	}

	function onApply() {
		if (act.status !== 'ongoing') return
		if (!requireLogin('报名活动')) return
		// 报名落地页尚未建（mock 占位）
		toastTodo('报名活动')
	}
</script>

<style lang="scss" scoped>
	.activity-detail-page {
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
		font-size: $jx-fs-stat;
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
		gap: $jx-space-base;
		padding: $jx-space-lg;
		padding-bottom: calc(#{$jx-size-save-bar} + #{$jx-space-base} * 2 + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* 通用卡片 */
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
	}

	/* 封面 banner */
	.banner {
		width: 100%;
		height: $jx-size-banner;
		border-radius: $jx-radius-12;
		background: $jx-color-img-bg;
		overflow: hidden;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.banner-img {
		width: 100%;
		height: 100%;
	}

	.banner-ph {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}

	/* 标题卡 */
	.title-card {
		gap: $jx-space-sm;
	}

	.act-title {
		font-size: $jx-fs-act-title;
		font-weight: 700;
		color: $jx-color-title;
		line-height: 1.3;
	}

	.status-tag {
		align-self: flex-start;
		padding: #{$jx-space-4} #{$jx-space-14};
		border-radius: $jx-radius-pill;
		font-size: $jx-fs-aux;
		font-weight: 400;
	}

	.status-tag.is-ongoing {
		background: $jx-color-primary;
		color: $jx-color-white;
	}

	.status-tag.is-ended {
		background: $jx-color-chip-bg;
		color: $jx-color-aux;
	}

	/* 信息卡 */
	.info-card {
		gap: $jx-space-base;
	}

	.info-row {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
	}

	.info-label {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		width: $jx-size-info-label;
		flex-shrink: 0;
	}

	.info-value {
		font-size: $jx-fs-body;
		color: $jx-color-secondary;
		flex: 1;
		min-width: 0;
	}

	/* 正文卡 */
	.body-card {
		gap: $jx-space-sm;
	}

	.body-title {
		font-size: $jx-fs-body-lg;
		font-weight: 700;
		color: $jx-color-title;
	}

	.body-text {
		font-size: $jx-fs-body;
		color: $jx-color-secondary;
		line-height: 1.6;
	}

	/* 底部报名栏 */
	.bottom-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: $jx-z-fixed;
		background: $jx-color-card-bg;
		padding: $jx-space-base $jx-space-lg;
		padding-bottom: calc(#{$jx-space-base} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	.apply-btn {
		height: $jx-size-save-bar;
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: $jx-radius-14;
		background: $jx-color-primary;
		box-sizing: border-box;
	}

	.apply-text {
		font-size: $jx-fs-save;
		font-weight: 700;
		color: $jx-color-white;
	}
</style>
