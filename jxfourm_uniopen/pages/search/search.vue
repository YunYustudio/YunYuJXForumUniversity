<template>
  <view class="page">
    <view class="header" :style="{ paddingTop: statusBarHeight + 'px' }">
      <view class="bar">
        <text class="back" @click="goBack">‹</text>
        <view class="input-wrap">
          <image class="icon" :src="icons['icon-search']" mode="aspectFit" />
          <input v-model="keyword" focus confirm-type="search" placeholder="搜索帖子、用户..." @confirm="submit" />
          <text v-if="keyword" class="clear" @click="keyword = ''">×</text>
        </view>
        <text class="submit" @click="submit">搜索</text>
      </view>
    </view>
    <view v-if="!searched" class="suggest">
      <view class="section-title"><text class="dot" />猜你想搜 <text class="hint">智能推荐 · 实时更新</text></view>
      <view v-if="suggestionLoading" class="suggestion-state">推荐内容加载中…</view>
      <view v-else-if="suggestions.length" class="chips"><text v-for="item in suggestions" :key="item" class="chip" @click="useSuggestion(item)">{{ item }}</text></view>
      <view v-else class="suggestion-state">暂无热门搜索内容</view>
    </view>
    <view v-else class="results">
      <view class="section-title"><text class="dot" />搜索结果 <text class="hint">{{ total }} 条</text></view>
      <post-card v-for="post in mappedPosts" :key="post.id" :post="post" @click="openPost" />
      <view v-if="loading" class="state">加载中…</view>
      <view v-else-if="!posts.length" class="state">没有找到相关内容</view>
      <view v-else-if="!hasMore" class="state">没有更多了</view>
    </view>
  </view>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { onReachBottom } from '@dcloudio/uni-app'
import PostCard from '@/components/post-card/post-card.vue'
import icons from '@/utils/iconfont-icons.js'
import { searchPosts, fetchTrending } from '@/api/post'
import { fromNow } from '@/utils/format'
import { userStore } from '@/stores/user'
import { appStore } from '@/stores/app'
const statusBarHeight = uni.getSystemInfoSync().statusBarHeight || 0
const keyword = ref(''); const searched = ref(false); const posts = ref([]); const total = ref(0)
const page = ref(1); const hasMore = ref(false); const loading = ref(false)
const suggestions = ref([])
const suggestionLoading = ref(false)
const mappedPosts = computed(() => posts.value.map(mapPost))
async function loadSuggestions() {
  suggestionLoading.value = true
  try {
    const campusId = userStore.campusId || appStore.selectedCampusId
    const list = await fetchTrending(campusId, 8)
    suggestions.value = (list || []).map(item => item && item.title).filter(Boolean).slice(0, 8)
  } catch (e) {
    suggestions.value = []
  } finally {
    suggestionLoading.value = false
  }
}
function useSuggestion(value) { keyword.value = value; submit() }
async function submit() {
  const value = keyword.value.trim(); if (!value) return
  if (loading.value) return; searched.value = true; page.value = 1; posts.value = []; await load()
}
async function load() {
  loading.value = true
  try {
    const res = await searchPosts(keyword.value.trim(), page.value, 20)
    posts.value = posts.value.concat((res && res.list) || [])
    total.value = (res && res.total) || 0
    hasMore.value = !!(res && res.hasMore)
    if (hasMore.value) page.value++
  }
  finally { loading.value = false }
}
onReachBottom(() => { if (searched.value && hasMore.value && !loading.value) load() })
onMounted(loadSuggestions)
function goBack() { uni.navigateBack() }
function openPost(post) { uni.navigateTo({ url: '/pages/post/post?id=' + post.id }) }
function mapPost(p) {
  return {
    ...p,
    author: p.author ? p.author.nickname : '匿名',
    avatar: p.author ? p.author.avatar : '',
    time: fromNow(p.createdAt),
    body: p.summary || '',
    images: p.images || [],
    likeCount: p.likeCount || 0,
    commentCount: p.commentCount || 0
  }
}
</script>

<style lang="scss">
.page { min-height: 100vh; background: #f5f6f8; padding-bottom: 60rpx; }
.header { background: #f5f6f8; }
.bar { height: 96rpx; display: flex; align-items: center; gap: 18rpx; padding: 0 24rpx; }
.back { font-size: 58rpx; line-height: 1; color: #1f2937; }
.input-wrap { flex: 1; height: 68rpx; display: flex; align-items: center; gap: 12rpx; padding: 0 20rpx; background: #fff; border-radius: 34rpx; box-shadow: 0 2rpx 8rpx rgba(31,41,55,.08); }
.icon { width: 28rpx; height: 28rpx; } input { flex: 1; font-size: 28rpx; color: #1f2937; } .clear { font-size: 40rpx; color: #9ca3af; }
.submit { color: #2b7a8f; font-size: 28rpx; font-weight: 600; }
.suggest, .results { padding: 24rpx; } .section-title { font-size: 30rpx; font-weight: 700; color: #1f2937; display: flex; align-items: center; gap: 12rpx; margin-bottom: 22rpx; } .dot { width: 12rpx; height: 12rpx; background: #2b7a8f; border-radius: 3rpx; } .hint { margin-left: auto; color: #9ca3af; font-size: 20rpx; font-weight: 400; }
.chips { display: flex; flex-wrap: wrap; gap: 16rpx; } .chip { background: #fff; padding: 10rpx 24rpx; border-radius: 999rpx; color: #1f2937; font-size: 26rpx; box-shadow: 0 2rpx 8rpx rgba(31,41,55,.08); }
.suggestion-state { color: #9ca3af; font-size: 26rpx; padding: 20rpx 0; }
.results :deep(.post-card) { margin-bottom: 16rpx; } .state { text-align: center; color: #9ca3af; padding: 48rpx 0; font-size: 26rpx; }
</style>
