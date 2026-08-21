<template>
	<view class="post-card" @click="emit('click', post)">
		<!-- 作者行 -->
		<view class="author-row">
			<view class="avatar" :class="{ 'avatar--anon': post.anonymous }">
				<image v-if="post.avatar" class="avatar-img" :src="post.avatar" mode="aspectFill" />
				<image v-else-if="post.anonymous" class="avatar-icon" :src="iconfontIcons['icon-bell']" mode="aspectFit" />
				<text v-else class="avatar-text">{{ (post.author || '?').charAt(0) }}</text>
			</view>
			<view class="info">
				<text class="name">{{ post.author || '匿名' }}</text>
				<text class="time">{{ post.time || '' }}</text>
			</view>
			<view class="more" @click.stop="emit('more', post)">
				<image class="more-icon" :src="iconfontIcons['icon-dots-v']" mode="aspectFit" />
			</view>
		</view>

		<!-- 标题 -->
		<text class="title">{{ post.title }}</text>

		<!-- 正文 -->
		<text v-if="post.body" class="body">{{ post.body }}</text>

		<!-- 缩略图 -->
		<view v-if="post.images && post.images.length" class="thumbnails">
			<image
				v-for="(img, idx) in post.images.slice(0, 3)"
				:key="idx"
				class="thumb"
				:src="img"
				mode="aspectFill"
			/>
		</view>

		<!-- 互动栏（点赞/评论/收藏，事件上抛由页面处理真实接口） -->
		<view class="action-row">
			<view v-if="post.tag" class="tag">
				<text>#{{ post.tag }}</text>
			</view>
			<view class="spacer" />
			<view class="action" @click.stop="emit('like', post)">
				<image class="action-icon" :src="post.liked ? iconfontIcons['icon-dianzan2'] : iconfontIcons['icon-dianzan']" mode="aspectFit" />
				<text class="action-count">{{ post.likeCount || 0 }}</text>
			</view>
			<view class="action" @click.stop="emit('comment', post)">
				<image class="action-icon" :src="iconfontIcons['icon-pinglun']" mode="aspectFit" />
				<text class="action-count">{{ post.commentCount || 0 }}</text>
			</view>
			<view class="action" @click.stop="emit('favorite', post)">
				<image class="action-icon" :src="post.favorited ? iconfontIcons['icon-Filled_Star'] : iconfontIcons['icon-shoucang']" mode="aspectFit" />
			</view>
		</view>
	</view>
</template>

<script setup>
import iconfontIcons from '@/utils/iconfont-icons.js'

	// 数据由页面映射真实 PostVO 后传入；交互（点赞/收藏/评论/更多）一律 emit 给页面，
	// 页面统一调用 api 模块，组件不直接发请求（通用规范 §2.2）。
	const props = defineProps({
		post: { type: Object, required: true }
	})
	const emit = defineEmits(['click', 'like', 'comment', 'favorite', 'more'])
</script>

<style lang="scss">
	.post-card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: 20rpx;
		display: flex;
		flex-direction: column;
		gap: 14rpx;
	}

	.author-row {
		display: flex;
		align-items: center;
		gap: 12rpx;
	}

	.avatar {
		width: 44rpx;
		height: 44rpx;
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

	.avatar--anon {
		background: $jx-color-avatar-anon;
	}

	.avatar-text {
		font-size: 22rpx;
		font-weight: 600;
		color: $jx-color-white;
	}

	.avatar-icon {
		width: 22rpx;
		height: 22rpx;
	}

	.info {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: 2rpx;
		min-width: 0;
	}

	.name {
		font-size: $jx-fs-body;
		font-weight: 600;
		color: $jx-color-title;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.time {
		font-size: 20rpx;
		color: $jx-color-aux;
	}

	.more {
		width: 40rpx;
		height: 40rpx;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.more-icon {
		width: 24rpx;
		height: 24rpx;
	}

	.title {
		font-size: 28rpx;
		font-weight: 600;
		color: $jx-color-title;
		line-height: 1.35;
	}

	.body {
		font-size: $jx-fs-body;
		color: $jx-color-body;
		line-height: 1.45;
		display: -webkit-box;
		-webkit-line-clamp: 3;
		-webkit-box-orient: vertical;
		overflow: hidden;
	}

	.thumbnails {
		display: flex;
		gap: 8rpx;
		height: 170rpx;
	}

	.thumb {
		flex: 1;
		height: 100%;
		border-radius: $jx-radius-sm;
		background: $jx-color-page-bg;
	}

	.action-row {
		display: flex;
		align-items: center;
		gap: 0;
	}

	.tag {
		background: $jx-color-tag-bg;
		border-radius: 6rpx;
		padding: 2rpx 10rpx;
		font-size: $jx-fs-aux;
		color: $jx-color-primary;
		flex-shrink: 0;
	}

	.spacer {
		flex: 1;
	}

	.action {
		display: flex;
		align-items: center;
		justify-content: center;
		gap: $jx-space-6;
		margin-left: $jx-space-base;
		min-height: $jx-size-touch-min;
		padding: $jx-space-sm 0;
		box-sizing: border-box;
	}

	.action-icon {
		width: $jx-size-icon-action;
		height: $jx-size-icon-action;
	}

	.action-count {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}
</style>
