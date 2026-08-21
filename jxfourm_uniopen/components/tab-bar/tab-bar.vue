<template>
	<!-- 自定义 TabBar（落实 §15.5 + 新版UI：白色圆角药丸 + 中间悬浮发帖按钮） -->
	<!-- 图标用阿里巴巴 IconFont 原始多色 SVG（data-URI，<image> 渲染，保留矢量图标本色）；定义见 utils/iconfont-icons.js -->
	<view class="tab-bar">
		<template v-for="t in tabs" :key="t.key">
			<view
				class="tab-item"
				:class="{ active: current === t.key }"
				@click.stop="onSwitch(t)"
			>
				<image class="tab-icon" :src="tabIcons[current === t.key ? t.active : t.normal]" mode="aspectFit" />
				<text class="tab-label">{{ t.text }}</text>
			</view>
			<!-- 中心占位槽：发布按钮挂在本列（≈40%~60%），几何上绝不压任何 Tab -->
			<view v-if="t.key === 'errand'" class="tab-spacer">
				<!-- 中心发布按钮：icon-weibiaoti-1(e616) 自含蓝圆+白加号，本身就是发布按钮视觉 -->
				<view class="post-btn" @click.stop="onPost">
					<image class="post-icon" :src="tabIcons['icon-weibiaoti-1']" mode="aspectFit" />
				</view>
			</view>
		</template>
	</view>

	<!-- 发布类型选择底部弹层（落实 §9.3 遮罩 rgba(0,0,0,.5) + 弹窗最高档 z-index；自下而上滑入） -->
	<view v-if="showPublish" class="publish-mask" @click.stop="closePublish" />
	<view v-if="showPublish" class="publish-sheet" @click.stop>
		<view class="publish-sheet__handle" />
		<view class="publish-sheet__header">
			<text class="publish-sheet__title">选择发布类型</text>
			<text class="publish-sheet__subtitle">想发点什么？选择对应的类型开始吧</text>
		</view>

		<view class="publish-options">
			<!-- 发布帖子 -->
			<view class="publish-option" hover-class="publish-option--hover" hover-stay-time="80" @click.stop="onPublish('post')">
				<view class="publish-option__icon-wrap publish-option__icon-wrap--post">
					<image class="publish-option__icon" :src="tabIcons['icon-fatie']" mode="aspectFit" />
				</view>
				<view class="publish-option__text">
					<text class="publish-option__name">发布帖子</text>
					<text class="publish-option__desc">图文代笔 · 分享大学生活</text>
				</view>
			</view>

			<!-- 发布跑腿 -->
			<view class="publish-option" hover-class="publish-option--hover" hover-stay-time="80" @click.stop="onPublish('errand')">
				<view class="publish-option__icon-wrap publish-option__icon-wrap--errand">
					<image class="publish-option__icon" :src="tabIcons['icon-pinpai_huzhupingtai']" mode="aspectFit" />
				</view>
				<view class="publish-option__text">
					<text class="publish-option__name">发布跑腿</text>
					<text class="publish-option__desc">悬赏互助 · 请同学帮忙</text>
				</view>
			</view>
		</view>

		<!-- 取消 -->
		<view class="publish-cancel" hover-class="publish-cancel--hover" hover-stay-time="80" @click.stop="closePublish">
			<text class="publish-cancel__text">取消</text>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import tabIcons from '@/utils/iconfont-icons.js'
	import { requireLogin } from '@/utils/login-guard'

	const props = defineProps({
		current: { type: String, default: 'home' }
	})

	// Tab 列表：每个 Tab 配「普通态 / 选中态」两套彩色图标（原始多色，来自 static/iconfont/iconfont.js）
	// 选中=实心蓝版，普通=线稿/黑版。注意命名不一致：首页与普通态/选中态和其他三个 Tab 相反（见下方 per-tab 标注）
	const tabs = [
		{ key: 'home',    text: '首页', pagePath: 'pages/index/index',   normal: 'icon-shouye1', active: 'icon-shouye' },     // 首页：无后缀=蓝(选中)，有后缀=普通
		{ key: 'errand',  text: '跑腿', pagePath: 'pages/errand/errand',   normal: 'icon-huzhu',    active: 'icon-huzhujihua' }, // 跑腿：有后缀=蓝(选中)
		{ key: 'message', text: '消息', pagePath: 'pages/message/message', normal: 'icon-xiaoxi',  active: 'icon-xiaoxi1' },     // 消息：有后缀=蓝(选中)
		{ key: 'mine',    text: '我的', pagePath: 'pages/mine/mine',       normal: 'icon-wode',     active: 'icon-wode1' }       // 我的：有后缀=蓝(选中)
	]

	function onSwitch(t) {
		if (props.current === t.key) return
		uni.switchTab({ url: '/' + t.pagePath })
	}

	// 发布类型底部弹层开关
	const showPublish = ref(false)
	function onPost() {
		if (!requireLogin('发布内容')) return
		showPublish.value = !showPublish.value
	}
	function closePublish() {
		showPublish.value = false
	}
	function onPublish(type) {
		showPublish.value = false
		// 发布落地页已建：帖子→publish-post，跑腿→publish-errand
		const url = type === 'post' ? '/pages/publish-post/publish-post' : '/pages/publish-errand/publish-errand'
		uni.navigateTo({ url })
	}
</script>

<style lang="scss" scoped>
	.tab-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		height: calc(104rpx + env(safe-area-inset-bottom));
		padding-bottom: env(safe-area-inset-bottom);
		display: flex;
		align-items: center;
		background: $jx-color-card-bg;
		border-radius: 24rpx 24rpx 0 0;
		border-top: 1rpx solid $jx-color-hairline;
		box-shadow: $jx-shadow-tabbar;
		box-sizing: border-box;
		z-index: $jx-z-fixed;
	}

	.tab-item {
		flex: 0 0 20%;
		height: 104rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 2rpx;
	}

	.tab-spacer {
		flex: 0 0 20%;
		height: 104rpx;
		position: relative;
	}

	.tab-icon {
		width: 36rpx;
		height: 36rpx;
	}

	.tab-label {
		font-size: $jx-fs-tab;
		line-height: 28rpx;
		color: $jx-color-tab-off;
		font-weight: 500;
	}

	.tab-item.active .tab-label {
		color: $jx-color-primary;
	}

	.post-btn {
		position: absolute;
		left: 50%;
		top: 50%;
		transform: translate(-50%, -50%);
		z-index: 2;
		width: 72rpx;
		height: 72rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		// 图标 icon-weibiaoti-1 自含蓝圆+白加号，本身就是发布按钮视觉，故容器不再铺主色；
		// box-shadow 由容器承载悬浮投影（图标圆略小于容器，阴影呈浮起光晕）
		border-radius: $jx-radius-pill;
		box-shadow: $jx-shadow-post;
	}

	.post-icon {
		// 图标为 1024 圆形，铺满按钮（真机 <image> 对 token 尺寸不生效，硬编码 72rpx）
		width: 72rpx;
		height: 72rpx;
	}

	/* 发布类型选择：遮罩（落实 §9.3 弹窗最高档 / 遮罩 rgba(0,0,0,.5)） */
	.publish-mask {
		position: fixed;
		left: 0;
		right: 0;
		top: 0;
		bottom: 0;
		background: $jx-color-mask;
		z-index: $jx-z-popup;
		animation: publish-mask-in 0.24s ease-out both;
	}

	/* 底部弹层：自底向上滑入（落实 §9.3 弹窗最高档 / 顶部圆角） */
	.publish-sheet {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		z-index: $jx-z-popup;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg $jx-radius-lg 0 0;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-lg $jx-space-lg calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
		box-sizing: border-box;
		animation: publish-sheet-in 0.28s cubic-bezier(0.22, 1, 0.36, 1) both;
	}

	.publish-sheet__handle {
		width: 64rpx;
		height: 8rpx;
		border-radius: $jx-radius-pill;
		background: $jx-color-aux;
		margin: 0 auto $jx-space-lg;
	}

	.publish-sheet__header {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-4;
		margin-bottom: $jx-space-lg;
	}

	.publish-sheet__title {
		font-size: $jx-fs-title;
		color: $jx-color-title;
		font-weight: 700;
	}

	.publish-sheet__subtitle {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.publish-options {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.publish-option {
		display: flex;
		align-items: center;
		padding: $jx-space-base $jx-space-lg;
		border-radius: $jx-radius-md;
		background: $jx-color-card-bg;
	}

	.publish-option--hover {
		background: $jx-color-page-bg;
	}

	.publish-option__icon-wrap {
		flex: 0 0 auto;
		width: $jx-size-icon-80;
		height: $jx-size-icon-80;
		border-radius: $jx-radius-pill;
		display: flex;
		align-items: center;
		justify-content: center;
		margin-right: $jx-space-lg;
	}

	.publish-option__icon-wrap--post {
		background: $jx-color-primary-bg-10;
	}

	.publish-option__icon-wrap--errand {
		background: $jx-color-chip-bg;
	}

	.publish-option__icon {
		width: 44rpx;
		height: 44rpx;
	}

	.publish-option__text {
		display: flex;
		flex-direction: column;
		gap: $jx-space-2;
	}

	.publish-option__name {
		font-size: $jx-fs-body;
		color: $jx-color-title;
		font-weight: 600;
	}

	.publish-option__desc {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	.publish-cancel {
		margin-top: $jx-space-lg;
		height: $jx-size-menu-row;
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: $jx-radius-md;
		background: $jx-color-page-bg;
	}

	.publish-cancel--hover {
		background: $jx-color-chip-bg;
	}

	.publish-cancel__text {
		font-size: $jx-fs-body;
		color: $jx-color-secondary;
		font-weight: 600;
	}

	@keyframes publish-mask-in {
		from { opacity: 0; }
		to   { opacity: 1; }
	}

	@keyframes publish-sheet-in {
		from { transform: translateY(100%); }
		to   { transform: translateY(0); }
	}
</style>
