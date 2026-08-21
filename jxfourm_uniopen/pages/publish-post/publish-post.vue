<template>
	<view class="page" @click="tipOpen = false">
		<!-- 自定义导航栏（落实 §3.2 / §15.5 + 设计稿：顶栏透明 / 主色文字） -->
		<view class="nav" :style="{ paddingTop: statusBarHeight + 'px' }">
			<view class="nav__bar" :style="{ height: navH + 'px' }">
				<view class="nav__back" @click="onBack">
					<text class="nav__chevron">‹</text>
				</view>
				<text class="nav__title">发布帖子</text>
				<view class="nav__holder" />
			</view>
		</view>

		<scroll-view scroll-y class="body">
			<!-- 审核提示条 -->
			<view class="audit">
				<view class="audit__icon"><text class="audit__bang">!</text></view>
				<text class="audit__text">禁止发布相似帖子，广告营销，引流二维码等内容</text>
			</view>

			<!-- 标题区 -->
			<view class="card">
				<view class="field">
					<input
						class="field__input"
						v-model="title"
						maxlength="40"
						placeholder="请输入帖子标题（必填）"
						placeholder-class="ph"
					/>
					<text class="counter"><text class="counter__cur">{{ title.length }}</text>/40</text>
				</view>
			</view>

			<!-- 正文区 -->
			<view class="card">
				<view class="textarea-wrap">
					<textarea
						class="textarea"
						v-model="content"
						maxlength="500"
						placeholder="说点什么吧…邀请大家一起讨论"
						placeholder-class="ph"
					/>
					<text class="counter"><text class="counter__cur">{{ content.length }}</text>/500</text>
				</view>
			</view>

			<!-- 添加图片区 -->
			<view class="card">
				<view class="grid">
					<view v-for="(image, index) in images" :key="image.id" class="grid__cell grid__cell--image">
						<image class="grid__img" :src="image.url || image.path" mode="aspectFill" />
						<view class="grid__remove" @click.stop="removeImage(index)">×</view>
						<view v-if="image.status === 'uploading'" class="grid__loading">上传中</view>
						<view v-else-if="image.status === 'error'" class="grid__error" @click.stop="retryImage(index)">重试</view>
					</view>
					<view v-if="images.length < 9" class="grid__cell grid__cell--add" @tap.stop="onPickImage">
						<text class="grid__plus">+</text>
					</view>
				</view>
			</view>

			<!-- 功能选项区 -->
			<view class="card card--rows">
				<view class="row">
					<text class="row__label">发布后置顶</text>
					<view
						class="switch"
						:class="{ 'switch--on': topPriority }"
						@click="topPriority = !topPriority"
					>
						<view class="switch__knob" />
					</view>
				</view>
				<view class="divider" />
				<view class="row row--tap" @click="onContact">
					<text class="row__label">填写联系方式</text>
					<view v-if="contactValue" class="row__value">
						<image class="row__value-icon" :src="currentContactIcon" mode="aspectFit" />
						<text class="row__value-text">{{ contactValue }}</text>
					</view>
					<text v-else class="row__value">选填 ›</text>
				</view>
			</view>

			<!-- 板块选择卡 -->
			<view class="card">
				<view class="board" @click="onPickBoard">
					<text class="board__text" :class="{ 'board__text--set': board }">{{ board || '请选择板块' }}</text>
					<text class="board__chev">▾</text>
				</view>
			</view>

			<!-- 发帖小贴士（点击灯泡下拉弹窗） -->
			<view class="tip">
				<view class="tip__head">
					<view class="tip__icon" @click.stop="tipOpen = !tipOpen">
						<image class="tip__bulb" :src="iconfontIcons['icon-xiaotieshi']" mode="aspectFit" />
					</view>
					<text class="tip__title">发帖小贴士</text>
				</view>
				<view :style="{ top: (statusBarHeight + navH + 8) + 'px' }" :class="['tip__pop', { 'tip__pop--open': tipOpen }]" @click.stop>
					<view class="tip__pop-arrow" />
					<view class="tip__pop-island"><view class="tip__pop-dot" /><text>发帖小贴士</text><text class="tip__pop-close" @click="tipOpen = false">×</text></view>
					<scroll-view scroll-y class="tip__pop-scroll">
						<view v-for="(item, i) in tipItems" :key="i" class="tip__item">
							<text class="tip__item-t">{{ item.title }}</text>
							<text class="tip__item-d" selectable>{{ item.text }}</text>
						</view>
					</scroll-view>
				</view>
			</view>

			<view class="body__pad" />
		</scroll-view>

		<!-- 底部发布栏 -->
		<view class="footer">
			<view class="footer__cta" @click="onSubmit">确认发布</view>
		</view>
		<view v-if="contactEditor" class="contact-mask" @click="contactEditor = false">
			<view class="contact-panel" @click.stop>
				<text class="contact-title">填写联系方式</text>
				<view class="contact-types">
					<view
						v-for="opt in contactOptions"
						:key="opt.value"
						class="contact-type"
						:class="{ 'contact-type--on': contactType === opt.value }"
						@click="onContactTypeChange(opt)"
					>
						<image class="contact-type__icon" :src="opt.icon" mode="aspectFit" />
						<text class="contact-type__label">{{ opt.label }}</text>
					</view>
				</view>
				<input v-model="draftContact" class="contact-input" maxlength="128" :placeholder="contactPlaceholder" />
				<view class="contact-actions"><text @click="contactEditor = false">取消</text><text class="confirm" @click="saveContact">确定</text></view>
			</view>
		</view>
	</view>
</template>

<script setup>
	import { computed, onMounted, ref } from 'vue'
	import { requireLogin } from '@/utils/login-guard'
	import { fetchBoards } from '@/api/board'
	import { createPost } from '@/api/post'
	import { uploadImage } from '@/api/upload'
import { requirePrivacy } from '@/utils/privacy'
import iconfontIcons from '@/utils/iconfont-icons.js'

	const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0
	const navH = 44
	const title = ref('')
	const content = ref('')
	const topPriority = ref(true)
	const board = ref('')
	const boardId = ref(null)
	const boards = ref([])
	const submitting = ref(false)
	const images = ref([])
	const contactEditor = ref(false)
	const contactType = ref('qq')
	const contactValue = ref('')
	const draftContact = ref('')
	const contactOptions = [
		{ label: 'QQ', value: 'qq', icon: iconfontIcons['icon-qq'] },
		{ label: '微信', value: 'wechat', icon: iconfontIcons['icon-weixin'] }
	]
	const currentContactIcon = computed(() => {
		const opt = contactOptions.find((o) => o.value === contactType.value)
		return opt ? opt.icon : ''
	})
	const contactPlaceholder = computed(() => (contactType.value === 'wechat' ? '请输入微信号' : '请输入QQ号'))
	const tipOpen = ref(false)
	const tipItems = [
		{ title: '发帖之前，先搜一搜', text: '想要求助、想找资源、想问经验，先在搜索框里敲几个关键词。九成的问题早就有人问过了，精华区里可能就有现成答案，搜一下再发，既省自己的时间，也避免社区被重复帖刷屏。实在没找到，再发帖不迟。' },
		{ title: '选对板块，让帖子被对的人看见', text: '二手出闲置就去交易区，找饭搭子就去生活区，复习资料去学习互助区。帖子发错了地方，管理员会帮你移到正确的板块，但曝光已经浪费了。发之前花五秒钟看一眼板块简介，回报率最高。' },
		{ title: '标题是帖子的门面，别当标题党', text: '“求助”“进来看看”“懂的都懂”这种标题，路人根本不知道你要干什么。好标题一句话说清三件事：是什么、要什么、在哪。比如“出九成新自行车，东区宿舍自提，150元”——信息完整，想买的人一眼就懂。' },
		{ title: '正文把背景交代完整', text: '问问题要说清时间、地点、已经试过什么；出二手要写明入手价、使用程度、交易地点；失物招领要写清遗失的时间和位置。信息越完整，别人回复越省力。配图能拍就拍，一张实拍图胜过十行描述。' },
		{ title: '保护自己的隐私，也尊重别人的', text: '身份证号、银行卡、宿舍门牌号、学号这类敏感信息不要写在公开帖子里。别人发的照片、聊天记录，未经允许不要转发、不要“挂人”。文明发言是对自己最好的保护。' },
		{ title: '转载内容，记得注明来源', text: '转发课件、笔记、攻略没问题，但请带上出处或原作者信息，这是对创作者的基本尊重，也能避免版权麻烦。' },
		{ title: '涉及交易和钱财，多留一个心眼', text: '凡是先交押金、先付定金、引导私下转账的“兼职”“代购”“内部渠道”，九成是骗局。贵重物品交易尽量约在校内公共场所当面验货。' },
		{ title: '收到回复，及时道谢和结帖', text: '问题解决了回来回复一声“已解决”，东西卖掉了把帖子状态改成“已出”。一个小动作，让后来搜到这条帖子的同学少走弯路，也让愿意帮忙的人下次还愿意出手。' },
		{ title: '写在最后', text: '校园社区的温度，是每一个认真发帖的人共同攒出来的。你的每一条好帖子，都在让这个社区变得更值得来。发帖愉快，我们评论区见。' }
	]

	function onBack() {
		uni.navigateBack({ delta: 1, fail: () => uni.switchTab({ url: '/pages/index/index' }) })
	}
	async function onPickImage() {
		try {
			// 敏感接口调用前先完成微信隐私授权（errno=112 合规），拒绝则中止
			await requirePrivacy()
		} catch (e) {
			uni.showToast({ title: '需要同意隐私协议才能选择图片', icon: 'none' })
			return
		}
		uni.showToast({ title: '正在打开相册', icon: 'none', duration: 700 })
		const remaining = 9 - images.value.length
		if (remaining <= 0) {
			uni.showToast({ title: '最多选择9张图片', icon: 'none' })
			return
		}
		uni.chooseMedia({
			count: remaining,
			mediaType: ['image'],
			sizeType: ['compressed'],
			sourceType: ['album', 'camera'],
			success: ({ tempFiles = [] }) => tempFiles.forEach((file) => addImage(file.tempFilePath)),
			fail: (error) => {
				const msg = (error && error.errMsg) || '未知错误'
				if (msg.includes('cancel')) return
				uni.showModal({
					title: '无法打开图片选择器',
					content: msg,
					showCancel: false,
					confirmText: '我知道了'
				})
			}
		})
	}
	function addImage(path) {
		const item = { id: 'img_' + Date.now() + '_' + Math.random().toString(36).slice(2, 8), path, url: '', status: 'uploading' }
		images.value.push(item)
		uploadImage(path).then((data) => {
			item.url = typeof data === 'string' ? data : (data?.url || data?.path || '')
			if (!item.url) throw new Error('上传接口未返回图片地址')
			item.status = 'done'
		}).catch(() => { item.status = 'error' })
	}
	function removeImage(index) { images.value.splice(index, 1) }
	function retryImage(index) {
		const item = images.value[index]
		if (!item) return
		item.status = 'uploading'
		uploadImage(item.path).then((data) => {
			item.url = typeof data === 'string' ? data : (data?.url || data?.path || '')
			if (!item.url) throw new Error('上传接口未返回图片地址')
			item.status = 'done'
		}).catch(() => { item.status = 'error' })
	}
	function onContact() {
		draftContact.value = contactValue.value
		contactEditor.value = true
	}
	function onContactTypeChange(opt) { contactType.value = opt.value }
	function saveContact() { contactValue.value = draftContact.value.trim(); contactEditor.value = false }
	function onPickBoard() {
		if (!boards.value.length) {
			uni.showToast({ title: '暂无可用板块', icon: 'none' })
			return
		}
		uni.showActionSheet({
			itemList: boards.value.map((item) => item.title),
			success: (res) => {
				const selected = boards.value[res.tapIndex]
				board.value = selected.title
				boardId.value = selected.id
			}
		})
	}
	async function onSubmit() {
		if (!requireLogin('发布帖子')) return
		if (!title.value.trim()) {
			uni.showToast({ title: '请填写帖子标题', icon: 'none' })
			return
		}
		if (!boardId.value) {
			uni.showToast({ title: '请选择板块', icon: 'none' })
			return
		}
		if (submitting.value) return
		if (images.value.some((item) => item.status === 'uploading')) {
			uni.showToast({ title: '图片上传中，请稍候', icon: 'none' })
			return
		}
		if (images.value.some((item) => item.status === 'error' || !item.url)) {
			uni.showToast({ title: '有图片上传失败，请重试或删除', icon: 'none' })
			return
		}
		submitting.value = true
		try {
			const result = await createPost({
				boardId: boardId.value,
				title: title.value.trim(),
				content: content.value.trim(),
				images: images.value.map((item) => item.url), contactType: contactValue.value ? contactType.value : null, contactValue: contactValue.value || null
			})
			uni.showToast({ title: result?.message || '发布成功', icon: 'none' })
			setTimeout(() => uni.switchTab({ url: '/pages/index/index' }), 800)
		} finally {
			submitting.value = false
		}
	}

	onMounted(async () => {
		try {
			boards.value = (await fetchBoards()) || []
		} catch (e) {
			boards.value = []
		}
	})
</script>

<style lang="scss" scoped>
	.page {
		min-height: 100vh;
		background: $jx-color-page-bg;
		display: flex;
		flex-direction: column;
	}

	/* 自定义导航栏 */
	.nav {
		background: $jx-color-page-bg;
		flex-shrink: 0;
	}
	.nav__bar {
		display: flex;
		align-items: center;
		justify-content: space-between;
		padding: 0 $jx-space-base;
	}
	.nav__back {
		width: $jx-size-back;
		height: $jx-size-back;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.nav__chevron {
		font-size: $jx-fs-display;
		line-height: 1;
		color: $jx-color-title;
		font-weight: 400;
	}
	.nav__title {
		flex: 1;
		text-align: center;
		font-size: $jx-fs-display;
		font-weight: 700;
		color: $jx-color-title;
	}
	.nav__holder {
		width: $jx-size-back;
		height: $jx-size-back;
	}

	/* 内容区 */
	.body {
		flex: 1;
		padding: $jx-space-base $jx-space-base 0;
		box-sizing: border-box;
	}
	.body__pad {
		height: calc(#{$jx-size-save-bar} + env(safe-area-inset-bottom));
	}

	/* 审核提示条 */
	.audit {
		display: flex;
		align-items: center;
		gap: $jx-space-base;
		background: $jx-color-amber-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-base $jx-space-card;
		margin-bottom: $jx-space-base;
	}
	.audit__icon {
		flex: 0 0 auto;
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
		border-radius: $jx-radius-pill;
		background: $jx-color-bulb;
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.audit__bang {
		font-size: $jx-fs-aux-sm;
		line-height: 1;
		color: $jx-color-errand-amount;
		font-weight: 700;
	}
	.audit__text {
		font-size: $jx-fs-body;
		color: $jx-color-amber-text;
		line-height: 1.4;
	}

	/* 卡片 */
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: $jx-space-lg;
		margin-bottom: $jx-space-base;
	}
	.card--rows {
		padding: 0;
	}

	/* 标题输入 */
	.field {
		display: flex;
		align-items: center;
		justify-content: space-between;
		background: $jx-color-chip-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-card;
	}
	.field__input {
		flex: 1;
		font-size: $jx-fs-body-lg;
		color: $jx-color-title;
	}

	/* 正文输入 */
	.textarea-wrap {
		display: flex;
		flex-direction: column;
		justify-content: space-between;
		background: $jx-color-chip-bg;
		border-radius: $jx-radius-12;
		padding: $jx-space-card;
		height: $jx-size-body-input;
		box-sizing: border-box;
	}
	.textarea {
		width: 100%;
		font-size: $jx-fs-body-lg;
		color: $jx-color-title;
		line-height: 1.4;
	}
	.counter {
		align-self: flex-end;
		font-size: $jx-fs-aux;
		color: $jx-color-aux;
	}
	.counter__cur {
		color: $jx-color-title;
	}

	/* 九宫格图位 */
	.grid {
		display: flex;
		flex-direction: row;
		gap: $jx-space-base;
	}
	.grid__cell {
		width: $jx-size-pub-img;
		height: $jx-size-pub-img;
		border-radius: $jx-radius-12;
		background: $jx-color-img-cell;
	}
	.grid__cell--add {
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.grid__plus {
		font-size: $jx-fs-stat;
		line-height: 1;
		color: $jx-color-aux;
		font-weight: 300;
	}

	/* 功能选项行 */
	.row {
		display: flex;
		align-items: center;
		justify-content: space-between;
		height: $jx-size-row;
		padding: 0 $jx-space-card;
	}
	.row--tap {
		justify-content: space-between;
	}
	.row__label {
		font-size: $jx-fs-body;
		font-weight: 600;
		color: $jx-color-title;
	}
	.row__chev {
		font-size: $jx-fs-body-lg;
		color: $jx-color-aux;
		line-height: 1;
	}
	.row__value { display: flex; align-items: center; gap: $jx-space-6; max-width: 62%; color: $jx-color-aux; font-size: $jx-fs-body; }
	.row__value-icon { width: $jx-size-icon-32; height: $jx-size-icon-32; flex-shrink: 0; }
	.row__value-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
	.contact-mask { position: fixed; inset: 0; z-index: 20; background: $jx-color-mask; display: flex; align-items: flex-end; }
	.contact-panel { width: 100%; box-sizing: border-box; background: $jx-color-card-bg; border-radius: $jx-radius-lg $jx-radius-lg 0 0; padding: $jx-space-lg; }
	.contact-title { display: block; text-align: center; font-size: $jx-fs-subtitle; font-weight: 700; color: $jx-color-title; margin-bottom: $jx-space-lg; }
	.contact-types { display: flex; gap: $jx-space-base; margin-bottom: $jx-space-base; }
	.contact-type { flex: 1; height: $jx-size-row; display: flex; align-items: center; justify-content: center; gap: $jx-space-6; background: $jx-color-chip-bg; border-radius: $jx-radius-12; border: $jx-hairline-w solid transparent; box-sizing: border-box; }
	.contact-type--on { border-color: $jx-color-primary; background: $jx-color-primary-bg; }
	.contact-type__icon { width: $jx-size-icon-32; height: $jx-size-icon-32; flex-shrink: 0; }
	.contact-type__label { font-size: $jx-fs-body; font-weight: 600; color: $jx-color-title; }
	.contact-input { width: 100%; height: 44px; line-height: 44px; background: $jx-color-chip-bg; border-radius: $jx-radius-12; padding: 0 $jx-space-card; box-sizing: border-box; color: $jx-color-title; margin-bottom: $jx-space-base; font-size: $jx-fs-body; }
	.contact-actions { display: flex; justify-content: flex-end; gap: $jx-space-lg; color: $jx-color-aux; padding-top: $jx-space-base; }
	.contact-actions .confirm { color: $jx-color-primary; font-weight: 700; }
	.divider {
		height: $jx-hairline-w;
		background: $jx-color-divider-edit;
	}

	/* 自定义开关 */
	.switch {
		width: $jx-size-switch-w;
		height: $jx-size-switch-h;
		border-radius: $jx-radius-switch;
		background: $jx-color-chip-bg;
		padding: $jx-space-6;
		box-sizing: border-box;
		display: flex;
		align-items: center;
		transition: background 0.2s ease;
	}
	.switch--on {
		background: $jx-color-primary;
		justify-content: flex-end;
	}
	.switch__knob {
		width: $jx-size-knob;
		height: $jx-size-knob;
		border-radius: $jx-radius-pill;
		background: $jx-color-white;
	}

	/* 板块选择 */
	.board {
		display: flex;
		align-items: center;
		justify-content: space-between;
		background: $jx-color-chip-bg;
		border-radius: $jx-radius-12;
		height: $jx-size-board-h;
		padding: 0 $jx-space-card;
	}
	.board__text {
		font-size: $jx-fs-body-lg;
		color: $jx-color-aux;
	}
	.board__text--set {
		color: $jx-color-title;
	}
	.board__chev {
		font-size: $jx-fs-body-lg;
		color: $jx-color-aux;
	}

	/* 小贴士卡 */
	.tip {
		position: relative;
		background: $jx-color-amber-bg-soft;
		border-radius: $jx-radius-lg;
		padding: $jx-space-lg;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}
	.tip__head {
		display: flex;
		align-items: center;
		gap: $jx-space-10;
	}
	.tip__icon {
		display: flex;
		align-items: center;
		padding: $jx-space-6;
		margin: -#{$jx-space-6};
	}
	.tip__bulb {
		width: $jx-size-icon-28;
		height: $jx-size-icon-28;
		flex-shrink: 0;
		display: block;
	}
	.tip__title {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
		color: $jx-color-amber-text;
	}
	.tip__pop {
		position: fixed;
		top: calc(var(--status-bar-height, 0px) + 52px);
		left: $jx-space-base;
		right: $jx-space-base;
		z-index: $jx-z-popup;
		background: rgba(255, 255, 255, .98);
		border-radius: 28rpx;
		box-shadow: 0 18rpx 48rpx rgba(36, 54, 70, .2);
		overflow: hidden;
		transform-origin: top center;
		transform: translateY(-18rpx) scale(.96);
		opacity: 0;
		visibility: hidden;
		transition: transform .24s ease-out, opacity .2s ease-out, visibility .24s;
	}
	.grid__cell--image { position: relative; overflow: hidden; }
	.grid__img { width: 100%; height: 100%; display: block; }
	.grid__remove { position: absolute; top: 4rpx; right: 4rpx; width: 36rpx; height: 36rpx; border-radius: 50%; background: rgba(0, 0, 0, .58); color: #fff; text-align: center; line-height: 32rpx; font-size: 30rpx; z-index: 2; }
	.grid__loading, .grid__error { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; background: rgba(0, 0, 0, .4); color: #fff; font-size: $jx-fs-aux; }
	.grid__error { background: rgba(190, 55, 55, .65); }
	.tip__pop--open { transform: translateY(0) scale(1); opacity: 1; visibility: visible; }
	.tip__pop-arrow {
		display: none;
	}
	.tip__pop-island { height: 72rpx; display: flex; align-items: center; justify-content: center; gap: 12rpx; background: $jx-color-amber-bg-soft; color: $jx-color-amber-text; font-size: 26rpx; font-weight: 700; }
	.tip__pop-dot { width: 14rpx; height: 14rpx; border-radius: 50%; background: $jx-color-bulb; box-shadow: 0 0 0 6rpx rgba(255, 193, 7, .15); }
	.tip__pop-close { position: absolute; right: 24rpx; font-size: 40rpx; line-height: 1; font-weight: 300; color: $jx-color-aux; }
	.tip__pop-scroll {
		max-height: 58vh;
		background: $jx-color-card-bg;
	}
	.tip__item {
		padding: $jx-space-14 $jx-space-lg;
	}
	.tip__item + .tip__item {
		border-top: $jx-hairline-w solid $jx-color-divider-edit;
	}
	.tip__item-t {
		display: block;
		font-size: $jx-fs-body-lg;
		font-weight: 700;
		color: $jx-color-amber-text;
	}
	.tip__item-d {
		display: block;
		margin-top: $jx-space-6;
		font-size: $jx-fs-body;
		color: $jx-color-title;
		line-height: 1.6;
	}
	@media (prefers-reduced-motion: reduce) {
		.tip__pop { transition: none; }
	}

	/* 底部发布栏 */
	.footer {
		flex-shrink: 0;
		background: $jx-color-card-bg;
		border-top: $jx-hairline-w solid $jx-color-divider-edit;
		padding: $jx-space-lg $jx-space-lg calc(#{$jx-space-lg} + env(safe-area-inset-bottom));
	}
	.footer__cta {
		height: $jx-size-pub-cta;
		border-radius: $jx-radius-12;
		background: $jx-color-primary;
		color: $jx-color-white;
		font-size: $jx-fs-cta;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
	}

	/* 占位符 */
	.ph {
		color: $jx-color-aux;
		font-size: $jx-fs-body-lg;
	}
</style>
