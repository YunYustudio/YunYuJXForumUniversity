<template>
	<view class="post-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度；右侧为系统胶囊留白 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">帖子详情</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 滚动主体 -->
		<view class="body">
			<!-- 帖子卡 -->
			<view class="post-card" v-if="post">
				<!-- 作者行 -->
				<view class="author-row">
					<view class="avatar avatar-author">
						<image v-if="post.avatar" class="avatar-img" :src="post.avatar" mode="aspectFill" />
						<text v-else>{{ post.initial }}</text>
					</view>
					<view class="author-info">
						<text class="author-name">{{ post.author }}</text>
						<text class="author-time">{{ post.time }}</text>
					</view>
					<view class="more" @click="onMore">
						<image class="more-icon" :src="iconfontIcons['icon-dots-v']" mode="aspectFit" />
					</view>
				</view>

				<!-- 标题 / 正文 -->
				<text class="post-title">{{ post.title }}</text>
				<text class="post-content">{{ post.content }}</text>
				<view v-if="post.contactValue" class="post-contact">
					<text class="post-contact__label">联系方式（{{ contactTypeLabel(post.contactType) }}）</text>
					<text class="post-contact__value" selectable>{{ post.contactValue }}</text>
				</view>

				<!-- 九宫格图片 -->
				<view class="grid" v-if="post.images.length">
					<image
						class="grid-cell"
						v-for="(img, i) in post.images"
						:key="i"
						:src="img"
						mode="aspectFill"
						@click="onPreviewImage(i)"
					/>
				</view>

				<!-- 操作条 -->
				<view class="action-bar">
					<view class="topic" @click="onTopic">
						<text class="topic-text">{{ post.topic }}</text>
					</view>
					<view class="action-flex" />
				<view class="act" @click="onLike">
					<image class="act-icon" :src="liked ? iconfontIcons['icon-dianzan2'] : iconfontIcons['icon-dianzan']" mode="aspectFit" />
					<text class="act-num" :class="{ 'act-num-on': liked }">{{ likeCount }}</text>
				</view>
				<view class="act" @click="onComment">
					<image class="act-icon" :src="iconfontIcons['icon-pinglun']" mode="aspectFit" />
					<text class="act-num">{{ post.commentCount }}</text>
				</view>
				<view class="act" @click="onFav">
					<image class="act-icon" :src="faved ? iconfontIcons['icon-Filled_Star'] : iconfontIcons['icon-shoucang']" mode="aspectFit" />
					<text class="act-num">{{ post.favCount }}</text>
				</view>
				</view>
			</view>

			<!-- 评论区 -->
			<view class="comment-section" v-if="post">
				<text class="comment-title">评论 {{ post.commentCount }}</text>

				<view
					class="comment"
					v-for="(c, ci) in comments"
					:key="ci"
				>
					<view class="avatar avatar-comment">{{ c.initial }}</view>
					<view class="comment-body">
						<text class="comment-name">{{ c.author }}</text>
						<text class="comment-text">{{ c.content }}</text>
						<view class="comment-meta"><text class="comment-time">{{ c.time }}</text><text class="comment-reply" @click.stop="onReply(c)">回复</text></view>

						<!-- 楼中楼 -->
						<view class="replies" v-if="c.replies && c.replies.length">
							<view
								class="reply"
								v-for="(r, ri) in c.replies"
								:key="ri"
							>
								<view class="avatar avatar-reply">{{ r.initial }}</view>
								<view class="reply-body">
									<text class="reply-name">{{ r.author }}</text>
									<text class="reply-text">{{ r.content }}</text>
									<view class="comment-meta"><text class="reply-time">{{ r.time }}</text><text class="comment-reply" @click.stop="onReply(c)">回复</text></view>
								</view>
							</view>
							<text v-if="c.replyTotal > c.replies.length" class="view-all" @click="onViewAll(c)">查看全部 {{ c.replyTotal }} 条回复 ›</text>
						</view>
					</view>
				</view>
			</view>
		</view>

		<!-- 底部输入条 -->
		<view v-if="composerVisible" class="composer-mask" @click="closeComposer" />
		<view class="bottom-bar" :style="composerVisible ? { bottom: keyboardHeight + 'px' } : {}" :class="{ 'bottom-bar--open': composerVisible }" @click="onComment">
			<view v-if="!composerVisible" class="input-box">
				<image class="input-icon" :src="iconfontIcons['icon-pencil']" mode="aspectFit" />
				<text class="input-ph">说点什么…</text>
			</view>
			<view v-else class="composer" @click.stop>
				<view class="composer-head">
					<view class="composer-title-wrap">
						<text class="composer-title">{{ replyTarget ? '回复 ' + replyTarget.author : '发表评论' }}</text>
						<text class="composer-subtitle">友善交流，让讨论更有价值</text>
					</view>
					<text class="composer-close" @click="closeComposer">收起</text>
				</view>
				<textarea v-model="commentDraft" class="composer-input" :focus="composerVisible" maxlength="500" :placeholder="replyTarget ? '回复 ' + replyTarget.author + '…' : '说说你的看法…'" :disabled="submitting" />
				<view class="composer-foot">
					<text class="composer-tip">{{ commentDraft.length }}/500</text>
					<button class="composer-send" :disabled="submitting || !commentDraft.trim()" @click="submitComment">{{ submitting ? '发送中' : '发布评论' }}</button>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onLoad, onUnload } from '@dcloudio/uni-app'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { requireLogin } from '@/utils/login-guard'
	import { fetchPostDetail, likePost, unlikePost, favoritePost, unfavoritePost } from '@/api/post'
	import { fromNow } from '@/utils/format'
	import { fetchComments, fetchReplies, createComment } from '@/api/comment'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	const post = ref(null)
	function contactTypeLabel(type) { return ({ qq: 'QQ', wechat: '微信', phone: '手机号', custom: '其他' })[type] || '其他' }

	const liked = ref(false)
	const likeCount = ref(0)
	const faved = ref(false)

	const comments = ref([])
	const composerVisible = ref(false)
	const commentDraft = ref('')
	const submitting = ref(false)
	const commentsLoading = ref(false)
	const replyTarget = ref(null)
	const keyboardHeight = ref(0)

	onLoad((options) => {
		if (uni.onKeyboardHeightChange) uni.onKeyboardHeightChange((res) => { keyboardHeight.value = res.height || 0 })
		// 小程序通过 onLoad options 取 id；useRoute() 在小程序不可靠
		loadPost(options?.id)
	})
	onUnload(() => { if (uni.offKeyboardHeightChange) uni.offKeyboardHeightChange() })

	async function loadPost(id) {
		if (!id) {
			uni.showToast({ title: '帖子参数错误', icon: 'none' })
			return
		}
		uni.showLoading({ title: '加载中' })
		try {
			const data = await fetchPostDetail(id)
			const nickname = data.author ? data.author.nickname : '匿名'
			post.value = {
				id: data.id,
				author: nickname,
				avatar: data.author ? data.author.avatar : '',
				initial: nickname.charAt(0),
				time: fromNow(data.createdAt),
				title: data.title,
				content: data.content,
				images: data.images || [],
				topic: data.boardTitle ? '#' + data.boardTitle : '#论坛',
				commentCount: data.commentCount || 0,
				favCount: 0
			}
			liked.value = !!data.liked
			likeCount.value = data.likeCount || 0
			faved.value = !!data.favorited
			await loadComments(data.id)
		} catch (e) {
			uni.showToast({ title: '帖子加载失败', icon: 'none' })
		} finally {
			uni.hideLoading()
		}
	}

	function normalizeComment(item) {
		item = item || {}
		const author = item && item.author ? item.author : {}
		const nickname = author.nickname || item.authorName || '匿名'
		return {
			id: item.id,
			author: nickname,
			initial: nickname.charAt(0) || '?',
			content: item.content || '',
			time: fromNow(item.createdAt),
			replies: Array.isArray(item.replies) ? item.replies.map(normalizeComment) : [],
			replyTotal: item.replyCount || 0
		}
	}

	async function loadComments(postId) {
		commentsLoading.value = true
		try {
			const result = await fetchComments(postId, 1, 50)
			const roots = ((result && result.list) || []).map(normalizeComment)
			await Promise.all(roots.map(async (root) => {
				if (!root.replyTotal || !root.id) return
				try {
					const result = await fetchReplies(root.id, 1, 20)
					root.replies = ((result && result.list) || []).map(normalizeComment)
				} catch (e) {}
			}))
			comments.value = roots
		} catch (e) {
			comments.value = []
		} finally {
			commentsLoading.value = false
		}
	}

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/index/index' })
		})
	}
	function onMore() {
		if (!post.value) return
		uni.showActionSheet({
			itemList: ['复制帖子编号'],
			success: ({ tapIndex }) => {
				if (tapIndex === 0) uni.setClipboardData({ data: String(post.value.id) })
			}
		})
	}
	function onTopic() { uni.navigateTo({ url: '/pages/board/board' }) }
	async function onLike() {
		if (!requireLogin('点赞帖子')) return
		const next = !liked.value
		try {
			if (next) await likePost(post.value.id)
			else await unlikePost(post.value.id)
			liked.value = next
			likeCount.value = Math.max(0, likeCount.value + (next ? 1 : -1))
		} catch (e) {}
	}
	function onComment() {
		if (!requireLogin('发表评论')) return
		composerVisible.value = true
	}
	function onReply(comment) {
		if (!requireLogin('回复评论')) return
		replyTarget.value = comment
		composerVisible.value = true
	}
	function closeComposer() {
		if (!submitting.value) {
			composerVisible.value = false
			replyTarget.value = null
		}
	}
	async function submitComment() {
		const content = commentDraft.value.trim()
		if (!content || !post.value || submitting.value) return
		if (!requireLogin('发表评论')) return
		submitting.value = true
		try {
			await createComment(post.value.id, content, replyTarget.value ? replyTarget.value.id : null)
			commentDraft.value = ''
			composerVisible.value = false
			replyTarget.value = null
			post.value.commentCount += 1
			await loadComments(post.value.id)
			uni.showToast({ title: '评论已发布', icon: 'success' })
		} catch (e) {
			uni.showToast({ title: e && e.message ? e.message : '评论发布失败', icon: 'none' })
		} finally {
			submitting.value = false
		}
	}
	async function onFav() {
		if (!requireLogin('收藏帖子')) return
		const next = !faved.value
		try {
			if (next) await favoritePost(post.value.id)
			else await unfavoritePost(post.value.id)
			faved.value = next
		} catch (e) {}
	}
	function onPreviewImage(i) {
		uni.previewImage({ current: post.value.images[i], urls: post.value.images })
	}
	async function onViewAll(c) {
		if (!c || !c.id) return
		try {
			const result = await fetchReplies(c.id, 1, Math.max(50, c.replyTotal || 0))
			c.replies = ((result && result.list) || []).map(normalizeComment)
			c.replyTotal = c.replies.length
		} catch (e) {
			uni.showToast({ title: '回复加载失败，请重试', icon: 'none' })
		}
	}
</script>

<style lang="scss" scoped>
	.post-page {
		display: flex;
		flex-direction: column;
		height: 100vh;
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
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	/* 系统胶囊占位（约 88×32），避免标题与之重叠 */
	.capsule-holder {
		width: $jx-size-capsule-w;
		height: $jx-size-capsule-h;
		flex-shrink: 0;
	}

	/* 滚动主体：卡片全宽、区块间距 16rpx（与设计稿一致） */
	.body {
		flex: 1;
		overflow-y: auto;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
		padding-bottom: calc(#{$jx-size-bottom-bar} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* 帖子卡 */
	.post-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: $jx-space-14;
	}

	.author-row {
		display: flex;
		align-items: center;
	}

	.avatar {
		border-radius: $jx-radius-pill;
		color: $jx-color-white;
		display: flex;
		align-items: center;
		justify-content: center;
		font-weight: 600;
		flex-shrink: 0;
		overflow: hidden;
	}

	.avatar-img {
		width: 100%;
		height: 100%;
	}

	.avatar-author {
		width: $jx-size-avatar;
		height: $jx-size-avatar;
		background: $jx-color-primary;
		font-size: $jx-fs-body;
	}

	.avatar-comment {
		width: $jx-size-avatar-sm;
		height: $jx-size-avatar-sm;
		background: $jx-color-img-bg;
		color: $jx-color-aux;
		font-size: $jx-fs-aux;
	}

	.avatar-reply {
		width: $jx-size-avatar-xs;
		height: $jx-size-avatar-xs;
		background: $jx-color-img-bg;
		color: $jx-color-aux;
		font-size: $jx-fs-xs;
	}

	.author-info {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-2;
		min-width: 0;
		margin-left: $jx-space-sm;
	}

	.author-name {
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-title;
	}

	.author-time {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}

	.more {
		width: $jx-size-more;
		height: $jx-size-more;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.more-icon {
		width: $jx-size-icon-22;
		height: $jx-size-icon-22;
	}

	.post-title {
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
		line-height: 1.4;
	}

	.post-content {
		font-size: $jx-fs-body-lg;
		font-weight: 400;
		color: $jx-color-title;
		line-height: 1.6;
	}
	.post-contact { margin-top: 24rpx; padding: 20rpx; background: #f5f7fa; border-radius: 16rpx; display: flex; flex-direction: column; gap: 8rpx; }
	.post-contact__label { color: #667085; font-size: 24rpx; }
	.post-contact__value { color: #1d2939; font-size: 30rpx; font-weight: 600; }

	/* 九宫格 */
	.grid {
		display: flex;
		flex-wrap: wrap;
		gap: $jx-space-xs;
	}

	.grid-cell {
		width: calc((100% - #{$jx-space-base}) / 3);
		height: $jx-size-grid-cell;
		border-radius: $jx-radius-12;
		background: $jx-color-img-bg;
		box-sizing: border-box;
	}

	/* 操作条 */
	.action-bar {
		display: flex;
		align-items: center;
	}

	.topic {
		background: $jx-color-tag-bg;
		border-radius: $jx-radius-xs;
		padding: $jx-space-2 $jx-space-10;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.topic-text {
		font-size: $jx-fs-aux;
		color: $jx-color-primary;
	}

	.action-flex {
		flex: 1;
	}

	.act {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: $jx-space-6;
		margin-left: $jx-space-grid-row;
		flex-shrink: 0;
		min-height: $jx-size-touch-min;
		padding: $jx-space-sm 0;
		box-sizing: border-box;
	}

	.act:first-of-type {
		margin-left: 0;
	}

	.act-icon {
		width: $jx-size-icon-action;
		height: $jx-size-icon-action;
	}

	.act-num {
		font-size: $jx-fs-body;
		color: $jx-color-body;
	}

	.act-num-on {
		color: $jx-color-primary;
		font-weight: 600;
	}

	/* 评论区 */
	.comment-section {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.comment-title {
		font-size: $jx-fs-body-lg;
		font-weight: 700;
		color: $jx-color-title;
	}

	.comment {
		display: flex;
		align-items: flex-start;
	}

	.comment-body {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
		min-width: 0;
		margin-left: $jx-space-sm;
	}

	.comment-name {
		font-size: $jx-fs-body;
		font-weight: 600;
		color: $jx-color-body;
	}

	.comment-text {
		font-size: $jx-fs-subtitle;
		font-weight: 400;
		color: $jx-color-title;
		line-height: 1.5;
	}

	.comment-time {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}

	.comment-meta { display: flex; align-items: center; gap: 20rpx; }
	.comment-reply { font-size: $jx-fs-aux-sm; color: $jx-color-primary; }
	.reply-name { font-size: $jx-fs-aux; font-weight: 600; color: $jx-color-body; }

	/* 楼中楼：左缩进对齐昵称（头像 40 + 间距 12 = 52） */
	.replies {
		display: flex;
		flex-direction: column;
		gap: $jx-space-xs;
		padding-left: $jx-space-indent;
		margin-top: $jx-space-2;
	}

	.reply {
		display: flex;
		align-items: flex-start;
	}

	.reply-body {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-2;
		min-width: 0;
		margin-left: $jx-space-10;
	}

	.reply-text {
		font-size: $jx-fs-body;
		font-weight: 400;
		color: $jx-color-title;
		line-height: 1.5;
	}

	.reply-time {
		font-size: $jx-fs-xs;
		color: $jx-color-aux;
	}

	.view-all {
		font-size: $jx-fs-aux;
		font-weight: 600;
		color: $jx-color-primary;
		padding-left: $jx-space-indent;
		margin-top: $jx-space-2;
	}

	/* 底部输入条 */
	.bottom-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		height: calc(#{$jx-size-bottom-bar} + env(safe-area-inset-bottom));
		padding: 0 $jx-space-lg;
		padding-bottom: env(safe-area-inset-bottom);
		background: $jx-color-card-bg;
		display: flex;
		align-items: center;
		box-sizing: border-box;
		flex-shrink: 0;
		z-index: $jx-z-fixed;
	}

	.composer-mask {
		position: fixed;
		inset: 0;
		background: $jx-color-mask;
		z-index: $jx-z-fixed;
	}

	.bottom-bar--open {
		height: auto;
		padding: 0 $jx-space-lg calc(#{$jx-space-card} + env(safe-area-inset-bottom));
		background: $jx-color-card-bg;
		border-radius: $jx-radius-24 $jx-radius-24 0 0;
		box-shadow: $jx-shadow-tabbar;
		z-index: $jx-z-fixed + 1;
	}

	.input-box {
		flex: 1;
		height: $jx-size-input-box;
		background: $jx-color-input-bg;
		border-radius: $jx-radius-pill;
		padding: 0 $jx-space-card;
		display: flex;
		align-items: center;
		gap: $jx-space-xs;
		box-sizing: border-box;
	}

	.input-icon {
		width: $jx-size-icon-20;
		height: $jx-size-icon-20;
		flex-shrink: 0;
	}

	.input-ph {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	.composer {
		width: 100%;
		padding-top: 4rpx;
	}

	.composer-head {
		display: flex;
		align-items: flex-start;
		justify-content: space-between;
		gap: $jx-space-card;
	}

	.composer-foot {
		display: flex;
		align-items: center;
		justify-content: space-between;
		gap: $jx-space-base;
		margin-top: $jx-space-base;
	}

	.composer-title-wrap { flex: 1; min-width: 0; }
	.composer-title {
		display: block;
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.composer-subtitle {
		display: block;
		margin-top: $jx-space-xs;
		font-size: $jx-fs-aux;
		line-height: 1.6;
		color: $jx-color-aux;
	}

	.composer-close {
		font-size: $jx-fs-subtitle;
		color: $jx-color-aux;
		padding: $jx-space-xs 0 $jx-space-sm $jx-space-lg;
	}

	.composer-input {
		flex: 1;
		min-height: 170rpx;
		height: 170rpx;
		margin-top: $jx-space-lg;
		padding: $jx-space-lg;
		background: $jx-color-input-bg;
		border-radius: $jx-radius-md;
		box-sizing: border-box;
		font-size: $jx-fs-body-lg;
		line-height: 1.7;
	}

	.composer-tip {
		flex: 1;
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
		line-height: 1.6;
	}

	.composer-send {
		margin: 0;
		min-width: 180rpx;
		height: 68rpx;
		padding: 0 $jx-space-md;
		line-height: 68rpx;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-body;
		box-sizing: border-box;
		border: none;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.composer-send[disabled] {
		opacity: 0.5;
	}
</style>
