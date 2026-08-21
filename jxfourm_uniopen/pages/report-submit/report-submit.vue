<template>
	<view class="report-submit-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">举报帖子</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动主体 -->
		<view class="body">
			<!-- 被举报帖预览卡 -->
			<view class="post-preview">
				<view class="post-preview__inner">
					<text class="preview-tag">被举报帖子</text>
					<text class="preview-title">校园二手交易群疑似诈骗，已有多名同学受骗</text>
					<view class="preview-meta">
						<text class="preview-author">@张三同学</text>
						<text class="preview-dot">·</text>
						<text class="preview-time">2小时前</text>
					</view>
				</view>
			</view>

			<!-- 原因区卡片 -->
			<view class="card reason-card">
				<view class="reason-head">
					<text class="card-title">举报原因</text>
					<text class="reason-tip">请选择至少一项（可多选）</text>
				</view>
				<view class="reason-grid">
					<view
						class="reason-chip"
						v-for="r in reasons"
						:key="r"
						:class="{ 'is-on': selected.includes(r) }"
						@click="toggleReason(r)"
					>
						{{ r }}
					</view>
				</view>
			</view>

			<!-- 描述区卡片 -->
			<view class="card desc-card">
				<text class="card-title">补充说明（选填）</text>
				<view class="textarea-wrap">
					<textarea
						class="textarea"
						v-model="desc"
						:maxlength="200"
						placeholder="请描述具体情况（选填，不超过200字）"
						placeholder-class="textarea-ph"
					/>
					<text class="counter">{{ desc.length }}/200</text>
				</view>
			</view>

			<!-- 提示条 -->
			<view class="tip">
				<text class="tip-text">举报信息将在 24 小时内完成审核处理</text>
			</view>
		</view>

		<!-- 底部提交栏 -->
		<view class="submit-bar">
			<view class="submit-btn" @click="onSubmit">举报</view>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { toastTodo } from '@/utils/toast'
	import { requireLogin } from '@/utils/login-guard'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 被举报帖（mock，后续按 id 拉取）

	// 举报原因选项（mock，与后端枚举对齐前先用设计稿 8 项）
	const reasons = ['垃圾广告', '色情低俗', '诈骗', '引战', '侵权', '联系方式违规', '违法违规', '其他']
	const selected = ref([])
	const desc = ref('')

	function toggleReason(r) {
		const i = selected.value.indexOf(r)
		if (i >= 0) selected.value.splice(i, 1)
		else selected.value.push(r)
	}

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/index/index' })
		})
	}

	function onSubmit() {
		if (!requireLogin('提交举报')) return
		if (!selected.value.length) {
			uni.showToast({ title: '请至少选择一项举报原因', icon: 'none' })
			return
		}
		// mock：后续接入举报提交接口
		toastTodo('提交举报')
	}
</script>

<style lang="scss" scoped>
	.report-submit-page {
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
		padding-bottom: calc(#{$jx-size-save-bar} + #{$jx-space-base} * 2 + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* 被举报帖预览卡（外框圆角 + 左侧橙条，内层承载） */
	.post-preview {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-md;
		box-shadow: $jx-shadow-card;
		overflow: hidden;
		box-sizing: border-box;
	}

	.post-preview__inner {
		display: flex;
		flex-direction: column;
		gap: $jx-space-14;
		padding: $jx-space-md;
		padding-left: $jx-space-grid;
		border-left: $jx-space-xs solid $jx-color-report-post;
		box-sizing: border-box;
	}

	.preview-tag {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.preview-title {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-title;
		line-height: 1.4;
	}

	.preview-meta {
		display: flex;
		align-items: center;
		gap: $jx-space-10;
	}

	.preview-author {
		font-size: $jx-fs-body;
		color: $jx-color-body;
	}

	.preview-dot {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.preview-time {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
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
		gap: $jx-space-base;
	}

	.card-title {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-title;
	}

	/* 原因区 */
	.reason-head {
		display: flex;
		align-items: center;
		justify-content: space-between;
	}

	.reason-tip {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.reason-grid {
		display: flex;
		flex-wrap: wrap;
		gap: $jx-space-14;
	}

	.reason-chip {
		flex: 0 0 calc((100% - #{$jx-space-14}) / 2);
		display: flex;
		align-items: center;
		justify-content: center;
		padding: $jx-space-card $jx-space-base;
		border-radius: $jx-radius-12;
		background: $jx-color-report-chip-off;
		color: $jx-color-body;
		font-size: $jx-fs-subtitle;
		box-sizing: border-box;
	}

	.reason-chip.is-on {
		background: $jx-color-report-accent-bg;
		color: $jx-color-report-accent;
		font-weight: 600;
	}

	/* 描述区 */
	.textarea-wrap {
		display: flex;
		flex-direction: column;
	}

	.textarea {
		width: 100%;
		height: $jx-size-report-textarea;
		background: $jx-color-card-bg;
		border: $jx-border-15 solid $jx-color-report-line;
		border-radius: $jx-radius-sm;
		padding: $jx-space-base;
		font-size: $jx-fs-subtitle;
		color: $jx-color-title;
		box-sizing: border-box;
		line-height: 1.5;
	}

	.textarea-ph {
		font-size: $jx-fs-subtitle;
		color: $jx-color-aux;
	}

	.counter {
		align-self: flex-end;
		margin-top: $jx-space-6;
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	/* 提示条 */
	.tip {
		display: flex;
		align-items: center;
		background: $jx-color-report-accent-soft;
		border-radius: $jx-radius-sm;
		padding: $jx-space-base $jx-space-card;
		box-sizing: border-box;
	}

	.tip-text {
		flex: 1;
		font-size: $jx-fs-body;
		color: $jx-color-report-accent;
		line-height: 1.5;
	}

	/* 底部提交栏 */
	.submit-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		padding: $jx-space-base $jx-space-lg;
		padding-bottom: calc(#{$jx-space-base} + env(safe-area-inset-bottom));
		background: $jx-color-card-bg;
		display: flex;
		align-items: center;
		box-sizing: border-box;
		z-index: $jx-z-fixed;
	}

	.submit-btn {
		flex: 1;
		height: $jx-size-save-bar;
		display: flex;
		align-items: center;
		justify-content: center;
		background: $jx-color-report-accent;
		border-radius: $jx-radius-md;
		font-size: $jx-fs-save;
		font-weight: 600;
		color: $jx-color-white;
	}
</style>
