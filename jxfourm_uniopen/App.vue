<script>
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'

	export default {
		onLaunch: function() {
			// 游客优先：无 token 不自动登录（首次进入为游客）；有 token 恢复会话。
			// 需要登录时由用户主动进入登录页（pages/login/login）。
			userStore.init().catch(() => {})
			appStore.fetchConfig().catch(() => {})
			appStore.fetchSchoolTree().catch(() => {})
		},
		onShow: function() {},
		onHide: function() {}
	}
</script>

<style lang="scss">
	/* ============ 全局基座（落实 §15.3：兜底背景 / 字体 / reset） ============ */
	/* 所有页面背景统一由此处兜底，页面内无需单独设背景色 */
	page {
		background-color: $jx-color-page-bg;
		color: $jx-color-title;
		font-family: "Noto Sans SC", system-ui, -apple-system, "PingFang SC", sans-serif;
		font-size: 24rpx;
		box-sizing: border-box;
		-webkit-font-smoothing: antialiased;
	}

	view,
	text,
	image,
	scroll-view,
	swiper,
	button,
	input,
	textarea {
		box-sizing: border-box;
	}

	/* 去掉原生按钮默认边框/背景，便于自定义 */
	button::after {
		border: none;
	}
</style>
