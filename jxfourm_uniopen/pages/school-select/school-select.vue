<template>
	<view class="sel-page">
		<!-- 顶部封面图：沉浸式延伸到状态栏（复用热榜层级令牌） -->
		<view class="cover">
			<image class="cover-img" src="/static/beautifulPhoto/changeCompusPoint.png" mode="aspectFill" />
			<view class="cover-mask" />
		</view>

		<!-- 沉浸顶栏浮于封面之上（navigationStyle: custom） -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">选择学校·校区</text>
				<view class="nav-done" :class="{ 'nav-done-off': !selCampus.campusId }" @click="onConfirm">
					完成
				</view>
			</view>
		</view>

		<!-- 搜索（按学校名实时过滤；清空输入即回到完整列表） -->
		<view class="search">
			<image class="search-icon" :src="iconfontIcons['icon-search']" mode="aspectFit" />
			<input
				class="search-input"
				v-model="keyword"
				placeholder="搜索学校名称"
				placeholder-class="ph"
			/>
		</view>

		<!-- 主体：学校列表 → 选中学校后的校区网格 -->
		<scroll-view class="body" scroll-y>
			<view class="wrap">
				<!-- 当前学校·校区（切换前先看清现状） -->
				<view class="current-card" v-if="currentText">
					<view class="current-card__info">
						<text class="current-card__label">当前学校·校区</text>
						<text class="current-card__name">{{ currentText }}</text>
					</view>
					<text class="current-card__tag">切换</text>
				</view>

				<!-- 学校列表（纯文字行，选中高亮 + 「当前」标签） -->
				<view class="school-list">
					<view
						class="school-item"
						:class="{ 'school-item--active': String(curSchoolId) === String(s.id) }"
						v-for="s in filteredSchools"
						:key="s.id"
						@click="pickSchool(s)"
					>
						<text class="school-item__name">{{ s.name }}</text>
						<text class="school-item__tag" v-if="String(curSchoolId) === String(s.id)">当前</text>
					</view>
				</view>

				<view class="empty" v-if="!filteredSchools.length">
					<text class="empty-text">{{ schools.length ? '未找到匹配的学校' : '暂无学校数据' }}</text>
				</view>

				<!-- 点选学校后，其校区网格才出现（不折叠，直接展开） -->
				<template v-if="curSchool">
					<view class="section">
						<view class="section__header">
							<view class="section__bar" />
							<text class="section__title">选择校区</text>
							<text class="section__count">{{ curSchool.campuses.length }} 个</text>
						</view>
						<view class="campus-grid">
							<view
								class="campus-card"
								:class="{ 'campus-card--active': selCampus.campusId === c.id }"
								v-for="c in curSchool.campuses"
								:key="c.id"
								@click="pickCampus(curSchool, c)"
							>
								<view class="campus-card__name">{{ c.name }}</view>
								<text v-if="c.location" class="campus-card__location">{{ c.location }}</text>
							</view>
						</view>
						</view>
					</template>
			</view>
		</scroll-view>

		<!-- 底部确认栏 -->
		<view class="confirm-bar">
			<view
				class="confirm-btn"
				:class="{ 'confirm-off': !selCampus.campusId }"
				@click="onConfirm"
			>
				{{ submitting ? '切换中...' : '确认' }}
			</view>
		</view>
	</view>
</template>

<script setup>
	import { ref, reactive, computed, getCurrentInstance } from 'vue'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { fetchSchoolTree } from '@/api/school.js'
	import { userStore } from '@/stores/user'
	import { appStore } from '@/stores/app'

	// 自定义顶栏状态栏高度
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 当前学校·校区文案（登录归属优先，降级到选择缓存；schoolTree 未含时兜底显示 id）
	const currentText = computed(() => {
		const schoolId = userStore.schoolId || appStore.selectedSchoolId
		const campusId = userStore.campusId || appStore.selectedCampusId
		if (!schoolId && !campusId) return ''
		const tree = appStore.schoolTree || []
		let schoolName = ''
		let campusName = ''
		for (const s of tree) {
			if (String(s.id) === String(schoolId)) schoolName = s.name
			for (const c of s.campuses || []) {
				if (String(c.id) === String(campusId)) campusName = c.name
			}
		}
		if (schoolName && campusName) return schoolName + ' · ' + campusName
		if (schoolName) return schoolName
		if (campusName) return campusName
		return ''
	})

	// eventChannel（回传选中结果给 opener）
	const instance = getCurrentInstance()
	const eventChannel = instance.proxy.getOpenerEventChannel && instance.proxy.getOpenerEventChannel()

	// 学校-校区数据（GET /wechatapi/schools/tree，仅取 campuses）
	const schools = ref([])
	const keyword = ref('')

	// 当前选中的学校 id（点选后其校区网格才展示，避免未选中即展示所有校区干扰视野）
	const curSchoolId = ref('')

	// 选中态（切换校区：仅学校 + 校区，必选校区）
	const selCampus = reactive({ schoolId: '', schoolName: '', campusId: '', campusName: '' })

	// 按学校名过滤
	const filteredSchools = computed(() => {
		const k = keyword.value.trim()
		if (!k) return schools.value
		return schools.value.filter((s) => s.name.indexOf(k) > -1)
	})

	// 当前选中的学校对象
	const curSchool = computed(() => schools.value.find((s) => String(s.id) === String(curSchoolId.value)))

	async function loadSchools() {
		try {
			schools.value = (await fetchSchoolTree()) || []
		} catch (e) {
			schools.value = []
		}
	}

	// 点选学校：其校区网格才出现；切换学校时清空上一学校的校区选择
	function pickSchool(s) {
		if (String(curSchoolId.value) === String(s.id)) return
		curSchoolId.value = s.id
		resetCampus()
	}

	function resetCampus() {
		selCampus.schoolId = ''
		selCampus.schoolName = ''
		selCampus.campusId = ''
		selCampus.campusName = ''
	}

	// 选校区（必选，确定学校 + 校区）
	function pickCampus(s, c) {
		selCampus.schoolId = s.id
		selCampus.schoolName = s.name
		selCampus.campusId = c.id
		selCampus.campusName = c.name
	}

	function onBack() {
		uni.navigateBack({ delta: 1 })
	}

	// 确认：校区必选，先调后端 switch-campus 落库，成功后经 eventChannel 回传
	const submitting = ref(false)

	async function onConfirm() {
		if (submitting.value) return
		if (!selCampus.campusId) {
			uni.showToast({ title: '请先选择校区', icon: 'none' })
			return
		}
		submitting.value = true
		try {
			// 走 userStore：后端落库 + 同步 userInfo/缓存 + 广播 CAMPUS_CHANGED（appStore 同步选中校区）
			await userStore.switchCampus(selCampus.campusId, selCampus.schoolId)
		} catch (e) {
			submitting.value = false
			// 切换失败：请求层已全局提示，停留在本页供用户重试
			return
		}
		submitting.value = false
		const data = {
			schoolId: selCampus.schoolId,
			schoolName: selCampus.schoolName,
			campusId: selCampus.campusId,
			campusName: selCampus.campusName
		}
		if (eventChannel && eventChannel.emit) {
			eventChannel.emit('schoolSelected', data)
		}
		uni.navigateBack({ delta: 1 })
	}

	// 生命周期：页面加载即拉取学校树
	loadSchools()
</script>

<style lang="scss" scoped>
	.sel-page {
		display: flex;
		flex-direction: column;
		height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		font-family: $jx-font-family;
		position: relative;
	}

	/* 顶部封面（沉浸式，延伸到状态栏） */
	.cover {
		position: relative;
		width: 100%;
		height: $jx-size-sel-cover;
		flex-shrink: 0;
	}

	.cover-img {
		position: absolute;
		left: 0;
		top: 0;
		width: 100%;
		height: 100%;
		z-index: $jx-z-hero-bg;
	}

	/* 封面底部白渐变融入页面底色，保证与搜索区衔接自然 */
	.cover-mask {
		position: absolute;
		left: 0;
		bottom: 0;
		width: 100%;
		height: 96rpx;
		z-index: $jx-z-hero-mask;
		background: linear-gradient(0deg, $jx-color-page-bg 0%, $jx-color-white-65 55%, $jx-color-white-0 100%);
		pointer-events: none;
	}

	/* 沉浸顶栏浮于封面之上 */
	.nav {
		position: absolute;
		left: 0;
		top: 0;
		width: 100%;
		z-index: $jx-z-hero-float;
		box-sizing: border-box;
		padding-left: $jx-space-sm;
		padding-right: $jx-space-sm;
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
		border-radius: $jx-radius-pill;
		background: $jx-color-white-65; /* 沉浸顶栏上半透明白胶囊，保证封面插画上可读 */
	}

	.back-icon {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
	}

	.nav-title {
		flex: 1;
		text-align: center;
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
	}

	.nav-done {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-primary;
		flex-shrink: 0;
	}

	.nav-done-off {
		color: $jx-color-aux;
	}

	/* 搜索：负偏移上移，骑在封面底部白区，融入沉浸式视觉 */
	.search {
		display: flex;
		align-items: center;
		gap: $jx-space-sm;
		margin: $jx-space-sm $jx-space-lg 0;
		height: 76rpx;
		padding: 0 $jx-space-md;
		background: $jx-color-card-bg;
		border: 1rpx solid $jx-color-divider-edit;
		box-shadow: 0 8rpx 24rpx rgba(31, 41, 55, 0.06);
		border-radius: $jx-radius-pill;
		box-sizing: border-box;
		flex-shrink: 0;
	}

	.search-icon {
		width: $jx-size-icon-22;
		height: $jx-size-icon-22;
		flex-shrink: 0;
	}

	.search-input {
		flex: 1;
		min-width: 0;
		font-size: $jx-fs-body;
		color: $jx-color-title;
	}

	.ph {
		color: $jx-color-aux;
		font-size: $jx-fs-body;
	}

	/* 主体 */
	.body {
		flex: 1;
		box-sizing: border-box;
		/* 底部留白 = 确认栏高 + 安全区，防止内容被遮挡 */
		padding-bottom: calc(#{$jx-size-save-bar} + env(safe-area-inset-bottom) + #{$jx-space-lg});
	}

	.wrap {
		display: flex;
		flex-direction: column;
		gap: $jx-space-lg;
		padding: $jx-space-md $jx-space-lg 180rpx;
		box-sizing: border-box;
	}

	/* 当前学校·校区卡片（位于学校列表上方，切换前先看清现状） */
	.current-card {
		display: flex;
		align-items: center;
		gap: $jx-space-md;
		padding: $jx-space-md $jx-space-lg;
		background: linear-gradient(135deg, rgba(43, 122, 143, 0.1), rgba(43, 122, 143, 0.04));
		border: 1rpx solid rgba(43, 122, 143, 0.18);
		border-radius: $jx-radius-sel-card;
		box-sizing: border-box;
	}

	.current-card__info {
		flex: 1;
		min-width: 0;
		display: flex;
		flex-direction: column;
		gap: 4rpx;
	}

	.current-card__label {
		font-size: 22rpx;
		color: $jx-color-aux;
	}

	.current-card__name {
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-title;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.current-card__tag {
		flex-shrink: 0;
		font-size: 22rpx;
		font-weight: 600;
		color: $jx-color-primary;
		background: rgba(43, 122, 143, 0.1);
		padding: 6rpx 16rpx;
		border-radius: 8rpx;
	}

	/* 学校列表（纯文字行，参考 miniCommunity 校区切换页） */
	.school-list {
		background: $jx-color-card-bg;
		border-radius: 16rpx;
		overflow: hidden;
		box-shadow: 0 2rpx 8rpx rgba(31, 41, 55, 0.04);
		box-sizing: border-box;
	}

	.school-item {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: space-between;
		min-height: $jx-size-sel-school-h;
		padding: 0 $jx-space-lg;
		border-bottom: 1rpx solid $jx-color-divider-edit;
		box-sizing: border-box;
	}

	.school-item:last-child {
		border-bottom: none;
	}

	.school-item:active {
		background: $jx-color-primary-bg;
	}

	.school-item--active {
		background: rgba(43, 122, 143, 0.08);
	}

	/* 选中学校左侧青色竖条 */
	.school-item--active::before {
		content: '';
		position: absolute;
		left: 0;
		top: 0;
		bottom: 0;
		width: 6rpx;
		background: $jx-color-primary;
	}

	.school-item__name {
		flex: 1;
		min-width: 0;
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-title;
	}

	.school-item__tag {
		flex-shrink: 0;
		margin-left: $jx-space-sm;
		font-size: 22rpx;
		font-weight: 600;
		color: $jx-color-primary;
		background: rgba(43, 122, 143, 0.1);
		padding: 6rpx 16rpx;
		border-radius: 8rpx;
	}

	/* 空态 */
	.empty {
		display: flex;
		align-items: center;
		justify-content: center;
		padding: $jx-space-grid 0;
	}

	.empty-text {
		font-size: $jx-fs-body;
		color: $jx-color-aux;
	}

	/* 分组小节（选择校区） */
	.section {
		display: flex;
		flex-direction: column;
		gap: $jx-space-md;
	}

	.section__header {
		display: flex;
		align-items: center;
		gap: $jx-space-sm;
	}

	.section__bar {
		width: $jx-size-section-bar-w;
		height: $jx-size-section-bar;
		border-radius: $jx-radius-section-bar;
		background: $jx-color-primary;
	}

	.section__title {
		flex: 1;
		font-size: $jx-fs-title;
		font-weight: 700;
		color: $jx-color-title;
	}

	.section__count {
		font-size: $jx-fs-body;
		color: $jx-color-secondary;
		background: $jx-color-primary-bg;
		padding: 4rpx 16rpx;
		border-radius: 16rpx;
	}

	/* 校区卡片网格（2 列，参考 miniCommunity 校区切换页） */
	.campus-grid {
		display: grid;
		grid-template-columns: repeat(2, 1fr);
		gap: $jx-space-sel-grid;
	}

	.campus-card {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: $jx-space-xs;
		padding: $jx-space-md $jx-space-lg;
		background: $jx-color-card-bg;
		border: 2rpx solid $jx-color-divider-edit;
		border-radius: $jx-radius-sel-card;
		box-shadow: 0 2rpx 8rpx rgba(31, 41, 55, 0.04);
		box-sizing: border-box;
		transition: all 0.2s ease;
	}

	.campus-card:active {
		transform: scale(0.97);
	}

	.campus-card--active {
		background: rgba(43, 122, 143, 0.08);
		border-color: $jx-color-primary;
		box-shadow: 0 4rpx 16rpx rgba(43, 122, 143, 0.18);
	}

	.campus-card__name {
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-title;
		text-align: center;
	}

	.campus-card__location {
		font-size: 22rpx;
		color: $jx-color-aux;
		text-align: center;
	}

	/* 底部确认栏 */
	.confirm-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		height: $jx-size-save-bar;
		background: rgba(255, 255, 255, 0.96);
		border-top: $jx-hairline-w solid $jx-color-divider-edit;
		display: flex;
		align-items: center;
		padding: $jx-space-sm $jx-space-lg;
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
		z-index: $jx-z-fixed;
	}

	.confirm-btn {
		flex: 1;
		height: 80rpx;
		border-radius: 16rpx;
		background: $jx-color-primary;
		box-shadow: 0 10rpx 24rpx rgba(43, 122, 143, 0.22);
		color: $jx-color-white;
		font-size: $jx-fs-save;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.confirm-off {
		background: $jx-color-aux;
	}

	.confirm-btn:active {
		opacity: 0.9;
	}
</style>