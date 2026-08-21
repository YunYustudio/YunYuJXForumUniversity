<template>
	<view class="index-page">
		<!-- 自定义顶栏 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<image class="logo" :src="logoSrc" mode="aspectFit" @error="onLogoError" />
				<text class="forum-name">{{ forumName }}</text>
				<view class="search-box" @click="onSearch">
					<image class="search-icon" :src="iconfontIcons['icon-search']" mode="aspectFit" />
					<text class="search-ph">搜索帖子 / 用户</text>
				</view>
			</view>
		</view>

		<view class="content">
			<!-- 热榜（真实热帖标题轮播） -->
			<jx-hot-list :list="hotTitles" @click="onHotClick" />

			<!-- 轮播（后端运营图片轮播，空则整层隐藏） -->
			<view class="banner-wrap" v-if="banners.length>0">
				<swiper class="banner" :indicator-dots="false" :autoplay="banners.length>1" :interval="4000" :duration="300" circular @change="onBannerChange">
					<swiper-item v-for="(b, idx) in banners" :key="b.id" @click="onBannerTap(b)">
						<image class="banner-img" :src="b.imageUrl" mode="aspectFill" />
					</swiper-item>
				</swiper>
				<view class="banner-dots" v-if="banners.length>1">
					<view v-for="(b, idx) in banners" :key="idx" class="dot" :class="{ active: bannerIndex === idx }" />
				</view>
			</view>

			<!-- 板块频道 -->
			<scroll-view class="channels" scroll-x :show-scrollbar="false">
				<view
					v-for="c in channels"
					:key="c.key"
					class="channel"
					:class="{ active: activeChannel === c.key }"
					@click="onChannel(c)"
				>
					<text class="channel-text">{{ c.name }}</text>
					<view v-if="activeChannel === c.key" class="channel-line" />
				</view>
				<view class="channel more" @click="onMoreChannels">
					<text class="channel-text">更多</text>
					<image class="channel-arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
				</view>
			</scroll-view>

			<!-- 帖子流 -->
			<view class="post-list">
				<post-card
					v-for="p in posts"
					:key="p.id"
					:post="p"
					@click="onOpenPost"
					@like="onPostLike"
					@comment="onPostComment"
					@favorite="onPostFavorite"
					@more="onPostMore"
				/>
			</view>

			<!-- 状态：加载中 / 空 / 错误 / 加载更多 -->
			<view v-if="loading && posts.length === 0" class="state">
				<text class="state-text">加载中…</text>
			</view>
			<view v-else-if="error" class="state" @click="reload">
				<text class="state-text">加载失败，点击重试</text>
			</view>
			<view v-else-if="!loading && posts.length === 0" class="state">
				<text class="state-text">暂无帖子，快来发布第一篇吧</text>
			</view>
			<view v-else-if="loading" class="state">
				<text class="state-text">加载中…</text>
			</view>
			<view v-else-if="!hasMore" class="state">
				<text class="state-text">没有更多了</text>
			</view>
		</view>

		<tab-bar current="home" />
	</view>
</template>

<script setup>
	import { ref, onMounted, computed, watch } from 'vue'
	import { onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { fetchFeed } from '@/api/feed'
	import { fetchBoards } from '@/api/board'
	import { fetchBanners } from '@/api/banner'
	import { resolveBaseUrl } from '@/constants/env'
	import { fetchTrending } from '@/api/post'
	import { likePost, unlikePost, favoritePost, unfavoritePost } from '@/api/post'
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'
	import { fromNow } from '@/utils/format'
	import { requireLogin } from '@/utils/login-guard'
	import JxHotList from '@/components/hot-list/hot-list.vue'
	import PostCard from '@/components/post-card/post-card.vue'
	import TabBar from '@/components/tab-bar/tab-bar.vue'

	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 顶栏品牌：优先读取云配置（appStore.brandName / logoUrl 已含空值回退与相对 URL 拼网关）
	const forumName = computed(() => appStore.brandName)
	const logoSrc = ref(appStore.logoUrl)
	watch(() => appStore.logoUrl, (v) => { logoSrc.value = v })
	// 远程 logo 加载失败时回退本地静态图标，防止裂图
	function onLogoError() {
		logoSrc.value = '/static/logo.png'
	}

	const banners = ref([])
	const bannerIndex = ref(0)
	function onBannerChange(e) {
		bannerIndex.value = e.detail.current
	}

	async function loadBanners() {
		try {
			const list = await fetchBanners()
			banners.value = (list || []).map((b) => ({
				id: b.id,
				title: b.title,
				imageUrl: b.imageUrl && /^https?:\/\//i.test(b.imageUrl)
					? b.imageUrl
					: b.imageUrl
						? encodeURI(resolveBaseUrl() + b.imageUrl)
						: '',
				linkType: b.linkType || 'none',
				linkUrl: b.linkUrl || ''
			}))
		} catch (e) {
			banners.value = []
		}
	}

	// tabBar 页需 switchTab，其余常规页 navigateTo
	const TAB_PAGE_PATHS = ['/pages/index/index', '/pages/errand/errand', '/pages/message/message', '/pages/mine/mine']

	function onBannerTap(b) {
		if (!b || b.linkType === 'none' || !b.linkUrl) return
		if (b.linkType === 'post') {
			uni.navigateTo({ url: `/pages/post/post?id=${encodeURIComponent(b.linkUrl)}` })
			return
		}
		if (b.linkType === 'external') {
			const url = b.linkUrl.trim()
			if (/^https?:\/\//i.test(url)) {
				uni.navigateTo({ url: `/pages/webview/webview?url=${encodeURIComponent(url)}` })
			} else {
				uni.showToast({ title: '链接格式不正确', icon: 'none' })
			}
			return
		}
		// page：小程序内部页面（可带参）
		const raw = b.linkUrl.trim()
		const qIdx = raw.indexOf('?')
		const pathOnly = qIdx === -1 ? raw : raw.slice(0, qIdx)
		if (TAB_PAGE_PATHS.includes(pathOnly)) {
			uni.switchTab({ url: pathOnly })
		} else {
			uni.navigateTo({ url: raw.startsWith('/') ? raw : `/${raw}` })
		}
	}

	// 频道行 = 「全部」+ 后端返回的前五个板块，末尾固定为「更多」。
	// 频道 key：'all' = 全部帖子（不带 boardId 拉全站流）；其余为板块 id。
	const channels = ref([])
	// 全量板块映射（boardId → 板块名），供帖子卡左上角 # 标签解析真实板块
	const boardMap = ref({})
	const activeChannel = ref('all')
	async function loadChannels() {
		try {
			const list = await fetchBoards()
			const top = (list || []).slice(0, 5).map((board) => ({
				key: board.id,
				name: board.title
			}))
			channels.value = [{ key: 'all', name: '全部' }].concat(top)
			boardMap.value = {}
			;(list || []).forEach((board) => {
				boardMap.value[board.id] = board.title
			})
			if (!channels.value.some((channel) => channel.key === activeChannel.value)) {
				activeChannel.value = channels.value.length ? channels.value[0].key : 'all'
			}
		} catch (e) {
			channels.value = []
			boardMap.value = {}
			activeChannel.value = 'all'
		}
	}
	function onChannel(c) {
		activeChannel.value = c.key
		reload()
	}

	// 热榜标题（真实热帖）
	const hotTitles = ref([])
	function onHotClick() {
		// 热榜点击：进入今日热榜榜单页
		uni.navigateTo({ url: '/pages/hot-list/hot-list' })
	}

	// 帖子流
	const posts = ref([])
	const loading = ref(false)
	const error = ref(false)
	const page = ref(1)
	const hasMore = ref(true)
	const PAGE_SIZE = 20

	function effectiveIds() {
		const schoolId = userStore.schoolId || appStore.selectedSchoolId
		const campusId = userStore.campusId || appStore.selectedCampusId
		return { schoolId, campusId }
	}

	function mapPost(p) {
		p = p || {}
		return {
			id: p.id,
			author: p.author ? p.author.nickname : '匿名',
			avatar: p.author ? p.author.avatar : '',
			anonymous: false,
			time: fromNow(p.createdAt),
			title: p.title,
			body: p.summary || '',
			images: Array.isArray(p.images) ? p.images : [],
			tag: boardMap.value[p.boardId] || '论坛',
			liked: !!p.liked,
			favorited: !!p.favorited,
			likeCount: p.likeCount || 0,
			commentCount: p.commentCount || 0
			// 注意：PostVO 无 favoriteCount 字段（仅 likeCount/commentCount/viewCount），
			// 收藏数后端列表不回传，卡片只展示收藏状态图标。
		}
	}

	async function load(reset) {
		if (reset) {
			page.value = 1
			hasMore.value = true
		}
		if (loading.value) return
		loading.value = true
		error.value = false
		try {
			const { schoolId, campusId } = effectiveIds()
			const res = await fetchFeed({
				schoolId,
				campusId,
				boardId: activeChannel.value === 'all' ? null : activeChannel.value,
				page: page.value,
				size: PAGE_SIZE
			})
			const list = (res && res.list) || []
			const mapped = list.map(mapPost)
			if (reset) posts.value = mapped
			else posts.value = posts.value.concat(mapped)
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

	// 触底加载更多
	onReachBottom(() => {
		if (!loading.value && hasMore.value) load(false)
	})
	// 下拉刷新
	onPullDownRefresh(async () => {
		try {
			await loadChannels()
			await load(true)
			loadBanners()
		} finally {
			uni.stopPullDownRefresh()
		}
	})

	async function loadTrending() {
		try {
			const { campusId } = effectiveIds()
			const list = await fetchTrending(campusId, 5)
			hotTitles.value = (list || []).map((p) => p.title).filter(Boolean)
		} catch (e) {
			hotTitles.value = []
		}
	}

	function onSearch() {
		uni.navigateTo({ url: '/pages/search/search' })
	}
	function onMoreChannels() {
		uni.navigateTo({ url: '/pages/board/board' })
	}

	function onOpenPost(p) {
		uni.navigateTo({ url: '/pages/post/post?id=' + p.id })
	}
	function onPostComment(p) {
		if (!requireLogin('发表评论')) return
		uni.navigateTo({ url: '/pages/post/post?id=' + p.id })
	}
	function onPostMore(p) {
		uni.navigateTo({ url: '/pages/post/post?id=' + p.id })
	}
	async function onPostLike(p) {
		if (!requireLogin('点赞帖子')) return
		const willLike = !p.liked
		p.liked = willLike
		p.likeCount += willLike ? 1 : -1
		try {
			if (willLike) await likePost(p.id)
			else await unlikePost(p.id)
		} catch (e) {
			p.liked = !willLike
			p.likeCount += willLike ? -1 : 1
		}
	}
	async function onPostFavorite(p) {
		if (!requireLogin('收藏帖子')) return
		const willFav = !p.favorited
		p.favorited = willFav
		try {
			if (willFav) await favoritePost(p.id)
			else await unfavoritePost(p.id)
		} catch (e) {
			p.favorited = !willFav
		}
	}

	onMounted(async () => {
		await loadChannels()
		load(true)
		loadTrending()
		loadBanners()
	})
</script>

<style lang="scss">
	.index-page {
		min-height: 100vh;
		padding-bottom: 220rpx;
		box-sizing: border-box;
		background: $jx-color-page-bg;
	}

	.nav {
		width: 100%;
		background: $jx-color-page-bg;
	}

	.top-bar {
		width: 100%;
		height: 88rpx;
		background: $jx-color-page-bg;
		display: flex;
		align-items: center;
		gap: 12rpx;
		padding: 0 24rpx;
		padding-right: 200rpx;
		box-sizing: border-box;
	}

	.logo {
		width: 44rpx;
		height: 44rpx;
		border-radius: 50%;
		background: $jx-color-primary;
		flex-shrink: 0;
	}

	.forum-name {
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
		flex-shrink: 0;
	}

	.search-box {
		flex: 1;
		height: 64rpx;
		background: $jx-color-search-bg;
		border-radius: $jx-radius-pill;
		padding: 0 20rpx;
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.search-icon {
		width: 24rpx;
		height: 24rpx;
	}

	.search-ph {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	.content {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
		padding: 16rpx 24rpx 0;
	}

	.banner-wrap {
		position: relative;
		width: 100%;
		height: 168rpx;
		border-radius: $jx-radius-lg;
		overflow: hidden;
	}

	.banner {
		width: 100%;
		height: 100%;
	}

	.banner-img {
		width: 100%;
		height: 100%;
		display: block;
		background: $jx-color-card-bg;
	}

	.banner-dots {
		position: absolute;
		left: 24rpx;
		bottom: 16rpx;
		display: flex;
		gap: 8rpx;
		z-index: 3;
	}

	.dot {
		width: 8rpx;
		height: 8rpx;
		border-radius: 50%;
		background: rgba($jx-color-white, 0.5);
	}

	.dot.active {
		width: 20rpx;
		border-radius: 4rpx;
		background: $jx-color-white;
	}

	.channels {
		width: 100%;
		height: 56rpx;
		white-space: nowrap;
	}

	.channel {
		display: inline-flex;
		align-items: center;
		justify-content: center;
		height: 56rpx;
		padding: 0 18rpx;
		box-sizing: border-box;
		vertical-align: top;
	}

	.channel.active {
		flex-direction: column;
		gap: 6rpx;
		padding: 0 10rpx;
	}

	.channel-text {
		font-size: $jx-fs-tab;
		color: $jx-color-aux;
	}

	.channel.active .channel-text {
		color: $jx-color-primary;
		font-weight: 600;
	}

	.channel-line {
		width: 48rpx;
		height: 2rpx;
		background: $jx-color-primary;
		border-radius: 1rpx;
	}

	.channel.more {
		gap: 4rpx;
	}

	.channel-arrow {
		width: 16rpx;
		height: 16rpx;
	}

	.post-list {
		display: flex;
		flex-direction: column;
		gap: 16rpx;
	}

	.state {
		padding: 32rpx 0;
		display: flex;
		justify-content: center;
	}

	.state-text {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}
</style>
