<template>
	<view class="mine-page">
		<!-- 自定义顶栏 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<text class="title">我的</text>
			</view>
		</view>

		<view class="content">
			<view v-if="!isLogin" class="guest-state">
				<image class="guest-icon" src="/static/logo.png" mode="aspectFit" />
				<text class="guest-title">请登录</text>
				<text class="guest-desc">登录后查看个人主页、帖子、收藏等内容</text>
				<view class="guest-login" hover-class="guest-login--hover" @click="goLogin">
					<text class="guest-login__text">去登录</text>
				</view>
			</view>

			<template v-else>
			<!-- 用户卡 -->
			<view class="user-card">
				<view class="user-row">
					<view class="avatar">
						<image v-if="userInfo && userInfo.avatar" class="avatar-img" :src="userInfo.avatar" mode="aspectFill" />
						<image v-else class="avatar-img avatar-logo" src="/static/logo.png" mode="aspectFit" />
					</view>
					<view class="u-info">
						<text class="u-nick" @click="onNickTap">{{ nickName }}</text>
						<view class="u-school" @click="onSwitchSchool">
							<text class="u-school-text">{{ schoolText }}</text>
							<text class="u-switch">切换学校</text>
							<image class="u-switch-arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
						</view>
					</view>
					<view class="u-home" @click="onHome">我的主页</view>
				</view>

				<view class="divider" />

				<view class="stats">
					<view class="stat" v-for="s in stats" :key="s.label" @click="onStat(s)">
						<text class="stat-num">{{ s.num }}</text>
						<text class="stat-label">{{ s.label }}</text>
					</view>
				</view>
			</view>

			<!-- 论坛通知群入口条：统计卡下方，点击浮出二维码 -->
			<view v-if="groupQr.available" class="forum-group-bar" hover-class="forum-group-bar--pressed" hover-stay-time="80" @click="showForumGroupQr">
				<image class="forum-group-bar__icon" :src="iconfontIcons['icon-shoushi_shouzhi_you']" mode="aspectFit" />
				<text class="forum-group-bar__text">{{ groupQr.description || '加入论坛通知群，获取最新动态' }}</text>
				<view class="forum-group-bar__btn">加入</view>
			</view>
			<!-- 功能入口 -->
			<view class="grid">
				<view
					class="grid-item"
					v-for="g in grid"
					:key="g.name"
					@click="onEntry(g)"
				>
					<view class="grid-icon-wrap">
						<image class="grid-icon" :src="g.icon" mode="aspectFit" />
						<view v-if="g.badge" class="grid-badge" />
					</view>
					<text class="grid-name">{{ g.name }}</text>
				</view>
			</view>

			<!-- 菜单列表 -->
			<view class="menu">
				<view
					class="menu-item"
					v-for="(m, i) in menus"
					:key="m"
					:class="{ 'no-border': i === menus.length - 1 }"
					@click="onMenu(m)"
				>
					<text class="menu-text">{{ m }}</text>
					<image class="menu-arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
				</view>
			</view>

			<!-- 退出登录（仅登录态显示） -->
			<view v-if="userStore.isLogin" class="logout" @click="onLogout">
				<text class="logout-text">退出登录</text>
			</view>
			</template>
		</view>

		<tab-bar current="mine" />

		<!-- 论坛通知群二维码：从底部浮起的图片（无卡片/无弹窗感），长按识别加群 -->
		<view v-if="forumQrVisible" class="forum-qr-overlay" @click="closeForumQr" @touchmove.stop.prevent="noop">
			<view class="forum-qr-float" @click.stop="noop">
				<view class="forum-qr-float__image-wrap">
					<image v-if="!forumQrLoadFailed" class="forum-qr-float__image" :src="groupQrImageUrl" mode="aspectFit" show-menu-by-longpress @error="onForumQrError" />
					<view v-else class="forum-qr-float__error">二维码暂时无法加载</view>
				</view>
				<text class="forum-qr-float__title">{{ groupQr.name || '论坛通知群' }}</text>
				<text class="forum-qr-float__hint">长按二维码识别加群 · 点击空白关闭</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, computed } from 'vue'
	import { onShow } from '@dcloudio/uni-app'
import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'
	import { fetchMyPosts, fetchFavorites, fetchMyLiked, fetchEarnedLikes } from '@/api/post'
	import { fetchRunnerProfile } from '@/api/runner'
	import { fetchGroupQr } from '@/api/qrConfig'
	import { resolveBaseUrl } from '@/constants/env'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { requireLogin } from '@/utils/login-guard'
	import { openPrivacyContract } from '@/utils/privacy'

	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	const userInfo = computed(() => userStore.userInfo)
	const isLogin = computed(() => userStore.isLogin)
	const nickName = computed(() => (userInfo.value && userInfo.value.nickname) || '点击登录')

	function findCampusName(campusId) {
		if (!campusId) return ''
		const tree = appStore.schoolTree || []
		for (const s of tree) {
			for (const c of s.campuses || []) {
				if (c.id === campusId) return s.name + ' · ' + c.name
			}
		}
		return ''
	}
	const schoolText = computed(() => {
		const fromTree = findCampusName(userInfo.value && userInfo.value.campusId)
		if (fromTree) return fromTree
		if (userInfo.value && userInfo.value.campusId) return '已选校区'
		return '未选择校区'
	})

	const stats = ref([
		{ num: '0', label: '帖子' },
		{ num: '—', label: '获赞' },
		{ num: '—', label: '点赞' },
		{ num: '0', label: '收藏' }
	])
	const groupQr = ref({ available: false })
	const forumQrVisible = ref(false)
	const forumQrLoadFailed = ref(false)
	// 后端返回相对路径 /uploads/...，需拼网关 BaseURL 才能显示（与首页轮播图同规则）
	const groupQrImageUrl = computed(() => {
		const url = groupQr.value.qrImageUrl
		if (!url) return ''
		return url.startsWith('http') ? url : encodeURI(resolveBaseUrl() + url)
	})
	async function loadGroupQr() {
		if (!isLogin.value) return
		const u = userInfo.value || {}
		try {
			groupQr.value = await fetchGroupQr({ type: 'forum_group', schoolId: u.schoolId, campusId: u.campusId }) || { available: false }
		} catch (e) {
			groupQr.value = { available: false }
		}
	}
	function showForumGroupQr() { if (!groupQr.value.available) return; forumQrVisible.value = true; forumQrLoadFailed.value = false }
	function closeForumQr() { forumQrVisible.value = false }
	function onForumQrError() { forumQrLoadFailed.value = true }
	function noop() {}

	async function loadStats() {
		// 游客不拉统计（涉及用户私有数据，§5.3 游客短路）
		if (!userStore.isLogin) return
		try {
			const [mine, earned, liked, fav] = await Promise.all([
				fetchMyPosts(1, 1).catch(() => null),
				fetchEarnedLikes().catch(() => null),
				fetchMyLiked(1, 1).catch(() => null),
				fetchFavorites(1, 1).catch(() => null)
			])
			if (mine && typeof mine.total !== 'undefined') stats.value[0].num = String(mine.total)
			if (earned != null) stats.value[1].num = String(earned)
			if (liked && typeof liked.total !== 'undefined') stats.value[2].num = String(liked.total)
			if (fav && typeof fav.total !== 'undefined') stats.value[3].num = String(fav.total)
		} catch (e) {
			// 保留默认 0
		}
	}

	onShow(() => {
		if (!isLogin.value) {
			groupQr.value = { available: false }
			forumQrVisible.value = false
			return
		}
		loadStats()
		loadGroupQr()
	})

	const grid = [
		{ name: '跑腿员中心', icon: iconfontIcons['icon-shouyi'], url: '/pages/runner-home/runner-home' },
		{ name: '最近动态', icon: iconfontIcons['icon-lishijilu'], url: '/pages/recent-view/recent-view' },
		{ name: '举报封禁', icon: iconfontIcons['icon-jubaotousu'], url: '/pages/report-list/report-list' },
		{ name: '官方反馈', icon: iconfontIcons['icon-guanfang'] },
		{ name: '优惠券', icon: iconfontIcons['icon-youhuijuan'], badge: true },
		{ name: '活动入口', icon: iconfontIcons['icon-weihuodong'], badge: true, url: '/pages/activity-list/activity-list' }
	]

	const menus = ['校园服务', '论坛规范', '用户协议', '隐私政策']

	function onSwitchSchool() {
		uni.navigateTo({ url: '/pages/school-select/school-select' })
	}
	function onHome() {
		if (!requireLogin('查看个人主页')) return
		uni.navigateTo({ url: '/pages/profile/profile' })
	}
	// 昵称区：未登录 → 跳登录页；已登录 → 进我的主页
	function onNickTap() {
		if (!userStore.isLogin) {
			uni.navigateTo({ url: '/pages/login/login' })
		} else {
			onHome()
		}
	}
	function goLogin() {
		uni.navigateTo({ url: '/pages/login/login' })
	}
	// 退出登录（清本地 + 广播登出，静默重登不触发；下次启动才自动登录）
	function onLogout() {
		uni.showModal({
			title: '退出登录',
			content: '确定要退出当前账号吗？',
			success: (res) => {
				if (res.confirm) {
					userStore.logout()
					uni.showToast({ title: '已退出登录', icon: 'none' })
				}
			}
		})
	}
	function onStat(s) {
		if (!requireLogin('查看个人数据')) return
		if (s.label === '帖子' || s.label === '获赞') {
			uni.navigateTo({ url: '/pages/profile/profile?tab=posts' })
			return
		}
		if (s.label === '点赞') {
			uni.navigateTo({ url: '/pages/profile/profile?tab=liked' })
			return
		}
		if (s.label === '收藏') {
			uni.navigateTo({ url: '/pages/favorite/favorite' })
		}
	}
	function onEntry(g) {
		if (g.name === '跑腿员中心') {
			onRunnerCenter()
			return
		}
		if (g.name === '最近动态' && !requireLogin('查看最近动态')) return
		if (g.url) {
			uni.navigateTo({ url: g.url })
		} else {
			uni.showToast({ title: g.name + '暂未开放', icon: 'none' })
		}
	}

	// 跑腿员中心入口：先校验跑腿员身份（校园认证 approved）再决定去向——
	// 已是跑腿员 → runner-home；否则 → 认证中心 runner-certify-center
	async function onRunnerCenter() {
		if (!requireLogin('进入跑腿员中心')) return
		uni.showLoading({ title: '校验身份…', mask: true })
		try {
			const profile = await fetchRunnerProfile()
			const certified = !!(profile && profile.certifyStatus === 'approved')
			uni.navigateTo({
				url: certified
					? '/pages/runner-home/runner-home'
					: '/pages/runner-certify-center/runner-certify-center'
			})
		} catch (e) {
			uni.showToast({ title: '身份校验失败，请稍后重试', icon: 'none' })
		} finally {
			uni.hideLoading()
		}
	}
	function onMenu(m) {
		if (m === '论坛规范') {
			uni.navigateTo({ url: '/pages/forum-rules/forum-rules' })
			return
		}
		// 用户协议 / 隐私政策：直接打开微信官方审核通过的《用户隐私保护指引》详情页
		if (m === '用户协议' || m === '隐私政策') {
			openPrivacyContract().catch(() => {
				uni.showToast({ title: '无法打开隐私指引，请在小程序内重试', icon: 'none' })
			})
			return
		}
		uni.showToast({ title: m + '暂未开放', icon: 'none' })
	}
</script>

<style lang="scss" scoped>
	.mine-page {
		min-height: 100vh;
		padding-bottom: $jx-size-bottom-pad;
		box-sizing: border-box;
		background: $jx-color-page-bg;
	}

	.nav {
		width: 100%;
		background: $jx-color-page-bg;
	}

	.top-bar {
		width: 100%;
		height: $jx-size-nav;
		display: flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
	}

	.title {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.content {
		display: flex;
		flex-direction: column;
		gap: $jx-space-lg;
		padding: $jx-space-lg;
		box-sizing: border-box;
	}

	.guest-state {
		min-height: 560rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding: $jx-space-lg;
		box-sizing: border-box;
	}

	.guest-icon {
		width: 112rpx;
		height: 112rpx;
		margin-bottom: $jx-space-base;
	}

	.guest-title {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-title;
	}

	.guest-desc {
		margin-top: $jx-space-sm;
		font-size: $jx-fs-aux;
		line-height: 1.5;
		text-align: center;
		color: $jx-color-aux;
	}

	.guest-login {
		min-width: 200rpx;
		height: 72rpx;
		margin-top: $jx-space-lg;
		border-radius: $jx-radius-pill;
		display: flex;
		align-items: center;
		justify-content: center;
		background: $jx-color-primary;
	}

	.guest-login--hover {
		opacity: 0.86;
	}

	.guest-login__text {
		font-size: $jx-fs-body;
		font-weight: 600;
		color: $jx-color-white;
	}

	.user-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-md;
		box-sizing: border-box;
	}

	.user-row {
		display: flex;
		align-items: center;
	}

	.avatar {
		width: $jx-size-avatar-lg;
		height: $jx-size-avatar-lg;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-avatar;
		font-weight: 600;
		display: flex;
		align-items: center;
		justify-content: center;
		overflow: hidden;
		flex-shrink: 0;
	}

	.avatar-img {
		width: 100%;
		height: 100%;
	}

	.avatar-logo {
		background: $jx-color-white;
	}

	.u-info {
		flex: 1;
		margin-left: $jx-space-lg;
		min-width: 0;
	}

	.u-nick {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-title;
	}

	.u-school {
		display: flex;
		align-items: center;
		margin-top: $jx-space-xs;
	}

	.u-school-text {
		font-size: $jx-fs-aux;
		color: $jx-color-body;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.u-switch {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-primary;
		margin-left: $jx-space-xs;
		flex-shrink: 0;
	}

	.u-switch-arrow {
		width: $jx-size-icon-20;
		height: $jx-size-icon-20;
		margin-left: $jx-space-2;
		flex-shrink: 0;
	}

	.u-home {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
		flex-shrink: 0;
		margin-left: $jx-space-base;
	}

	.divider {
		height: $jx-hairline-w;
		background: $jx-color-hairline;
		margin: $jx-space-lg 0;
	}

	.stats {
		display: flex;
	}

	.stat {
		flex: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
	}

	.stat-num {
		font-size: $jx-fs-stat;
		font-weight: 600;
		color: $jx-color-title;
	}

	.stat-label {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
		margin-top: $jx-space-6;
	}

	.grid {
		display: flex;
		flex-wrap: wrap;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-lg $jx-space-xs;
		box-sizing: border-box;
	}

	/* ===== 论坛通知群入口条（统计卡下方） ===== */
	.forum-group-bar {
		display: flex;
		align-items: center;
		gap: $jx-space-sm;
		padding: $jx-space-sm $jx-space-md;
		border-radius: $jx-radius-md;
		background: $jx-color-primary-bg-12;
		box-sizing: border-box;
	}
	.forum-group-bar--pressed { opacity: 0.75; }
	.forum-group-bar__icon { width: $jx-size-icon-36; height: $jx-size-icon-36; flex-shrink: 0; }
	.forum-group-bar__text { flex: 1; color: $jx-color-primary; font-size: $jx-fs-aux; }
	.forum-group-bar__btn {
		flex-shrink: 0;
		padding: $jx-space-xs $jx-space-base;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-aux-sm;
		font-weight: 600;
	}

	/* ===== 论坛群二维码：从底部浮起的图片（无卡片/无弹窗感），长按识别加群 ===== */
	.forum-qr-overlay {
		position: fixed;
		top: 0;
		left: 0;
		right: 0;
		bottom: 0;
		background: rgba(0, 0, 0, 0.65);
		z-index: 9999;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: flex-end;
		animation: forumQrFadeIn 0.2s ease;
	}
	@keyframes forumQrFadeIn {
		from { opacity: 0; }
		to { opacity: 1; }
	}
	.forum-qr-float {
		position: relative;
		width: 100%;
		display: flex;
		flex-direction: column;
		align-items: center;
		/* 底部留出 tab-bar + 安全区 + 适当间距 */
		padding-bottom: calc(180rpx + env(safe-area-inset-bottom));
		animation: forumQrFloatUp 0.5s cubic-bezier(0.32, 0.72, 0, 1);
	}
	@keyframes forumQrFloatUp {
		from { transform: translateY(100vh); opacity: 0; }
		to { transform: translateY(0); opacity: 1; }
	}
	.forum-qr-float__image-wrap {
		width: 360rpx;
		height: 360rpx;
		border-radius: 20rpx;
		overflow: hidden;
		background: #fff;
		box-shadow: 0 20rpx 60rpx rgba(0, 0, 0, 0.35);
		flex-shrink: 0;
	}
	.forum-qr-float__image { width: 100%; height: 100%; display: block; }
	.forum-qr-float__error {
		width: 100%;
		height: 100%;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: 24rpx;
		color: #94a3b8;
	}
	.forum-qr-float__title {
		margin-top: 24rpx;
		font-size: 30rpx;
		font-weight: 600;
		color: #fff;
		text-align: center;
		max-width: 560rpx;
		line-height: 1.4;
		word-break: break-all;
		text-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.3);
	}
	.forum-qr-float__hint {
		margin-top: 10rpx;
		font-size: 22rpx;
		color: rgba(255, 255, 255, 0.75);
		text-align: center;
		line-height: 1.5;
		white-space: nowrap;
	}

	.grid-item {
		width: 33.33%;
		min-height: $jx-size-mine-grid-item;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		margin-bottom: $jx-space-base;
	}

	.grid-item:nth-child(n + 4) {
		margin-bottom: 0;
	}

	.grid-icon-wrap {
		position: relative;
		width: $jx-size-icon-56;
		height: $jx-size-icon-56;
		margin-bottom: $jx-space-xs;
	}

	.grid-icon {
		width: 100%;
		height: 100%;
	}

	.grid-badge {
		position: absolute;
		top: -$jx-space-2;
		right: -$jx-space-2;
		width: $jx-size-badge-sm;
		height: $jx-size-badge-sm;
		border-radius: $jx-radius-pill;
		background: $jx-color-unread;
		border: $jx-hairline-w solid $jx-color-white;
		box-sizing: border-box;
	}

	.grid-name {
		font-size: $jx-fs-aux;
		font-weight: 500;
		line-height: 1.4;
		color: $jx-color-secondary;
	}

	.menu {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: 0 $jx-space-md;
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

	.menu-arrow {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}

	.logout {
		display: flex;
		align-items: center;
		justify-content: center;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		height: $jx-size-menu-row;
		box-sizing: border-box;
	}

	.logout-text {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-danger;
	}
</style>
