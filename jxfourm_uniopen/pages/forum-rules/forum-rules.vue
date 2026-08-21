<template>
	<view class="page">
		<app-navbar title="论坛规范" show-back @back="onBack" />

		<!-- 滚动正文 -->
		<scroll-view class="body" scroll-y>
			<!-- 文档头卡 -->
			<view class="doc-card">
				<text class="doc-name">{{ data.docName }}</text>
				<view class="meta-row">
					<view class="ver-tag">
						<text class="ver-text">{{ data.version }}</text>
					</view>
					<text class="meta-date">{{ data.date }}</text>
				</view>
				<text class="intro">{{ data.intro }}</text>
			</view>

			<!-- 章节卡 -->
			<view v-for="(ch, ci) in data.chapters" :key="ci" class="chapter-card">
				<text class="chapter-title">{{ ch.title }}</text>
				<view
					v-for="(item, ii) in ch.items"
					:key="ii"
					class="rule-item"
					:class="{ 'no-gap': ii === ch.items.length - 1 }"
				>
					<text class="item-title">{{ item.title }}</text>
					<view class="item-body">
						<text
							v-for="(p, pi) in item.content"
							:key="pi"
							class="item-paragraph"
							:class="{ 'item-paragraph--sub': pi > 0 }"
						>{{ p }}</text>
					</view>
				</view>
			</view>

			<view class="bottom-gap" />
		</scroll-view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import AppNavbar from '@/components/app-navbar.vue'
	import { forumRulesData } from '@/pages/forum-rules/rules-data.js'

	const data = ref(forumRulesData)

	const onBack = () => {
		uni.navigateBack({
			delta: 1,
			fail: () => uni.switchTab({ url: '/pages/mine/mine' })
		})
	}
</script>

<style lang="scss" scoped>
	.page {
		display: flex;
		flex-direction: column;
		height: 100vh;
		background-color: $jx-color-page-bg;
	}

	.body {
		flex: 1;
		overflow-y: auto;
		padding: $jx-space-base $jx-space-lg;
		box-sizing: border-box;
		display: flex;
		flex-direction: column;
		gap: $jx-space-base;
	}

	// 文档头卡
	.doc-card {
		display: flex;
		flex-direction: column;
		flex-shrink: 0;
		gap: $jx-space-base;
		padding: $jx-space-lg;
		background-color: $jx-color-card-bg;
		border-radius: $jx-radius-rule-card;
		box-shadow: $jx-shadow-card;
		box-sizing: border-box;
	}

	.doc-name {
		font-size: $jx-fs-rule-doc;
		font-weight: 700;
		line-height: $jx-lh-rule-intro;
		color: $jx-color-title;
	}

	.meta-row {
		display: flex;
		flex-direction: row;
		align-items: center;
		gap: $jx-space-sm;
	}

	.ver-tag {
		display: flex;
		align-items: center;
		justify-content: center;
		padding: $jx-space-2 $jx-space-sm;
		background-color: $jx-color-type-tag-bg;
		border-radius: $jx-radius-pill;
		flex-shrink: 0;
	}

	.ver-text {
		font-size: $jx-fs-rule-version;
		font-weight: 600;
		line-height: 1;
		color: $jx-color-type-tag-text;
	}

	.meta-date {
		font-size: $jx-fs-aux;
		color: $jx-color-body;
	}

	.intro {
		font-size: $jx-fs-body;
		line-height: $jx-lh-rule-intro;
		color: $jx-color-body;
	}

	// 章节卡
	.chapter-card {
		display: flex;
		flex-direction: column;
		flex-shrink: 0;
		gap: $jx-space-14;
		padding: $jx-space-lg;
		background-color: $jx-color-card-bg;
		border-radius: $jx-radius-rule-card;
		box-shadow: $jx-shadow-card;
		box-sizing: border-box;
	}

	.chapter-title {
		font-size: $jx-fs-rule-chapter;
		font-weight: 700;
		line-height: 1.4;
		color: $jx-color-primary;
	}

	.rule-item {
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}
	.rule-item.no-gap {
		gap: $jx-space-6;
	}

	.item-title {
		font-size: $jx-fs-rule-item;
		font-weight: 600;
		line-height: 1.4;
		color: $jx-color-title;
	}

	.item-body {
		display: flex;
		flex-direction: column;
		gap: $jx-space-6;
	}

	.item-paragraph {
		font-size: $jx-fs-body;
		line-height: $jx-lh-rule-body;
		color: $jx-color-body;
		text-align: justify;
	}
	.item-paragraph--sub {
		padding-left: 0;
	}

	.bottom-gap {
		height: $jx-space-sm;
		flex-shrink: 0;
	}
</style>