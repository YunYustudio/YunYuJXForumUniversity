<template>
	<view class="edit-page">
		<!-- 自定义顶栏：navigationStyle: custom，自处理状态栏高度；右侧为系统胶囊留白 -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="top-bar">
				<view class="back" @click="onBack">
					<image class="back-icon" :src="iconfontIcons['icon-fanhui']" mode="aspectFit" />
				</view>
				<text class="nav-title">编辑资料</text>
				<!-- 顶栏「保存」文本动作（与底部保存栏同逻辑） -->
				<view class="nav-save" @click="onSave">保存</view>
			</view>
		</view>

		<!-- 滚动主体 -->
		<scroll-view class="body" scroll-y>
			<!-- 基础资料组 -->
		<view class="group">
			<view class="card">
					<!-- 头像：open-type=chooseAvatar（微信头像填写能力，合规） -->
					<view class="row row-center">
						<text class="label">头像</text>
						<button class="avatar-btn" open-type="chooseAvatar" @chooseavatar="onChooseAvatar">
							<image v-if="form.avatarUrl" class="avatar-img" :src="form.avatarUrl" mode="aspectFill" />
							<view v-else class="avatar">{{ initial }}</view>
						</button>
					</view>

					<!-- 昵称 -->
					<view class="row">
						<text class="label">昵称</text>
						<input
							class="input"
							type="nickname"
							v-model="form.nickname"
							placeholder="请输入昵称"
							placeholder-class="ph"
							maxlength="20"
						/>
					</view>

					<!-- 性别：男 / 女 二选一（后端仅 male/female） -->
					<view class="row row-tap" @click="selectGender">
						<text class="label">性别</text>
						<text class="value" :class="{ 'value-ph': !form.gender }">
							{{ genderText || '请选择' }}
						</text>
						<image class="arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
					</view>

					<!-- 手机号：仅走 getPhoneNumber，前端绝不展示明文 -->
					<view class="row">
						<text class="label">手机号</text>
						<text class="value">{{ form.phone || '未绑定' }}</text>
						<button class="action-btn" open-type="getPhoneNumber" @getphonenumber="onGetPhone">
							更换
						</button>
					</view>

					<!-- 简介：多行，可超出单行高度 -->
					<view class="row row-textarea">
						<text class="label">简介</text>
						<textarea
							class="textarea"
							v-model="form.intro"
							placeholder="介绍一下自己吧"
							placeholder-class="ph"
							maxlength="80"
						/>
					</view>
				</view>
			</view>

			<!-- 教育信息组 -->
		<view class="group">
			<view class="card">
					<!-- 学校·校区：必填，跳转 school-select 经 eventChannel 回传 -->
					<view class="row row-tap" @click="goSchoolSelect">
						<text class="req">*</text>
						<text class="label">学校·校区</text>
						<text class="value flex1" :class="{ 'value-ph': !form.schoolName }">
							{{ schoolSummary || '请选择学校与校区' }}
						</text>
						<image class="arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
					</view>

					<!-- 学号：选填 -->
					<view class="row">
						<text class="label">学号</text>
						<input
							class="input"
							v-model="form.studentNo"
							placeholder="选填"
							placeholder-class="ph"
							maxlength="30"
						/>
					</view>

					<!-- 班级：选填 -->
					<view class="row">
						<text class="label">班级</text>
						<input
							class="input"
							v-model="form.className"
							placeholder="选填"
							placeholder-class="ph"
							maxlength="30"
						/>
					</view>

					<!-- 学历：选填 -->
					<view class="row row-tap" @click="selectEducation">
						<text class="label">学历</text>
						<text class="value" :class="{ 'value-ph': !form.education }">
							{{ form.education || '选填' }}
						</text>
						<image class="arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
					</view>

					<!-- 入学年份：选填 -->
					<view class="row row-tap" @click="selectEnrollYear">
						<text class="label">入学年份</text>
						<text class="value" :class="{ 'value-ph': !form.enrollYear }">
							{{ form.enrollYear || '选填' }}
						</text>
						<image class="arrow" :src="iconfontIcons['icon-arrow-right']" mode="aspectFit" />
					</view>

					<!-- 年级：选填 -->
					<view class="row">
						<text class="label">年级</text>
						<input
							class="input"
							v-model="form.grade"
							placeholder="选填"
							placeholder-class="ph"
							maxlength="20"
						/>
					</view>
				</view>
			</view>
		</scroll-view>

		<!-- 底部固定保存栏 -->
		<view class="save-bar">
			<view class="save-btn" @click="onSave">保 存</view>
		</view>
	</view>
</template>

<script setup>
	import { reactive, computed } from 'vue'
	import { onShow } from '@dcloudio/uni-app'
	import iconfontIcons from '@/utils/iconfont-icons.js'
	import { toastTodo } from '@/utils/toast'
	import userStore from '@/stores/user.js'
	import { fetchSchoolTree } from '@/api/school.js'

	// 自定义顶栏需自处理状态栏高度（与 profile / mine 一致）
	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0

	// 表单；进入页面时从当前用户资料接口回填
	const form = reactive({
		avatarUrl: '',
		nickname: '半糖去冰',
		gender: 'male', // male / female
		phone: '138****8888',
		intro: '一个爱拍照、爱干饭的理工男',
		// 教育信息（仅 school+campus 必填）
		schoolId: '',
		schoolName: '',
		campusId: '',
		campusName: '',
		collegeId: '',
		collegeName: '',
		majorId: '',
		majorName: '',
		studentNo: '',
		className: '',
		education: '',
		enrollYear: '',
		grade: ''
	})

	async function loadProfile() {
		try {
			const info = await userStore.fetchUserInfo()
			Object.assign(form, {
				avatarUrl: info.avatar || '',
				nickname: info.nickname || '',
				gender: info.gender || '',
				phone: info.phoneMasked || '',
				intro: info.bio || '',
				schoolId: info.schoolId || '',
				campusId: info.campusId || '',
				collegeId: info.collegeId || '',
				majorId: info.majorId || '',
				studentNo: info.studentId || '',
				className: info.className || '',
				education: info.education || '',
				enrollYear: info.enrollYear || '',
				grade: info.grade || ''
			})
			if (form.schoolId && form.campusId) {
				const tree = await fetchSchoolTree()
				const school = (tree || []).find((item) => String(item.id) === String(form.schoolId))
				const campus = school && (school.campuses || []).find((item) => String(item.id) === String(form.campusId))
				form.schoolName = school ? school.name : ''
				form.campusName = campus ? campus.name : ''
			}
		} catch (e) {
			uni.showToast({ title: '资料加载失败', icon: 'none' })
		}
	}

	onShow(loadProfile)

	// 头像首字（取昵称首字符）
	const initial = computed(() => (form.nickname ? form.nickname.charAt(0) : ''))

	// 性别展示
	const genderText = computed(() => {
		if (form.gender === 'male') return '男'
		if (form.gender === 'female') return '女'
		return ''
	})

	// 学校·校区汇总文案
	const schoolSummary = computed(() => {
		if (form.schoolName && form.campusName) {
			return `${form.schoolName} · ${form.campusName}`
		}
		return ''
	})

	// 返回
	function onBack() {
		uni.navigateBack({ delta: 1, fail: () => uni.switchTab({ url: '/pages/mine/mine' }) })
	}

	// 头像选择（微信头像填写能力，合规；真实场景需先上传 avatarUrl 再随资料保存）
	function onChooseAvatar(e) {
		// e.detail.avatarUrl 为微信返回的临时头像地址
		form.avatarUrl = e.detail.avatarUrl
	}

	// 手机号更换（仅走 getPhoneNumber，code 交由后端换取，前端不触明文）
	function onGetPhone(e) {
		// 真实：e.detail.code → 后端绑定；此处为 UI 占位
		toastTodo('手机号已更换')
	}

	// 性别选择
	function selectGender() {
		uni.showActionSheet({
			itemList: ['男', '女'],
			success: (res) => {
				form.gender = res.tapIndex === 0 ? 'male' : 'female'
			}
		})
	}

	// 学历选择
	function selectEducation() {
		uni.showActionSheet({
			itemList: ['专科', '本科', '硕士', '博士'],
			success: (res) => {
				form.education = ['专科', '本科', '硕士', '博士'][res.tapIndex]
			}
		})
	}

	// 入学年份选择
	function selectEnrollYear() {
		const years = ['2026', '2025', '2024', '2023', '2022', '2021']
		uni.showActionSheet({
			itemList: years,
			success: (res) => {
				form.enrollYear = years[res.tapIndex]
			}
		})
	}

	// 跳转学校·校区选择；eventChannel 回传选中结果
	function goSchoolSelect() {
		uni.navigateTo({
			url: '/pages/school-select/school-select',
			events: {
				schoolSelected: (data) => {
					form.schoolId = data.schoolId
					form.schoolName = data.schoolName
					form.campusId = data.campusId
					form.campusName = data.campusName
					form.collegeId = data.collegeId || ''
					form.collegeName = data.collegeName || ''
					form.majorId = data.majorId || ''
					form.majorName = data.majorName || ''
				}
			}
		})
	}

	// 保存（必填校验 + 组装 payload；真实走 PUT /wechatapi/user/profile 局部更新）
	function onSave() {
		if (!form.schoolId || !form.campusId) {
			uni.showToast({ title: '请先选择学校与校区', icon: 'none' })
			return
		}
		const payload = {
			nickname: form.nickname,
			gender: form.gender,
			avatar: form.avatarUrl,
			bio: form.intro,
			schoolId: form.schoolId,
			campusId: form.campusId,
			collegeId: form.collegeId || undefined,
			majorId: form.majorId || undefined,
			studentId: form.studentNo || undefined,
			className: form.className || undefined,
			education: form.education || undefined,
			enrollYear: form.enrollYear || undefined,
			grade: form.grade || undefined
		}
		userStore.updateProfile(payload).then(() => {
			uni.showToast({ title: '保存成功', icon: 'success' })
		}).catch(() => {
			uni.showToast({ title: '保存失败，请重试', icon: 'none' })
		})
	}
</script>

<style lang="scss" scoped>
	.edit-page {
		display: flex;
		flex-direction: column;
		height: 100vh;
		box-sizing: border-box;
		background: $jx-color-page-bg;
		font-family: $jx-font-family;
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
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
	}

	.nav-save {
		font-size: $jx-fs-title;
		font-weight: 600;
		color: $jx-color-primary;
		flex-shrink: 0;
	}

	/* 滚动主体 */
	.body {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
		padding: 0 $jx-space-lg;
		/* 底部留白 = 保存栏高 + 安全区，防止内容被遮挡 */
		padding-bottom: calc(#{$jx-size-save-bar} + env(safe-area-inset-bottom) + #{$jx-space-lg});
		box-sizing: border-box;
	}

	/* 分组 */
	.group {
		display: flex;
		flex-direction: column;
		gap: $jx-space-sm;
	}

	.group-tip {
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
		line-height: 1.4;
		padding: $jx-space-sm $jx-space-md;
	}

	/* 区块卡 */
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-xs 0;
		box-sizing: border-box;
	}

	/* 行 */
	.row {
		display: flex;
		align-items: center;
		min-height: $jx-size-row;
		padding: 0 $jx-space-md;
		box-sizing: border-box;
		border-bottom: $jx-hairline-w solid $jx-color-divider-edit;
	}

	.row:last-child {
		border-bottom: none;
	}

	.row-center {
		justify-content: space-between;
	}

	.row-tap:active {
		background: $jx-color-primary-bg;
	}

	.label {
		width: $jx-size-label-w;
		flex-shrink: 0;
		font-size: $jx-fs-body-lg;
		font-weight: 500;
		color: $jx-color-title;
	}

	.req {
		width: $jx-fs-required;
		flex-shrink: 0;
		font-size: $jx-fs-required;
		font-weight: 700;
		color: $jx-color-danger-required;
		line-height: 1;
	}

	.value {
		flex: 1;
		min-width: 0;
		font-size: $jx-fs-subtitle;
		color: $jx-color-body;
		text-align: right;
		overflow: hidden;
		white-space: nowrap;
		text-overflow: ellipsis;
	}

	.value.flex1 {
		text-align: right;
	}

	.value-ph {
		color: $jx-color-aux;
	}

	.arrow {
		width: $jx-size-icon-20;
		height: $jx-size-icon-20;
		flex-shrink: 0;
		margin-left: $jx-space-sm;
	}

	/* 输入 */
	.input {
		flex: 1;
		min-width: 0;
		text-align: right;
		font-size: $jx-fs-subtitle;
		color: $jx-color-title;
	}

	.ph {
		color: $jx-color-aux;
		font-size: $jx-fs-subtitle;
	}

	/* 头像按钮（重置原生 button 样式） */
	.avatar-btn {
		margin: 0;
		padding: 0;
		border: none;
		background: transparent;
		line-height: normal;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.avatar-btn::after {
		border: none;
	}

	.avatar {
		width: $jx-size-avatar-edit;
		height: $jx-size-avatar-edit;
		border-radius: $jx-radius-pill;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-body-lg;
		font-weight: 600;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.avatar-img {
		width: $jx-size-avatar-edit;
		height: $jx-size-avatar-edit;
		border-radius: $jx-radius-pill;
	}

	/* 手机号「更换」动作按钮（重置原生 button 样式） */
	.action-btn {
		margin: 0;
		padding: 0 $jx-space-sm;
		border: none;
		background: transparent;
		line-height: normal;
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-primary;
		flex-shrink: 0;
	}

	.action-btn::after {
		border: none;
	}

	/* 简介多行 */
	.row-textarea {
		align-items: flex-start;
		padding-top: $jx-space-sm;
		padding-bottom: $jx-space-sm;
	}

	.textarea {
		flex: 1;
		min-width: 0;
		text-align: right;
		font-size: $jx-fs-subtitle;
		color: $jx-color-title;
		height: 120rpx;
	}

	/* 底部保存栏 */
	.save-bar {
		position: fixed;
		left: 0;
		right: 0;
		bottom: 0;
		height: $jx-size-save-bar;
		background: $jx-color-card-bg;
		border-top: $jx-hairline-w solid $jx-color-divider-edit;
		display: flex;
		align-items: center;
		padding: 0 $jx-space-lg;
		padding-bottom: env(safe-area-inset-bottom);
		box-sizing: border-box;
		z-index: $jx-z-fixed;
	}

	.save-btn {
		flex: 1;
		height: 72rpx;
		border-radius: $jx-radius-lg;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-save;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	.save-btn:active {
		opacity: 0.9;
	}
</style>
