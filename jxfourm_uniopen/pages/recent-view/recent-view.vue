<template>
	<view class="page">
		<app-navbar title="最近动态" @back="onBack" />

		<view v-if="loading" class="state">
			<text class="state-text">加载中...</text>
		</view>
		<view v-else-if="error" class="state">
			<image class="state-icon" :src="iconfontIcons['icon-lishijilu']" mode="aspectFit" />
			<text class="state-title">加载失败</text>
			<view class="state-action" @click="load"><text>重新加载</text></view>
		</view>
		<view v-else-if="!items.length" class="state">
			<image class="state-icon" :src="iconfontIcons['icon-lishijilu']" mode="aspectFit" />
			<text class="state-title">今天还没有浏览记录</text>
			<text class="state-text">最近 24 小时看过的帖子会出现在这里</text>
			<view class="state-action" @click="goHome"><text>去逛逛</text></view>
		</view>
		<view v-else class="content">
			<text class="hint">仅展示最近 24 小时浏览记录</text>
			<view class="list">
				<post-card
					v-for="item in items"
					:key="item.id"
					:post="item"
					@click="openPost(item)"
					@like="toggleLike(item)"
					@comment="openPost(item)"
					@favorite="toggleFavorite(item)"
				/>
				</view>
			</view>
		</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onLoad, onPullDownRefresh } from '@dcloudio/uni-app'
	import { fetchViewHistory, likePost, unlikePost, favoritePost, unfavoritePost } from '@/api/post'
	import { fromNow } from '@/utils/format'
	import iconfontIcons from '@/utils/iconfont-icons.js'

	const items = ref([])
	const loading = ref(true)
	const error = ref(false)

	function mapItem(item) {
		return {
			id: item.postId,
			author: item.author ? item.author.nickname : '匿名',
			avatar: item.author ? item.author.avatar : '',
			time: fromNow(item.viewedAt) + '浏览',
			title: item.title,
			body: item.content || '',
			images: item.cover ? [item.cover] : [],
			tag: '论坛',
			likeCount: item.likeCount || 0,
			commentCount: item.commentCount || 0,
			liked: false,
			favorited: false
		}
	}

	async function load() {
		loading.value = true
		error.value = false
		try {
			const data = await fetchViewHistory(50)
			items.value = (data || []).map(mapItem)
		} catch (e) {
			error.value = true
		} finally {
			loading.value = false
			uni.stopPullDownRefresh()
		}
	}

	function onBack() {
		uni.navigateBack({ delta: 1, fail: () => uni.switchTab({ url: '/pages/mine/mine' }) })
	}
	function goHome() { uni.switchTab({ url: '/pages/index/index' }) }
	function openPost(item) { uni.navigateTo({ url: '/pages/post/post?id=' + item.id }) }

	// 点赞/收藏：乐观更新 UI，失败回滚（请求层已全局 toast 错误）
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

	onLoad(load)
	onPullDownRefresh(load)
</script>

<style lang="scss" scoped>
	.page { min-height: 100vh; background: $jx-color-page-bg; }
	.content { padding: $jx-space-base $jx-space-lg $jx-space-lg; }
	.hint { display: block; margin-bottom: $jx-space-base; font-size: $jx-fs-aux; color: $jx-color-aux; }
	.list { display: flex; flex-direction: column; gap: $jx-space-base; }
	.state {
		min-height: 60vh; padding: $jx-space-lg; display: flex; flex-direction: column;
		align-items: center; justify-content: center; gap: $jx-space-base; box-sizing: border-box;
	}
	.state-icon { width: $jx-size-icon-64; height: $jx-size-icon-64; opacity: $jx-opacity-muted; }
	.state-title { font-size: $jx-fs-subtitle; font-weight: 600; color: $jx-color-title; }
	.state-text { font-size: $jx-fs-body; color: $jx-color-aux; text-align: center; }
	.state-action {
		min-width: $jx-size-button-min; height: $jx-size-touch-min; padding: 0 $jx-space-lg;
		border-radius: $jx-radius-pill; background: $jx-color-primary; color: $jx-color-white;
		display: flex; align-items: center; justify-content: center; font-size: $jx-fs-body;
	}
</style>
