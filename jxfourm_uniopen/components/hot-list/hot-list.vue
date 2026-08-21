<template>
	<view class="hot-list" @click="emit('click')">
		<view class="icon-circle">
			<image class="flame" :src="iconfontIcons['icon-rebang']" mode="aspectFit" />
		</view>
		<text class="label">热榜</text>
		<view class="divider" />
		<view class="rank">{{ displayIndex + 1 }}</view>
		<view class="title-viewport">
			<view class="title-track" :style="trackStyle">
				<text v-for="(item, index) in displayList" :key="index" class="title">{{ item }}</text>
			</view>
		</view>
		<view class="indicator">
			<text class="count">{{ displayIndex + 1 }}/{{ list.length }}</text>
			<image class="arrow" :src="iconfontIcons['icon-arrow-updown']" mode="aspectFit" />
		</view>
	</view>
</template>

<script setup>
	import { ref, computed, watch, onUnmounted } from 'vue'
import iconfontIcons from '@/utils/iconfont-icons.js'

	const props = defineProps({
		list: { type: Array, default: () => [] }
	})
	const emit = defineEmits(['click'])

	const current = ref(0)
	let timer = null
	let resetTimer = null
	const displayList = computed(() => {
		if (props.list.length <= 1) return props.list
		return props.list.concat(props.list[0])
	})
	const trackStyle = computed(() => ({
		transform: `translateY(-${current.value * 44}rpx)`
	}))
	const displayIndex = computed(() => (props.list.length ? current.value % props.list.length : 0))

	function stopRotation() {
		if (timer) {
			clearInterval(timer)
			timer = null
		}
		if (resetTimer) {
			clearTimeout(resetTimer)
			resetTimer = null
		}
	}

	function startRotation() {
		stopRotation()
		if (props.list.length <= 1) return
		timer = setInterval(() => {
			if (current.value === props.list.length - 1) {
				// 先滑到末尾的首条副本，再无感回到真实首条。
				current.value = props.list.length
				resetTimer = setTimeout(() => {
					current.value = 0
					resetTimer = null
				}, 520)
			} else {
				current.value += 1
			}
		}, 3000)
	}

	// 首页热榜由接口异步填充，监听列表变化后再启动轮播定时器。
	watch(
		() => props.list,
		(list) => {
			current.value = list.length ? Math.min(current.value, list.length - 1) : 0
			startRotation()
		},
		{ immediate: true }
	)

	onUnmounted(() => {
		stopRotation()
	})
</script>

<style lang="scss">
	.hot-list {
		width: 100%;
		height: 60rpx;
		background: $jx-color-hot-bg;
		border-radius: $jx-radius-sm;
		padding: 8rpx 12rpx;
		display: flex;
		align-items: center;
		gap: 12rpx;
		box-sizing: border-box;
	}

	.icon-circle {
		width: 36rpx;
		height: 36rpx;
		border-radius: $jx-radius-pill;
		background: $jx-color-hot-icon-bg;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.flame {
		width: 20rpx;
		height: 26rpx;
	}

	.label {
		font-size: $jx-fs-subtitle;
		font-weight: 700;
		color: $jx-color-title;
		flex-shrink: 0;
	}

	.divider {
		width: 1rpx;
		height: 28rpx;
		background: $jx-color-divider;
		flex-shrink: 0;
	}

	.rank {
		width: 28rpx;
		height: 28rpx;
		border-radius: 6rpx;
		background: $jx-color-hot-icon-bg;
		color: $jx-color-white;
		font-size: 18rpx;
		font-weight: 700;
		display: flex;
		align-items: center;
		justify-content: center;
		flex-shrink: 0;
	}

	.title {
		display: block;
		width: 100%;
		height: 44rpx;
		line-height: 44rpx;
		font-size: $jx-fs-subtitle;
		font-weight: 600;
		color: $jx-color-title;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.title-viewport {
		flex: 1;
		height: 44rpx;
		overflow: hidden;
	}

	.title-track {
		transition: transform 500ms cubic-bezier(0.22, 0.61, 0.36, 1);
		will-change: transform;
	}

	.indicator {
		display: flex;
		align-items: center;
		gap: 4rpx;
		flex-shrink: 0;
	}

	.count {
		font-size: 20rpx;
		color: $jx-color-aux;
	}

	.arrow {
		width: 16rpx;
		height: 16rpx;
	}
</style>
