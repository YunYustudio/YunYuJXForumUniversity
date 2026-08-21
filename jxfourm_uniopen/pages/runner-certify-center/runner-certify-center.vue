<template>
	<view class="page">
		<app-navbar title="跑腿员认证中心" @back="onBack" />

		<!-- 滚动主体 -->
		<scroll-view class="body" scroll-y>
			<!-- 顶部封面 -->
			<image class="cover" src="/static/beautifulPhoto/errandVerifyPerson.jpg" mode="aspectFill" />

			<!-- 认证状态卡 -->
			<view class="card status">
				<text class="status-title">未提交认证</text>
				<text class="status-desc">完成校园认证与实名认证，即可接单赚取赏金</text>
				<view class="status-btn" @click="onStart">
					<text class="status-btn-text">开始校园认证</text>
				</view>
			</view>

			<!-- 认证流程卡 -->
			<view class="card">
				<text class="card-title">认证流程</text>

				<view class="flow">
					<view class="flow-no">1</view>
					<text class="flow-label">校园认证</text>
				</view>

				<view class="divider" />

				<view class="flow">
					<view class="flow-no">2</view>
					<text class="flow-label">实名认证</text>
				</view>
			</view>

			<!-- 安全保障条 -->
			<view class="secure">
				<image class="secure-icon" :src="iconfontIcons['icon-shield-check']" mode="aspectFit" />
				<text class="secure-text">实名认证 · 校区匹配 · 安全保障</text>
			</view>

			<view class="safe-bottom" />
		</scroll-view>
	</view>
</template>

<script setup>
	import AppNavbar from '@/components/app-navbar.vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'

	// 开始认证：进入校园认证页（mock 流程：center → campus → realname）
	function onStart() {
		uni.navigateTo({ url: '/pages/runner-certify-campus/runner-certify-campus' })
	}

	// 返回（来自我的页 / 跑腿员中心）
	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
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

	/* 顶部封面 */
	.cover {
		width: 100%;
		height: 394rpx;
		border-radius: $jx-radius-lg;
		flex-shrink: 0;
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

	/* 认证状态卡 */
	.status-title {
		font-size: $jx-fs-stat;
		font-weight: 700;
		color: $jx-color-title;
	}

	.status-desc {
		font-size: $jx-fs-subtitle;
		color: $jx-color-aux;
		line-height: 1.4;
	}

	.status-btn {
		width: 100%;
		box-sizing: border-box;
		padding: $jx-space-lg 0;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.status-btn:active {
		opacity: 0.9;
	}

	.status-btn-text {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-white;
	}

	/* 流程 */
	.card-title {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.flow {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
	}

	.flow-no {
		width: $jx-size-cert-step;
		height: $jx-size-cert-step;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary-bg;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: $jx-fs-body;
		font-weight: 700;
		color: $jx-color-primary;
		flex-shrink: 0;
	}

	.flow-label {
		font-size: $jx-fs-body-lg;
		color: $jx-color-title;
	}

	.divider {
		width: 100%;
		height: $jx-hairline-w;
		background: $jx-color-divider;
	}

	/* 安全保障条 */
	.secure {
		display: flex;
		align-items: center;
		gap: $jx-space-sm;
		background: $jx-color-primary-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-base $jx-space-card;
		box-sizing: border-box;
	}

	.secure-icon {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
		flex-shrink: 0;
	}

	.secure-text {
		font-size: $jx-fs-body;
		color: $jx-color-primary;
	}

	/* 底部安全区留白 */
	.safe-bottom {
		height: calc(env(safe-area-inset-bottom) + #{$jx-space-lg});
	}
</style>
