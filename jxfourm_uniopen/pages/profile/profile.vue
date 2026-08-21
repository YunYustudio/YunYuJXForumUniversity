<template>
	<view class="profile-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏；右侧为系统胶囊留白 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">个人中心</text>
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动主体 -->
		<view class="body">
			<!-- 用户卡（真实资料 /wechatapi/user/me） -->
			<view v-if="user" class="user-card">
				<view class="user-row">
					<view class="avatar">
						<image v-if="user.avatar" class="avatar-img" :src="user.avatar" mode="aspectFill" />
						<text v-else class="avatar-text">{{ (user.nickname || '?').slice(0, 1) }}</text>
					</view>
					<view class="u-info">
						<text class="u-nick">{{ user.nickname || '未设置昵称' }}</text>
						<text v-if="bio" class="u-sign">{{ bio }}</text>
					</view>
					<view class="edit-btn" @click="onEdit">编辑资料</view>
				</view>
			</view>

			<!-- 统计格：帖子 / 获赞 / 粉丝 / 关注（全部真实接口） -->
			<view class="stats-card">
				<view v-for="s in stats" :key="s.label" class="stat-cell">
					<text class="stat-num">{{ s.value }}</text>
					<text class="stat-label">{{ s.label }}</text>
				</view>
			</view>

			<!-- 内容 Tab -->
			<view class="tabs">
				<view
					v-for="t in tabs"
					:key="t.key"
					class="tab"
					:class="{ active: activeTab === t.key }"
					@click="switchTab(t.key)"
				>
					<text>{{ t.label }}</text>
					<view v-if="activeTab === t.key" class="tab-line" />
				</view>
			</view>

			<!-- 列表区 -->
			<view class="list-area">
				<!-- 帖子 / 点赞：post-card -->
				<template v-if="activeTab === 'posts' || activeTab === 'liked'">
					<view v-if="loading" class="state">
						<text class="state-text">加载中...</text>
					</view>
					<view v-else-if="error" class="state">
						<text class="state-text">加载失败</text>
						<text class="state-action" @click="loadList">重新加载</text>
					</view>
					<view v-else-if="!curList.length" class="state">
						<text class="state-text">{{ emptyText }}</text>
					</view>
					<view v-else class="post-list">
						<post-card
							v-for="item in curList"
							:key="item.id"
							:post="item"
							@click="openPost(item)"
							@like="toggleLike(item)"
							@favorite="toggleFavorite(item)"
							@more="onMore(item)"
						/>
					</view>
				</template>

				<!-- 评论：我的评论项 -->
				<template v-else>
					<view v-if="loading" class="state">
						<text class="state-text">加载中...</text>
					</view>
					<view v-else-if="error" class="state">
						<text class="state-text">加载失败</text>
						<text class="state-action" @click="loadList">重新加载</text>
					</view>
					<view v-else-if="!curList.length" class="state">
						<text class="state-text">{{ emptyText }}</text>
					</view>
					<view v-else class="comment-list">
						<view v-for="item in curList" :key="item.id" class="comment-card" @click="openPostById(item.postId)">
							<text class="c-post-title">{{ item.postTitle }}</text>
							<text class="c-content">{{ item.content }}</text>
							<view class="c-meta">
								<text class="c-like">赞 {{ item.likeCount || 0 }}</text>
								<text class="c-time">{{ fromNow(item.createdAt) }}</text>
								<view class="c-del" @click.stop="onDeleteComment(item)">删除</view>
							</view>
						</view>
					</view>
				</template>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, reactive, computed } from 'vue'
	import { onLoad, onShow, onPullDownRefresh } from '@dcloudio/uni-app'
	import { userStore } from '@/stores/user'
	import { fetchMyPosts, fetchMyLiked, fetchEarnedLikes, deletePost, likePost, unlikePost, favoritePost, unfavoritePost } from '@/api/post'
	import { fetchMyComments, deleteComment } from '@/api/comment'
	import { fetchFollowers, fetchFollowing } from '@/api/user'
	import { fromNow } from '@/utils/format'
	import iconfontIcons from '@/utils/iconfont-icons.js'

	// 自定义顶栏需自处理状态栏高度
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	/* ---------- 用户卡 ---------- */
	const user = ref(null)
	const bio = ref('')
	function refreshUser() {
		const info = userStore.userInfo
		user.value = info
		bio.value = (info && info.bio) || ''
	}

	/* ---------- 统计格：关注 / 粉丝 / 获赞（三格，对齐设计稿 个人中心.html） ---------- */
		const stats = reactive([
			{ label: '关注', value: '—' },
			{ label: '粉丝', value: '—' },
			{ label: '获赞', value: '—' }
		])
		// 设计稿「1.2k」式大数缩写
		function formatStat(n) {
			if (n == null) return '0'
			if (n >= 10000) return (n / 10000).toFixed(1).replace(/\.0$/, '') + 'w'
			if (n >= 1000) return (n / 1000).toFixed(1).replace(/\.0$/, '') + 'k'
			return String(n)
		}
		async function loadStats() {
			if (!userStore.isLogin) return
			try {
				const [following, followers, earned] = await Promise.all([
					fetchFollowing(1, 1),
					fetchFollowers(1, 1),
					fetchEarnedLikes()
				])
				stats[0].value = formatStat(following && following.total)
				stats[1].value = formatStat(followers && followers.total)
				stats[2].value = formatStat(earned)
			} catch (e) {
				// 统计失败保持占位，不阻断页面；请求层已全局提示
			}
		}

	/* ---------- Tab ---------- */
	const tabs = [
		{ key: 'posts', label: '帖子' },
		{ key: 'comments', label: '评论' },
		{ key: 'liked', label: '点赞' }
	]
	const activeTab = ref('posts')
	const postsList = ref([])
	const commentsList = ref([])
	const likedList = ref([])
	const loading = ref(false)
	const error = ref(false)

	const curList = computed(() => {
		if (activeTab.value === 'comments') return commentsList.value
		if (activeTab.value === 'liked') return likedList.value
		return postsList.value
	})
	const emptyText = computed(() => {
		if (activeTab.value === 'comments') return '还没有发表过评论'
		if (activeTab.value === 'liked') return '还没有点赞过帖子'
		return '还没有发布过帖子'
	})

	function switchTab(key) {
		if (activeTab.value === key) return
		activeTab.value = key
		loadList()
	}

	function mapPost(item) {
		const author = item.author || {}
		return {
			id: item.id,
			author: item.anonymous ? '匿名用户' : author.nickname || '匿名用户',
			avatar: author.avatar || '',
			anonymous: !!item.anonymous,
			time: fromNow(item.createdAt),
			title: item.title,
			body: item.summary || '',
			images: item.images || [],
			tag: '论坛',
			likeCount: item.likeCount || 0,
			commentCount: item.commentCount || 0,
			liked: !!item.liked,
			favorited: !!item.favorited
		}
	}

	async function loadList() {
		if (!userStore.isLogin) return
		loading.value = true
		error.value = false
		try {
			let page
			if (activeTab.value === 'comments') {
				page = await fetchMyComments(1, 20)
				commentsList.value = (page && page.list) || []
			} else if (activeTab.value === 'liked') {
				page = await fetchMyLiked(1, 20)
				likedList.value = ((page && page.list) || []).map(mapPost)
			} else {
				page = await fetchMyPosts(1, 20)
				postsList.value = ((page && page.list) || []).map(mapPost)
			}
		} catch (e) {
			error.value = true
		} finally {
			loading.value = false
			uni.stopPullDownRefresh()
		}
	}

	/* ---------- 导航 / 跳转 ---------- */
	function onBack() {
		uni.navigateBack({ delta: 1, fail: () => uni.switchTab({ url: '/pages/mine/mine' }) })
	}
	function onEdit() { uni.navigateTo({ url: '/pages/profile-edit/profile-edit' }) }
	function openPost(item) { uni.navigateTo({ url: '/pages/post/post?id=' + item.id }) }
	function openPostById(postId) {
		if (postId != null) uni.navigateTo({ url: '/pages/post/post?id=' + postId })
	}

	/* ---------- 帖子互动 ---------- */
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
	async function toggleFavorite(item) {
		const next = !item.favorited
		item.favorited = next
		try {
			if (next) await favoritePost(item.id)
			else await unfavoritePost(item.id)
		} catch (e) {
			item.favorited = !next
		}
	}

	/* ---------- 删除帖子（帖子 / 点赞 Tab 的三点） ---------- */
	function onMore(item) {
		uni.showActionSheet({
			itemList: ['删除帖子'],
			success: (res) => {
				if (res.tapIndex === 0) {
					uni.showModal({
						title: '删除帖子',
						content: '确定删除这篇帖子吗？删除后不可恢复。',
						confirmText: '删除',
						success: (r) => {
							if (r.confirm) removePost(item.id)
						}
					})
				}
			}
		})
	}
	async function removePost(postId) {
			uni.showLoading({ title: '删除中…', mask: true })
			try {
				await deletePost(postId)
				postsList.value = postsList.value.filter((p) => p.id !== postId)
				likedList.value = likedList.value.filter((p) => p.id !== postId)
				uni.showToast({ title: '已删除', icon: 'none' })
			} catch (e) {
				// 请求层已全局 toast
			} finally {
				uni.hideLoading()
			}
		}

	/* ---------- 删除评论（评论 Tab） ---------- */
	function onDeleteComment(item) {
		uni.showActionSheet({
			itemList: ['删除评论'],
			success: (res) => {
				if (res.tapIndex === 0) {
					uni.showModal({
						title: '删除评论',
						content: '确定删除这条评论吗？删除后不可恢复。',
						confirmText: '删除',
						success: (r) => {
							if (r.confirm) removeComment(item.id)
						}
					})
				}
			}
		})
	}
	async function removeComment(commentId) {
		uni.showLoading({ title: '删除中…', mask: true })
		try {
			await deleteComment(commentId)
			commentsList.value = commentsList.value.filter((c) => c.id !== commentId)
			uni.showToast({ title: '已删除', icon: 'none' })
		} catch (e) {
			// 请求层已全局 toast
		} finally {
			uni.hideLoading()
		}
	}

	/* ---------- 生命周期 ---------- */
	onLoad((options) => {
		if (options && ['posts', 'comments', 'liked'].includes(options.tab)) {
			activeTab.value = options.tab
		}
		refreshUser()
		if (userStore.isLogin) {
			userStore
				.fetchUserInfo()
				.then((info) => {
					user.value = info
					bio.value = (info && info.bio) || ''
				})
				.catch(() => {})
		}
		loadStats()
		loadList()
	})

	// 编辑资料返回时同步最新缓存（store 已在 updateProfile 时更新，无需网络）
	onShow(refreshUser)

	onPullDownRefresh(() => {
		loadStats()
		loadList()
	})
</script>

<style lang="scss" scoped>
	.profile-page {
		display: flex;
		flex-direction: column;
		height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		font-family: $jx-font-family;
	}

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
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.capsule-holder {
		width: $jx-size-capsule-w;
		height: $jx-size-capsule-h;
		flex-shrink: 0;
	}

	.body {
		flex: 1;
		overflow-y: auto;
		display: flex;
		flex-direction: column;
		gap: $jx-space-lg;
		padding: 0 $jx-space-lg;
		padding-bottom: calc(env(safe-area-inset-bottom) + #{$jx-space-lg});
		box-sizing: border-box;
	}

	/* 用户卡 */
	.user-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-lg;
		box-sizing: border-box;
	}

	.user-row {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
	}

	.avatar {
		width: $jx-size-avatar-lg;
		height: $jx-size-avatar-lg;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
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

	.avatar-text {
		color: $jx-color-white;
		font-size: $jx-fs-avatar;
		font-weight: 600;
	}

	.u-info {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}

	.u-nick {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-title;
	}

	.u-sign {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.edit-btn {
		height: $jx-size-back;
		padding: 0 $jx-space-card;
		border-radius: $jx-radius-pill;
		border: $jx-border-2 solid $jx-color-primary;
		font-size: $jx-fs-aux;
		font-weight: 600;
		color: $jx-color-primary;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
		box-sizing: border-box;
	}

	/* 统计格 */
	.stats-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		display: flex;
		height: $jx-size-stats-h;
		padding: $jx-space-sm 0;
		box-sizing: border-box;
	}

	.stat-cell {
		flex: 1;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: $jx-space-6;
	}

	.stat-num {
		font-size: $jx-fs-avatar;
		font-weight: 700;
		color: $jx-color-title;
	}

	.stat-label {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	/* Tab：选中态黑字加粗 + 主色下划线（用户偏好，非蓝；设计稿选中带下划线） */
	.tabs {
		display: flex;
		height: $jx-size-tab-h;
		margin-top: $jx-space-2;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
	}

	.tab {
		flex: 1;
		text-align: center;
		padding: $jx-space-sm 0;
		font-size: $jx-fs-title;
		color: $jx-color-aux;
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: $jx-space-4;
	}

	.tab.active {
		color: $jx-color-title;
		font-weight: 700;
	}

	.tab-line {
		width: $jx-size-tab-line-w;
		height: $jx-size-tab-line-h;
		border-radius: $jx-radius-2;
		background: $jx-color-primary;
	}

	/* 列表区 */
	.list-area {
		display: flex;
		flex-direction: column;
	}

	.post-list {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.comment-list {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.comment-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-lg;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: $jx-space-2;
	}

	.c-post-title {
		font-size: $jx-fs-aux-sm;
		font-weight: 600;
		color: $jx-color-primary;
	}

	.c-content {
		font-size: $jx-fs-body;
		color: $jx-color-body;
		line-height: 1.5;
		display: -webkit-box;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		overflow: hidden;
	}

	.c-meta {
		display: flex;
		align-items: center;
		gap: $jx-space-card;
		margin-top: $jx-space-2;
	}

	.c-like,
	.c-time {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}

	.c-del {
		margin-left: auto;
		font-size: $jx-fs-aux-sm;
		color: $jx-color-primary;
	}

	/* 空态 / 加载 / 错误 */
	.state {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: $jx-space-base;
		padding: $jx-space-grid 0;
	}

	.state-text {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	.state-action {
		font-size: $jx-fs-body;
		font-weight: 600;
		color: $jx-color-primary;
	}
</style>
