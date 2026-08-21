<template>
	<view class="hot-page">
		<!-- 顶部主视觉：封面图 + 白色渐变遮罩 + 沉浸返回钮 + 标题区
		     落实 §15.5 / §3.2 自定义导航；navigationStyle: custom -->
		<view class="hero">
			<!-- 封面图（z1） -->
			<!-- 使用 PNG，兼容体验版真机的基础库与图片解码能力 -->
			<image class="hero-img" src="/static/beautifulPhoto/todayHotPageTopPhoto.png" mode="aspectFill" />
			<!-- 白色渐变遮罩（z2），下方淡色融入页面底色（#F5F6F8） -->
			<view class="hero-mask" />
			<!-- 沉浸返回钮（z3） -->
			<view class="nav-float" :style="{ paddingTop: statusBarHeight + 'px' }">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
			</view>
			<!-- 标题区（z3，靠右下沉于封面内） -->
			<view class="hero-text">
				<view class="title-row">
					<text class="title">今日热榜</text>
					<view class="top10-badge">
						<text class="top10-text">TOP 10</text>
					</view>
				</view>
				<text class="date">{{ dateLabel }}</text>
				<text class="subtitle">基于评论热度实时排名 · 每日更新</text>
			</view>
		</view>

		<!-- 榜单区 -->
		<view class="list">
			<view
				v-for="(item, i) in list"
				:key="i"
				class="rank-card"
				@click="onOpen(item)"
			>
				<view class="rank-badge" :class="{ 'rank-badge--off': i >= 3 }">
					<text class="rank-num" :class="{ 'rank-num--off': i >= 3 }">{{ i + 1 }}</text>
				</view>
				<view class="content">
					<text class="rtitle">{{ item.title }}</text>
					<view class="heat-row">
						<view class="flame" />
						<text class="cnt">{{ item.commentCount }} 评论</text>
					</view>
				</view>
				<image class="arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, onMounted } from 'vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { fetchTrending } from '@/api/post'
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'

	// 自定义顶栏需自处理状态栏高度（与首页 / 我的页一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 设计稿样板兜底（接口异常 / 空数据时展示，保证视觉完整；上线后可移除）
	const FALLBACK = [
		{ title: '图书馆通宵自习区要不要开放？', commentCount: 12 },
		{ title: '食堂新窗口的酸菜鱼也太好吃了吧', commentCount: 9 },
		{ title: '毕业季闲置转让：电动车 500 出', commentCount: 7 },
		{ title: '社团招新哪家强？来投个票', commentCount: 6 },
		{ title: '校园 wifi 又卡了，求解决办法', commentCount: 5 },
		{ title: '求推荐考研自习室', commentCount: 4 },
		{ title: '学校附近哪家奶茶最好喝', commentCount: 3 },
		{ title: '宿舍限电到底怎么破', commentCount: 3 },
		{ title: '有没有一起夜跑的搭子', commentCount: 2 },
		{ title: '周末体育馆开放时间表', commentCount: 1 }
	]

	const list = ref([])

	const WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
	const now = new Date()
	const dateLabel = `${now.getMonth() + 1}月${now.getDate()}日 ${WEEK[now.getDay()]}`

	function effectiveCampusId() {
		return userStore.campusId || appStore.selectedCampusId
	}

	async function load() {
		try {
			const campusId = effectiveCampusId()
			const data = await fetchTrending(campusId, 10)
			const mapped = (data || []).map((p) => ({
				id: p.id,
				title: p.title,
				commentCount: p.commentCount || 0
			}))
			// 榜单卡片在「名次徽章」右侧展示标题与评论数，标题过长省略
			list.value = mapped.length ? mapped : FALLBACK
		} catch (e) {
			list.value = FALLBACK
		}
	}

	onMounted(load)

	function onBack() {
		// 非 tab 页，优先回退上一页；无法回退时回首页
		if (getCurrentPages().length > 1) uni.navigateBack()
		else uni.switchTab({ url: '/pages/index/index' })
	}

	function onOpen(item) {
		if (item.id != null) uni.navigateTo({ url: '/pages/post/post?id=' + item.id })
	}
</script>

<style lang="scss" scoped>
	.hot-page {
		min-height: 100vh;
		background: $jx-color-page-bg;
	}

	/* 主视觉 */
	.hero {
		position: relative;
		height: $jx-size-hero;
		width: 100%;
	}

	.hero-img {
		position: absolute;
		left: 0;
		top: 0;
		width: 100%;
		height: 100%;
		z-index: $jx-z-hero-bg;
	}

	.hero-mask {
		position: absolute;
		left: 0;
		top: 220rpx;
		width: 100%;
		height: 200rpx;
		z-index: $jx-z-hero-mask;
		background: linear-gradient(0deg, $jx-color-page-bg 0%, $jx-color-white-65 55%, $jx-color-white-0 100%);
	}

	.nav-float {
		position: absolute;
		left: 0;
		top: 0;
		width: 100%;
		z-index: $jx-z-hero-float;
		box-sizing: border-box;
		padding-left: $jx-space-sm;
		padding-right: $jx-space-sm;
	}

	.back {
		width: $jx-size-rank;
		height: $jx-size-rank;
		border-radius: $jx-radius-pill;
		background: $jx-color-white-65;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.back-icon {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}

	/* 标题区 */
	.hero-text {
		position: absolute;
		left: $jx-space-lg;
		top: 248rpx;
		z-index: $jx-z-hero-float;
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}

	.title-row {
		display: flex;
		align-items: center;
		gap: $jx-space-sm;
	}

	.title {
		font-size: $jx-fs-hot-title;
		font-weight: 800;
		color: $jx-color-hot-title;
	}

	.top10-badge {
		display: flex;
		align-items: center;
		justify-content: center;
		padding: 2rpx 14rpx;
		border-radius: $jx-radius-badge;
		background: linear-gradient(0deg, $jx-color-badge-amber 0%, $jx-color-badge-red 100%);
	}

	.top10-text {
		font-size: $jx-fs-hot-badge;
		font-weight: 700;
		color: $jx-color-white;
	}

	.date {
		font-size: $jx-fs-hot-date;
		font-weight: 600;
		color: $jx-color-hot-date;
	}

	.subtitle {
		font-size: $jx-fs-hot-sub;
		color: $jx-color-hot-subtitle;
	}

	/* 榜单区 */
	.list {
		padding: $jx-space-lg;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	.rank-card {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
		padding: $jx-space-card $jx-space-lg;
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
	}

	.rank-badge {
		flex-shrink: 0;
		width: $jx-size-rank;
		height: $jx-size-rank;
		border-radius: $jx-radius-rank;
		display: flex;
		align-items: center;
		justify-content: center;
		background: linear-gradient(0deg, $jx-color-badge-gold 0%, $jx-color-badge-amber 100%);
	}

	/* TOP3 之后名次徽章转灰渐变 */
	.rank-badge--off {
		background: linear-gradient(0deg, $jx-color-badge-off 0%, $jx-color-badge-off-2 100%);
	}

	.rank-num {
		font-size: $jx-fs-hot-rank;
		font-weight: 800;
		color: $jx-color-white;
	}

	.rank-num--off {
		font-size: $jx-fs-hot-rank-2;
		color: $jx-color-hot-subtitle;
	}

	.content {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}

	.rtitle {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-hot-title;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.heat-row {
		display: flex;
		align-items: center;
		gap: $jx-space-6;
	}

	.flame {
		width: $jx-size-heat-dot;
		height: $jx-size-heat-dot;
		border-radius: $jx-radius-pill;
		background: linear-gradient(0deg, $jx-color-badge-amber 0%, $jx-color-badge-red 100%);
	}

	.cnt {
		font-size: $jx-fs-body;
		color: $jx-color-hot-comment;
	}

	.arrow {
		flex-shrink: 0;
		width: 40rpx;
		height: 40rpx;
	}
</style>
