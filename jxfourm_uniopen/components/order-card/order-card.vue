<template>
	<!-- 跑腿订单卡片（跑腿页列表复用，落实 §15.5 card 复用 + 设计稿 L5） -->
	<view class="card" @click="emit('click', order)">
		<view class="head">
			<view class="type-tag">{{ order.type }}</view>
			<view class="spacer" />
			<text class="time">{{ order.time }}</text>
			<view class="status-tag">{{ order.status }}</view>
		</view>

		<text class="title">{{ order.title }}</text>

		<view class="foot">
			<text class="reward-label">悬赏</text>
			<text class="reward">¥{{ order.reward.toFixed(2) }}</text>
			<text class="dot">·</text>
			<text class="deadline">截止 {{ order.deadline }}</text>
			<view v-if="order.actionText" class="btn" @click.stop="emit('action', order)">{{ order.actionText }}</view>
		</view>
	</view>
</template>

<script setup>
	// 数据由页面映射真实 ErrandOrderVO 后传入；操作（接单/取消等）emit 给页面统一调 api。
	const props = defineProps({
		order: { type: Object, required: true }
	})
	const emit = defineEmits(['click', 'action'])
</script>

<style lang="scss" scoped>
	.card {
		background: $jx-color-card-bg;
		border-radius: $jx-radius-lg;
		box-shadow: $jx-shadow-card;
		padding: 20rpx;
		margin-bottom: $jx-space-base;
	}

	.head {
		display: flex;
		align-items: center;
		gap: 10rpx;
		margin-bottom: 12rpx;
	}

	.type-tag {
		flex-shrink: 0;
		padding: 2rpx 12rpx;
		border-radius: $jx-radius-pill;
		background: $jx-color-type-tag-bg;
		color: $jx-color-type-tag-text;
		font-size: 20rpx;
		font-weight: 600;
	}

	.spacer {
		flex: 1;
	}

	.time {
		font-size: 20rpx;
		color: $jx-color-aux;
		flex-shrink: 0;
	}

	.status-tag {
		flex-shrink: 0;
		padding: 2rpx 12rpx;
		border-radius: $jx-radius-pill;
		background: $jx-color-status-bg;
		color: $jx-color-status-text;
		font-size: 20rpx;
		font-weight: 600;
	}

	.title {
		display: block;
		font-size: 28rpx;
		font-weight: 600;
		color: $jx-color-title;
		margin-bottom: 12rpx;
	}

	.foot {
		display: flex;
		align-items: center;
		gap: 10rpx;
	}

	.reward-label {
		font-size: 22rpx;
		color: $jx-color-body;
	}

	.reward {
		font-size: 26rpx;
		font-weight: 700;
		color: $jx-color-reward;
	}

	.dot {
		font-size: 20rpx;
		color: $jx-color-aux;
	}

	.deadline {
		font-size: 20rpx;
		color: $jx-color-aux;
	}

	.btn {
		margin-left: auto;
		background: $jx-color-accept;
		color: $jx-color-accept-text;
		border-radius: $jx-radius-pill;
		height: 56rpx;
		padding: 0 26rpx;
		display: flex;
		align-items: center;
		font-size: 24rpx;
		font-weight: 600;
	}
</style>
