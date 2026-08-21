<template>
	<view class="webview-page">
		<web-view v-if="src" :src="src" />
		<view v-else class="webview-empty">
			<text>链接无效</text>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onLoad } from '@dcloudio/uni-app'

	const src = ref('')
	onLoad((options) => {
		if (options && options.url) {
			src.value = decodeURIComponent(options.url)
		}
	})
</script>

<style lang="scss">
	.webview-page {
		width: 100%;
		height: 100vh;
		background: $jx-color-page-bg;
	}
	.webview-empty {
		height: 100%;
		display: flex;
		align-items: center;
		justify-content: center;
		color: $jx-color-aux;
		font-size: $jx-fs-body;
	}
</style>