<template>
	<view class="activity-list-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">活动</text>
				<!-- 预留系统胶囊区域（微信自动渲染 ••• ⊙），不绘制 -->
				<view class="capsule-holder" />
			</view>
		</view>

		<!-- 分段：进行中 / 已结束 / 我报名 -->
		<view class="seg">
			<view class="seg-card">
				<view
					class="seg-item"
					v-for="s in segments"
					:key="s.key"
					:class="{ 'is-on': seg === s.key }"
					@click="seg = s.key"
				>
					<text class="seg-text">{{ s.label }}</text>
				</view>
			</view>
		</view>

		<!-- 滚动列表 -->
		<view class="body">
			<view class="act-card" v-for="a in activities" :key="a.id" @click="onOpen(a)">
				<view class="cover">
					<image v-if="a.cover" class="cover-img" :src="a.cover" mode="aspectFill" />
					<text v-else class="cover-ph">活动封面</text>
				</view>
				<view class="act-info">
					<text class="act-title">{{ a.title }}</text>
					<text v-if="a.timeText" class="act-meta">{{ a.timeText }}</text>
					<text v-if="a.location" class="act-meta">地点 {{ a.location }}</text>
					<text class="act-meta">{{ a.quotaText }}</text>
					<view class="status-tag" :class="a.statusClass">{{ a.statusText }}</view>
				</view>
			</view>

			<!-- 加载更多（兜底，同时兼容 onReachBottom 关闭场景） -->
			<view v-if="!finished && activities.length" class="load-more" @click="loadMore">
				{{ loading ? '加载中...' : '加载更多' }}
			</view>
			<view v-if="loading && !activities.length" class="load-more">
				加载中...
			</view>

			<!-- 空态 -->
			<view v-if="!loading && activities.length === 0" class="empty">
				<text class="empty-text">— 暂无{{ segText }}活动 —</text>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, computed, watch } from 'vue'
	import { onLoad, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { fetchActivities, fetchMyActivities } from '@/api/activity.js'
	import { userStore } from '@/stores/user.js'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	const segments = [
		{ key: 'ongoing', label: '进行中' },
		{ key: 'ended', label: '已结束' },
		{ key: 'joined', label: '我报名' }
	]
	const seg = ref('ongoing')
	const segText = computed(() => (segments.find(s => s.key === seg.value) || {}).label || '')

	// 列表态
	const activities = ref([])
	const loading = ref(false)
	const finished = ref(false)
	let page = 1

	function fmtMD(ts) {
		if (!ts) return ''
		const d = new Date(Number(ts))
		return (d.getMonth() + 1) + '/' + d.getDate()
	}

	function quotaText(a) {
		const max = a.maxParticipants || 0
		if (max === 0) return '名额 不限'
		return '名额 ' + (a.currentParticipants || 0) + ' / ' + max
	}

	function statusMeta(s) {
		if (s === 'ongoing') return { t: '进行中', c: 'is-ongoing' }
		if (s === 'ended') return { t: '已结束', c: 'is-ended' }
		if (s === 'published') return { t: '即将开始', c: 'is-published' }
		return { t: s || '', c: '' }
	}

	function decorate(a) {
		const m = statusMeta(a.status)
		const timeText = '时间 ' + fmtMD(a.startTime) + (a.endTime ? ' - ' + fmtMD(a.endTime) : '')
		return Object.assign({}, a, {
			cover: a.coverUrl || '',
			timeText,
			quotaText: quotaText(a),
			statusText: m.t,
			statusClass: m.c
		})
	}

	async function load() {
		if (loading.value) return
		loading.value = true
		try {
			let res
			if (seg.value === 'joined') {
				if (!userStore.isLogin) {
					uni.showToast({ title: '请先登录后查看', icon: 'none' })
					activities.value = []
					finished.value = true
					return
				}
				res = await fetchMyActivities(page, 20)
			} else {
				const params = { page, size: 20 }
				if (seg.value === 'ended') params.status = 'ended'
				if (userStore.schoolId) params.schoolId = userStore.schoolId
				res = await fetchActivities(params)
			}
			const rows = (res && res.records) || []
			const deco = rows.map(decorate)
			activities.value = page === 1 ? deco : activities.value.concat(deco)
			finished.value = rows.length < 20
		} catch (e) {
			// 请求层已全局提示；失败保留已有数据
		} finally {
			loading.value = false
		}
	}

	function resetAndLoad() {
		page = 1
		finished.value = false
		activities.value = []
		load()
	}

	function loadMore() {
		if (loading.value || finished.value) return
		page += 1
		load()
	}

	onLoad(resetAndLoad)
	onReachBottom(loadMore)
	onPullDownRefresh(() => {
		page = 1
		load().finally(() => uni.stopPullDownRefresh())
	})

	watch(seg, resetAndLoad)

	function onBack() {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
	}

	function onOpen(a) {
		uni.navigateTo({ url: '/pages/activity-detail/activity-detail?id=' + a.id })
	}
</script>

<style lang="scss" scoped>
	.activity-list-page {
		min-height: 100vh;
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
		font-size: $jx-fs-stat;
		font-weight: 700;
		color: $jx-color-title;
	}

	.capsule-holder {
		width: $jx-size-capsule-w;
		height: $jx-size-capsule-h;
		flex-shrink: 0;
	}

	/* 分段 */
	.seg {
		width: 100%;
		padding: $jx-space-lg;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.seg-card {
		display: flex;
		flex-direction: row;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-14;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-4;
		box-sizing: border-box;
	}

	.seg-item {
		flex: 1;
		height: $jx-size-seg-item;
		display: flex;
		align-items: center;
		justify-content: center;
		border-radius: $jx-radius-12;
		box-sizing: border-box;
	}

	.seg-item.is-on {
		background: $jx-color-primary;
	}

	.seg-text {
		font-size: $jx-fs-subtitle;
		font-weight: 400;
		color: $jx-color-body;
	}

	.seg-item.is-on .seg-text {
		font-weight: 700;
		color: $jx-color-white;
	}

	/* 滚动主体：随页面原生滚动（以触发 onReachBottom / 下拉刷新） */
	.body {
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
		padding: 0 $jx-space-lg calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
		box-sizing: border-box;
	}

	/* 活动卡 */
	.act-card {
		display: flex;
		flex-direction: row;
		gap: $jx-space-base;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-card;
		box-sizing: border-box;
	}

	.cover {
		width: $jx-size-cover;
		height: $jx-size-cover;
		border-radius: $jx-radius-12;
		background: $jx-color-img-bg;
		flex-shrink: 0;
		display: flex;
		align-items: center;
		justify-content: center;
		overflow: hidden;
	}

	.cover-img {
		width: 100%;
		height: 100%;
	}

	.cover-ph {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-aux;
	}

	.act-info {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: $jx-space-xs;
	}

	.act-title {
		font-size: $jx-fs-body-lg;
		font-weight: 700;
		color: $jx-color-title;
		line-height: 1.3;
	}

	.act-meta {
		font-size: $jx-fs-aux-sm;
		color: $jx-color-body;
	}

	.status-tag {
		align-self: flex-start;
		margin-top: $jx-space-2;
		padding: #{$jx-space-4} #{$jx-space-14};
		border-radius: $jx-radius-pill;
		font-size: $jx-fs-aux-sm;
		font-weight: 400;
	}

	.status-tag.is-ongoing {
		background: $jx-color-primary;
		color: $jx-color-white;
	}

	.status-tag.is-ended {
		background: $jx-color-chip-bg;
		color: $jx-color-aux;
	}

	.status-tag.is-published {
		background: $jx-color-chip-bg;
		color: $jx-color-body;
	}

	/* 加载更多 */
	.load-more {
		padding: $jx-space-lg 0;
		text-align: center;
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}

	/* 空态 */
	.empty {
		display: flex;
		justify-content: center;
		padding: calc(#{$jx-space-grid-row} * 2) 0;
	}

	.empty-text {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}
</style>
