<template>
	<view class="fav-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度；右侧为系统胶囊留白 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">我的收藏</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 加载中 -->
		<view v-if="loading" class="state">
			<text class="state-text">加载中...</text>
		</view>
		<!-- 加载失败 -->
		<view v-else-if="error" class="state">
			<image class="state-icon" :src="iconfontIcons['icon-shoucang']" mode="aspectFit" />
			<text class="state-title">加载失败</text>
			<view class="state-action" @click="reload"><text>重新加载</text></view>
		</view>
		<!-- 空状态 -->
		<view v-else-if="!favorites.length" class="state">
			<image class="state-icon" :src="iconfontIcons['icon-shoucang']" mode="aspectFit" />
			<text class="state-title">还没有收藏</text>
			<text class="state-text">收藏的帖子会出现在这里</text>
			<view class="state-action" @click="goHome"><text>去逛逛</text></view>
		</view>
		<!-- 收藏列表：复用 post-card（与设计稿「收藏帖子卡」结构一致） -->
		<view v-else class="list">
			<post-card
				v-for="item in favorites"
				:key="item.id"
				:post="item"
				@click="openPost(item)"
				@like="toggleLike(item)"
				@comment="openPost(item)"
				@favorite="toggleFavorite(item)"
				@more="onMore(item)"
			/>
			<view v-if="loadingMore" class="list-more"><text>加载中...</text></view>
			<view v-else-if="!hasMore" class="list-more"><text>没有更多了</text></view>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onLoad, onPullDownRefresh, onReachBottom } from '@dcloudio/uni-app'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { fromNow } from '@/utils/format'
	import { fetchFavorites, likePost, unlikePost, unfavoritePost } from '@/api/post'
	import PostCard from '@/components/post-card/post-card.vue'

	// 自定义顶栏需自处理状态栏高度（与首页/个人中心一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	const favorites = ref([])
	const loading = ref(true)
	const loadingMore = ref(false)
	const error = ref(false)
	const page = ref(1)
	const hasMore = ref(true)
	const PAGE_SIZE = 20

	// PostVO → post-card 字段映射（与首页信息流一致）
	function mapPost(p) {
		return {
			id: p.id,
			author: p.author ? p.author.nickname : '匿名',
			avatar: p.author ? p.author.avatar : '',
			anonymous: false,
			time: fromNow(p.createdAt),
			title: p.title,
			body: p.summary || '',
			images: p.images || [],
			tag: '论坛',
			liked: !!p.liked,
			favorited: !!p.favorited,
			likeCount: p.likeCount || 0,
			commentCount: p.commentCount || 0
		}
	}

	async function load(reset) {
		if (reset) {
			page.value = 1
			hasMore.value = true
			error.value = false
			// 仅首次加载（尚无数据）显示全屏加载态；下拉刷新时保留列表，靠原生刷新指示
			if (!favorites.value.length) loading.value = true
		} else {
			if (loadingMore.value || !hasMore.value) return
			loadingMore.value = true
		}
		try {
			const res = await fetchFavorites(page.value, PAGE_SIZE)
			const list = (res && res.list) || []
			const mapped = list.map(mapPost)
			if (reset) favorites.value = mapped
			else favorites.value = favorites.value.concat(mapped)
			hasMore.value = !!(res && res.hasMore)
			if (hasMore.value) page.value += 1
		} catch (e) {
			if (reset && !favorites.value.length) error.value = true
		} finally {
			loading.value = false
			loadingMore.value = false
			uni.stopPullDownRefresh()
		}
	}

	function reload() {
		load(true)
	}

	function onBack() {
		uni.navigateBack({ delta: 1, fail: () => uni.switchTab({ url: '/pages/mine/mine' }) })
	}
	function goHome() {
		uni.switchTab({ url: '/pages/index/index' })
	}
	function openPost(item) {
		uni.navigateTo({ url: '/pages/post/post?id=' + item.id })
	}

	// 点赞/取消点赞：乐观更新 UI，失败回滚（请求层已全局 toast 错误）
	async function toggleLike(item) {
		const next = !item.liked
		item.liked = next
		item.likeCount = (item.likeCount || 0) + (next ? 1 : -1)
		try {
			if (next) await likePost(item.id)
			else await unlikePost(item.id)
		} catch (e) {
			item.liked = !next
			item.likeCount = (item.likeCount || 0) + (next ? -1 : 1)
		}
	}

	// 收藏页取消收藏：成功后从列表移除
	async function toggleFavorite(item) {
		try {
			await unfavoritePost(item.id)
			favorites.value = favorites.value.filter((p) => p.id !== item.id)
		} catch (e) {
			// 请求层已 toast
		}
	}

	// 更多（⋮）：提供「取消收藏」快捷操作
	function onMore(item) {
		uni.showActionSheet({
			itemList: ['取消收藏'],
			success: (res) => {
				if (res.tapIndex === 0) toggleFavorite(item)
			}
		})
	}

	onLoad(() => load(true))
	onPullDownRefresh(() => load(true))
	onReachBottom(() => {
		if (!loading.value && hasMore.value) load(false)
	})
</script>

<style lang="scss" scoped>
	.fav-page {
		min-height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
	}

	/* 顶栏 */
	.nav {
		width: 100%;
		background: $jx-color-page-bg;
	}

	.top-bar {
		width: 100%;
		height: $jx-size-nav;
		display: flex;
		align-items: center;
		box-sizing: border-box;
	}

	.back {
		width: $jx-size-back;
		height: $jx-size-back;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
		margin-left: $jx-space-base;
	}

	.back-icon {
		width: 28rpx;
		height: 28rpx;
	}

	/* 标题用 flex 占位（勿用绝对定位，否则会盖住返回按钮导致点击失效） */
	.nav-title {
		flex: 1;
		text-align: center;
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	/* 预留系统胶囊区域，保证标题真正居中 */
	.capsule-holder {
		width: $jx-size-capsule-w;
		height: $jx-size-capsule-h;
		margin-right: $jx-space-base;
		margin-left: auto;
		flex-shrink: 0;
	}

	/* 收藏列表：与设计稿收藏列表对齐（gap 16rpx / 左右 24rpx） */
	.list {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
		padding: $jx-space-base $jx-space-lg $jx-space-lg $jx-space-lg;
		padding-bottom: calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	.list-more {
		padding: $jx-space-base 0;
		text-align: center;
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	/* 加载/空/错误态 */
	.state {
		min-height: 60vh;
		padding: $jx-space-lg;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: $jx-space-base;
		box-sizing: border-box;
	}

	.state-icon {
		width: $jx-size-icon-64;
		height: $jx-size-icon-64;
		opacity: $jx-opacity-muted;
	}

	.state-title {
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-title;
	}

	.state-text {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
		text-align: center;
	}

	.state-action {
		min-width: $jx-size-button-min;
		height: $jx-size-touch-min;
		padding: 0 $jx-space-lg;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		color: $jx-color-white;
		display: flex;
		align-items: center;
		justify-content: center;
		font-size: $jx-fs-body;
	}
</style>
