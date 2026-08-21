<template>
	<!-- 公共顶栏（落实 §15.5 壳组件 / §3.2 自绘导航统一）：
	     - 内部处理状态栏高度适配，页面无需再算 statusBarHeight
	     - 返回按钮点击 emit('back')，由父页决定兜底逻辑（navigateBack / switchTab）
	     - 右侧默认预留系统胶囊占位（capsule-holder）保持标题居中；
	       父页可通过 #right slot 注入自定义内容（如「保存」按钮），此时不渲染占位 -->
	<view class="nav" :class="{ 'nav--white': white }" :style="{ paddingTop: statusBarHeight + 'px' }">
		<view class="top-bar">
			<!-- 无返回按钮时左侧补等宽占位，保证标题屏幕居中（与右侧胶囊对称） -->
			<view v-if="!showBack" class="capsule-holder" />
			<view v-if="showBack" class="back" @click="emit('back')">
				<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
			</view>
			<text class="nav-title">{{ title }}</text>
			<view class="right">
				<slot name="right" />
				<view v-if="!$slots.right" class="capsule-holder" />
			</view>
		</view>
		<view v-if="border" class="nav-border" />
	</view>
</template>

<script setup>
	import iconfontIcons from '@/utils/iconfont-icons.js'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	const props = defineProps({
		// 标题（居中）
		title: { type: String, default: '' },
		// 是否显示返回按钮（tab 页如 我的 / 跑腿互助 传 false）
		showBack: { type: Boolean, default: true },
		// 是否显示底部分隔线
		border: { type: Boolean, default: false },
		// 白底变体（默认页面灰底 $jx-color-page-bg；如 publish-errand 用卡片白底传 true）
		white: { type: Boolean, default: false }
	})

	const emit = defineEmits(['back'])
</script>

<style lang="scss" scoped>
	.nav {
		width: 100%;
		background: $jx-color-page-bg;
		flex-shrink: 0;

		/* 白底变体 */
		&--white {
			background: $jx-color-card-bg;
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

		.right {
			flex-shrink: 0;
			display: flex;
			align-items: center;
			justify-content: flex-end;
		}

		/* 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制，仅占位保持标题居中 */
		.capsule-holder {
			width: $jx-size-capsule-w;
			height: $jx-size-capsule-h;
			flex-shrink: 0;
		}

		.nav-border {
			width: 100%;
			height: $jx-hairline-w;
			background: $jx-color-divider;
		}
	}
</style>
