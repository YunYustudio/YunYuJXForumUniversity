<template>
	<view class="msg-page">
		<!-- 自绘导航栏（tab 页无返回箭头，与首页/跑腿/我的统一） -->
		<app-navbar title="消息通知" :show-back="false" />

		<view class="msg-body">
			<view v-if="!isLogin" class="guest-state">
				<image class="guest-icon" :src="iconfontIcons['icon-lvyou1']" mode="aspectFit" />
				<text class="guest-title">登录后查看消息</text>
				<text class="guest-desc">评论回复、系统通知等消息会显示在这里</text>
				<view class="guest-login" hover-class="guest-login--hover" @click="goLogin">
					<text class="guest-login__text">去登录</text>
				</view>
			</view>

			<template v-else>
			<!-- 分段切换 -->
			<view class="segment">
				<text
					v-for="s in segments"
					:key="s.key"
					class="seg"
					:class="{ active: activeSeg === s.key }"
					@click="onSeg(s.key)"
				>{{ s.label }}</text>
			</view>

			<!-- 通知列表 -->
			<view class="list">
				<view class="item" v-for="n in displayedList" :key="n.id" @click="onTap(n)">
					<view class="avatar" :class="n.avatarCls">{{ n.initial }}</view>
					<view class="body">
						<text class="text">{{ n.text }}</text>
						<text class="time">{{ n.time }}</text>
					</view>
					<view v-if="n.unread" class="dot" />
				</view>
				<view v-if="loading && list.length === 0" class="state">加载中…</view>
				<view v-else-if="error" class="state" @click="reload">加载失败，点击重试</view>
				<view v-else-if="!loading && displayedList.length === 0" class="state">暂无消息</view>
				<view v-else-if="loading" class="state">加载中…</view>
				<view v-else-if="!hasMore" class="state">没有更多了</view>
			</view>
			</template>
		</view>

		<!-- 自绘 TabBar（tabBar.custom=true，微信不渲染原生底栏，每个 tab 页自行渲染） -->
		<tab-bar current="message" />
	</view>
</template>

<script setup>
	import { ref, computed } from 'vue'
	import { onShow, onReachBottom } from '@dcloudio/uni-app'
	import AppNavbar from '@/components/app-navbar.vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { fetchNotifications, markRead } from '@/api/notification'
	import { userStore } from '@/stores/user'
	import { fromNow } from '@/utils/format'

	const isLogin = computed(() => userStore.isLogin)

	const segments = [
		{ key: 'comment', label: '评论' },
		{ key: 'system', label: '系统' }
	]
	const activeSeg = ref('comment')

	// notifyType 取值（DigitalEventConsumer）：like / comment / reply 归「评论」，
	// 其余（system / campus_change / report / post_moderated / post_rejected / post_recalled / comment_deleted）归「系统」。
	const COMMENT_TYPES = ['like', 'comment', 'reply']
	function classifySeg(notifyType) {
		return COMMENT_TYPES.indexOf(notifyType) >= 0 ? 'comment' : 'system'
	}

	// NotificationVO → 列表项
	function mapNotify(n) {
		const seg = classifySeg(n.notifyType)
		const name = n.actorName || '系统'
		return {
			id: n.id,
			initial: (name || '?').charAt(0),
			avatarCls: seg === 'comment' ? 'avatar--comment' : 'avatar--system',
			text: n.content || n.title || '',
			time: fromNow(n.createdAt),
			unread: n.isRead === 0 || n.isRead === '0',
			seg,
			relatedPostId: n.relatedPostId || null,
			_raw: n
		}
	}

	const list = ref([])
	const loading = ref(false)
	const error = ref(false)
	const page = ref(1)
	const hasMore = ref(true)
	const PAGE_SIZE = 20

	const displayedList = computed(() => list.value.filter((n) => n.seg === activeSeg.value))

	async function load(reset) {
		if (!isLogin.value) return
		if (reset) {
			page.value = 1
			hasMore.value = true
		}
		if (loading.value) return
		loading.value = true
		error.value = false
		try {
			const res = await fetchNotifications({ page: page.value, size: PAGE_SIZE })
			const arr = (res && res.list) || []
			const mapped = arr.map(mapNotify)
			if (reset) list.value = mapped
			else list.value = list.value.concat(mapped)
			hasMore.value = !!(res && res.hasMore)
			if (hasMore.value) page.value += 1
		} catch (e) {
			error.value = true
		} finally {
			loading.value = false
		}
	}

	function reload() {
		load(true)
	}

	function goLogin() {
		uni.navigateTo({ url: '/pages/login/login' })
	}

	function onSeg(key) {
		if (activeSeg.value === key) return
		activeSeg.value = key
		// 首次切到某段若列表为空（只拉过一次全量），补拉
		if (displayedList.value.length === 0 && !loading.value && hasMore.value) {
			load(false)
		}
	}

	async function onTap(n) {
		// 未读 → 标记已读（乐观更新）
		if (n.unread) {
			n.unread = false
			try {
				await markRead(n.id)
			} catch (e) {
				n.unread = true
			}
		}
		// 关联帖子 → 跳详情
		if (n.relatedPostId) {
			uni.navigateTo({ url: '/pages/post/post?id=' + n.relatedPostId })
		}
	}

	onShow(() => {
		if (isLogin.value) {
			if (!loading.value) reload()
		} else {
			list.value = []
			error.value = false
			hasMore.value = true
		}
	})
	onReachBottom(() => {
		if (isLogin.value && !loading.value && hasMore.value) load(false)
	})
</script>

<style lang="scss" scoped>
	.msg-page {
		min-height: 100vh;
		display: flex;
		flex-direction: column;
		background: $jx-color-page-bg;
	}

	.msg-body {
		flex: 1;
		padding: $jx-space-lg $jx-space-lg 220rpx;
		box-sizing: border-box;
	}

	.guest-state {
		min-height: 480rpx;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		padding: $jx-space-lg;
		box-sizing: border-box;
	}

	.guest-icon {
		width: 96rpx;
		height: 96rpx;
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

	.segment {
		display: flex;
		background: $jx-color-primary-bg;
		border-radius: $jx-radius-pill;
		padding: 6rpx;
		margin-bottom: $jx-space-lg;
	}

	.seg {
		flex: 1;
		text-align: center;
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		padding: 14rpx 0;
		border-radius: $jx-radius-pill;

		&.active {
			background: $jx-color-card-bg;
			color: $jx-color-primary;
			font-weight: 600;
			box-shadow: $jx-shadow-card;
		}
	}

	.list {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-base $jx-space-lg;
	}

	.item {
		display: flex;
		align-items: center;
		padding: $jx-space-base 0;
		border-bottom: 1rpx solid $jx-color-hairline;

		&:last-child {
			border-bottom: none;
		}
	}

	.avatar {
		width: 72rpx;
		height: 72rpx;
		border-radius: 50%;
		color: $jx-color-white;
		font-size: 30rpx;
		display: flex;
		align-items: center;
		justify-content: center;
		margin-right: $jx-space-base;
		flex-shrink: 0;
	}

	.avatar--comment {
		background: $jx-color-primary;
	}

	.avatar--system {
		background: $jx-color-avatar-anon;
	}

	.body {
		flex: 1;
		display: flex;
		flex-direction: column;
		min-width: 0;
	}

	.text {
		font-size: $jx-fs-body;
		color: $jx-color-title;
		line-height: 1.5;
	}

	.time {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
		margin-top: 6rpx;
	}

	.dot {
		width: 16rpx;
		height: 16rpx;
		border-radius: 50%;
		background: $jx-color-unread;
		margin-left: $jx-space-sm;
		flex-shrink: 0;
	}

	.state {
		text-align: center;
		color: $jx-color-aux;
		font-size: $jx-fs-aux;
		padding: $jx-space-lg 0;
	}
</style>
